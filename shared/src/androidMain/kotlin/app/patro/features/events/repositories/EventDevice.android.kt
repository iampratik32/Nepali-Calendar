package app.patro.features.events.repositories

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import android.provider.CalendarContract.Instances
import android.provider.CalendarContract.Reminders
import app.patro.AppContext
import app.patro.data.utils.plusDays
import app.patro.data.utils.startMs
import app.patro.data.utils.toLocal
import app.patro.data.utils.toMs
import app.patro.data.utils.zone
import app.patro.features.events.domain.entities.CalendarInfo
import app.patro.features.events.domain.entities.EventDraft
import app.patro.features.events.domain.entities.EventItem
import app.patro.features.events.domain.entities.Repeat
import app.patro.features.events.domain.interfaces.EventDeviceInterface
import app.patro.features.holidays.domain.entities.HolidayMerge
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

actual fun provideEventDevice(): EventDeviceInterface = CalendarProviderDevice(AppContext.get())

/** Android's Calendar Provider. The phone's own sync adapter moves events to and from Google. */
class CalendarProviderDevice(private val ctx: Context) : EventDeviceInterface {
    private val resolver get() = ctx.contentResolver
    private var observing = false

    override fun canRead(): Boolean =
        ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    override fun calendars(): List<CalendarInfo> {
        val out = ArrayList<CalendarInfo>()
        resolver.query(
            Calendars.CONTENT_URI,
            arrayOf(
                Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.ACCOUNT_NAME,
                Calendars.CALENDAR_COLOR, Calendars.CALENDAR_ACCESS_LEVEL, Calendars.OWNER_ACCOUNT,
            ),
            null, null, "${Calendars.ACCOUNT_NAME}, ${Calendars.CALENDAR_DISPLAY_NAME}",
        )?.use { c ->
            while (c.moveToNext()) {
                out += CalendarInfo(
                    id = c.getLong(0).toString(),
                    name = c.getString(1) ?: "Calendar",
                    account = c.getString(2) ?: "",
                    color = opaque(c.getInt(3)),
                    writable = c.getInt(4) >= Calendars.CAL_ACCESS_CONTRIBUTOR,
                    looksLikeHolidays = HolidayMerge.looksLikeHolidayCalendar(c.getString(5), c.getString(1)),
                )
            }
        }
        return out
    }

    /** Prefer a Google account calendar named after the account (the primary one). */
    override fun defaultCalendarId(): String? = calendars().firstOrNull { it.writable && it.name == it.account }?.id

