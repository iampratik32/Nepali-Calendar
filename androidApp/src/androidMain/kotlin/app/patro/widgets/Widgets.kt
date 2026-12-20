package app.patro.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import app.patro.MainActivity
import app.patro.R
import app.patro.data.utils.err
import app.patro.data.utils.plusDays
import app.patro.data.utils.startMs
import app.patro.data.utils.today
import app.patro.data.utils.zone
import app.patro.features.widget.domain.entities.WidgetContent
import app.patro.features.widget.domain.entities.WidgetKind
import app.patro.features.widget.domain.entities.WidgetTone
import app.patro.features.widget.domain.useCase.WidgetUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Glance-style widgets: no card, white system text straight on the wallpaper (with a shadow for
 * light wallpapers). What they say comes from the shared [WidgetUseCase].
 */
object Widgets {
    const val ACTION_REFRESH = "app.patro.action.WIDGET_REFRESH"

    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val DIM = 0xFFEDEDED.toInt()
    private const val RED = 0xFFFF3B3B.toInt()

    /** Below this height (dp) a 1×1 cell only has room for the number. */
    private const val MONTH_MIN_HEIGHT = 56f

    private val LINE_IDS = intArrayOf(R.id.line1, R.id.line2, R.id.line3, R.id.line4, R.id.line5)

    private val PROVIDERS = mapOf(
        WidgetKind.DAY to DayWidget::class.java,
        WidgetKind.SMALL to DateWidget::class.java,
        WidgetKind.WIDE to DateWideWidget::class.java,
        WidgetKind.NEXT to DateNextWidget::class.java,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()

    /** Redraws every placed widget off the main thread (it queries the calendar). */
    fun updateAllAsync(ctx: Context, onDone: () -> Unit = {}) {
        val app = ctx.applicationContext
        scope.launch {
            try {
                mutex.withLock { updateAll(app) }
            } catch (e: Exception) {
                err("Widget update failed: ${e.message}")
            } finally {
                onDone()
            }
        }
    }

    private suspend fun updateAll(ctx: Context) {
        val manager = AppWidgetManager.getInstance(ctx)
        val placed = PROVIDERS.mapValues { manager.getAppWidgetIds(ComponentName(ctx, it.value)) }
            .filterValues { it.isNotEmpty() }
        if (placed.isEmpty()) return
        scheduleMidnight(ctx)
        val useCase = WidgetUseCase()
        useCase.prepare()
        val today = today()
        for ((kind, ids) in placed) manager.updateAppWidget(ids, render(ctx, kind, useCase.content(kind, today)))
    }

    private fun render(ctx: Context, kind: WidgetKind, content: WidgetContent): RemoteViews =
        if (kind != WidgetKind.DAY) lines(ctx, content)
        else RemoteViews(
            mapOf(
                SizeF(0f, 0f) to day(ctx, content, showMonth = false),
                SizeF(0f, MONTH_MIN_HEIGHT) to day(ctx, content, showMonth = true),
            )
        )

    private fun day(ctx: Context, content: WidgetContent, showMonth: Boolean): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_day)
        val color = if (content.isDayOff) RED else WHITE
        rv.setTextViewText(R.id.day, content.day)
        rv.setTextColor(R.id.day, color)
        rv.setTextViewText(R.id.month, content.month)
        rv.setTextColor(R.id.month, color)
        rv.setViewVisibility(R.id.month, if (showMonth) View.VISIBLE else View.GONE)
        rv.setContentDescription(android.R.id.background, "${content.day} ${content.month}")
        openOnTap(ctx, rv)
        return rv
    }

    private fun lines(ctx: Context, content: WidgetContent): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_text)
        LINE_IDS.forEachIndexed { i, id ->
            val line = content.lines.getOrNull(i)
            if (line == null) {
                rv.setViewVisibility(id, View.GONE)
            } else {
                rv.setViewVisibility(id, View.VISIBLE)
                rv.setTextViewText(id, line.text)
                rv.setTextColor(
                    id,
                    when (line.tone) {
                        WidgetTone.NORMAL -> WHITE
                        WidgetTone.RED -> RED
                        WidgetTone.DIM -> DIM
                    },
                )
            }
        }
        openOnTap(ctx, rv)
        return rv
    }

    private fun openOnTap(ctx: Context, rv: RemoteViews) {
        val open = Intent(ctx, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_TODAY, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        rv.setOnClickPendingIntent(
            android.R.id.background,
            PendingIntent.getActivity(ctx, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
        )
    }

    /**
     * Alarm a little after local midnight so the date rolls over. `updatePeriodMillis` (30 min)
     * is the backup; time/zone changes and opening the app also refresh.
     */
    private fun scheduleMidnight(ctx: Context) {
        val alarms = ctx.getSystemService(AlarmManager::class.java) ?: return
        val at = today().plusDays(1).startMs(zone()) + 30_000
        val refresh = PendingIntent.getBroadcast(
            ctx, 1,
            Intent(ctx, RefreshReceiver::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, refresh)
    }
}

/** A system update request for any of our widgets redraws all of them. */
abstract class PatroWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, manager: AppWidgetManager, ids: IntArray) {
        // Keep the receiver alive until the background redraw is done.
        val pending = goAsync()
        Widgets.updateAllAsync(ctx) { pending?.finish() }
    }
}

/** 1×1: only the BS day, with the month under it when there's room. */
class DayWidget : PatroWidget()

/** 2×2: AD date, BS date, holiday or weekday. */
class DateWidget : PatroWidget()

/** 4×1 horizontal: AD date line + BS date line. */
class DateWideWidget : PatroWidget()

/** 4×2: both dates plus the next holiday and next event. */
class DateNextWidget : PatroWidget()

/** Midnight alarm + time/zone/locale changes → redraw every widget. */
class RefreshReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val pending = goAsync()
        Widgets.updateAllAsync(ctx) { pending.finish() }
    }
}