    override fun instances(
        from: LocalDate,
        toExclusive: LocalDate,
        only: Set<String>?,
        except: Set<String>,
        visibleOnly: Boolean,
    ): List<EventItem> {
        val zone = zone()
        // Widen by a day each side: all-day events are stored in UTC.
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, from.plusDays(-1).startMs(zone))
            ContentUris.appendId(it, toExclusive.plusDays(1).startMs(zone))
        }.build()
        val selection = listOfNotNull(
            "${Instances.VISIBLE} = 1".takeIf { visibleOnly },
            only?.let { "${Instances.CALENDAR_ID} IN (${it.joinToString(",")})" },
            except.takeIf { it.isNotEmpty() }?.let { "${Instances.CALENDAR_ID} NOT IN (${it.joinToString(",")})" },
        ).joinToString(" AND ")
        val out = ArrayList<EventItem>()
        resolver.query(
            uri,
            arrayOf(
                Instances.EVENT_ID, Instances.TITLE, Instances.ALL_DAY, Instances.BEGIN, Instances.END,
                Instances.CALENDAR_ID, Instances.DISPLAY_COLOR, Instances.RRULE, Instances.DESCRIPTION,
            ),
            selection, null, "${Instances.ALL_DAY} DESC, ${Instances.BEGIN} ASC",
        )?.use { c ->
            while (c.moveToNext()) {
                out += EventItem(
                    eventId = c.getLong(0).toString(),
                    title = c.getString(1).orEmpty(),
                    allDay = c.getInt(2) == 1,
                    begin = c.getLong(3),
                    end = c.getLong(4),
                    calendarId = c.getLong(5).toString(),
                    color = opaque(c.getInt(6)),
                    recurring = !c.getString(7).isNullOrEmpty(),
                    description = c.getString(8),
                )
            }
        }
        return out
    }

    override fun load(eventId: String): EventDraft? {
        val id = eventId.toLong()
        val draft = resolver.query(
            ContentUris.withAppendedId(Events.CONTENT_URI, id),
            arrayOf(Events.TITLE, Events.DTSTART, Events.DTEND, Events.DURATION, Events.ALL_DAY, Events.CALENDAR_ID, Events.RRULE),
            null, null, null,
        )?.use { c ->
            if (!c.moveToFirst()) return null
            val allDay = c.getInt(4) == 1
            val startMs = c.getLong(1)
            val endMs = if (!c.isNull(2) && c.getLong(2) > 0) c.getLong(2) else startMs + durationMs(c.getString(3))
            val zone = if (allDay) TimeZone.UTC else zone()
            val rrule = c.getString(6)
            val repeat = when {
                rrule.isNullOrEmpty() -> Repeat.NONE
                else -> Repeat.entries.firstOrNull { it.rrule == rrule } ?: Repeat.CUSTOM
            }
            EventDraft(
                id = eventId,
                title = c.getString(0) ?: "",
                allDay = allDay,
                start = startMs.toLocal(zone),
                // The provider's all-day end is exclusive; the draft's is the last day.
                end = (if (allDay) maxOf(endMs - DAY_MS, startMs) else endMs).toLocal(zone),
                calendarId = c.getLong(5).toString(),
                repeat = repeat,
                customRrule = if (repeat == Repeat.CUSTOM) rrule else null,
            )
        } ?: return null
        val reminder = resolver.query(
            Reminders.CONTENT_URI, arrayOf(Reminders.MINUTES),
            "${Reminders.EVENT_ID} = ?", arrayOf(eventId), "${Reminders.MINUTES} ASC",
        )?.use { c -> if (c.moveToFirst()) c.getInt(0) else null }
        return draft.copy(reminder = reminder)
    }

    override fun save(draft: EventDraft) {
        val v = ContentValues()
        val startMs: Long
        val endMs: Long
        if (draft.allDay) {
            startMs = draft.start.date.startMs(TimeZone.UTC)
            endMs = maxOf(draft.end.date, draft.start.date).plusDays(1).startMs(TimeZone.UTC)
            v.put(Events.EVENT_TIMEZONE, "UTC")
        } else {
            val zone = zone()
            startMs = draft.start.toMs(zone)
            endMs = maxOf(draft.end.toMs(zone), startMs)
            v.put(Events.EVENT_TIMEZONE, zone.id)
        }
        v.put(Events.TITLE, draft.title.trim())
        v.put(Events.CALENDAR_ID, draft.calendarId?.toLong())
        v.put(Events.ALL_DAY, if (draft.allDay) 1 else 0)
        v.put(Events.DTSTART, startMs)
        v.put(Events.HAS_ALARM, if (draft.reminder != null) 1 else 0)
        val rrule = if (draft.repeat == Repeat.CUSTOM) draft.customRrule else draft.repeat.rrule
        if (rrule != null) {
            // Recurring events must use DURATION instead of DTEND.
            v.put(Events.RRULE, rrule)
            v.putNull(Events.DTEND)
            v.put(Events.DURATION, if (draft.allDay) "P${(endMs - startMs) / DAY_MS}D" else "P${(endMs - startMs) / 1000}S")
        } else {
            v.putNull(Events.RRULE)
            v.putNull(Events.DURATION)
            v.put(Events.DTEND, endMs)
        }
        val id = if (draft.id == null) {
            ContentUris.parseId(resolver.insert(Events.CONTENT_URI, v) ?: error("Calendar refused the event"))
        } else {
            val existing = draft.id.toLong()
            val n = resolver.update(ContentUris.withAppendedId(Events.CONTENT_URI, existing), v, null, null)
            if (n == 0) error("Event no longer exists")
            resolver.delete(Reminders.CONTENT_URI, "${Reminders.EVENT_ID} = ?", arrayOf(draft.id))
            existing
        }
        if (draft.reminder != null) {
            resolver.insert(
                Reminders.CONTENT_URI,
                ContentValues().apply {
                    put(Reminders.EVENT_ID, id)
                    put(Reminders.MINUTES, draft.reminder)
                    put(Reminders.METHOD, Reminders.METHOD_ALERT)
                },
            )
        }
    }

    override fun delete(eventId: String) {
        resolver.delete(ContentUris.withAppendedId(Events.CONTENT_URI, eventId.toLong()), null, null)
    }

    override fun observe(onChange: () -> Unit) {
        if (observing) return
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = onChange()
        }
        runCatching {
            resolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
            observing = true
        }
    }

    companion object {
        private const val DAY_MS = 86_400_000L

        private fun opaque(color: Int): Long = (color.toLong() and 0xFFFFFF) or 0xFF000000

        /** Parses RFC 5545 durations as Android stores them: P1D, P3600S, PT1H, P1W … */
        fun durationMs(s: String?): Long {
            if (s.isNullOrEmpty()) return 0
            val m = Regex("""([+-])?P(?:(\d+)W)?(?:(\d+)D)?(?:T(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?)?(?:(\d+)S)?""").matchEntire(s.trim())
                ?: return 0
            fun g(i: Int) = m.groupValues[i].toLongOrNull() ?: 0L
            val secs = g(2) * 7 * 86400 + g(3) * 86400 + g(4) * 3600 + g(5) * 60 + g(6) + g(7)
            return secs * 1000
        }
    }
}
