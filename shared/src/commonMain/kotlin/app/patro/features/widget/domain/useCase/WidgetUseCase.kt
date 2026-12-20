package app.patro.features.widget.domain.useCase

import app.patro.data.utils.hm
import app.patro.data.utils.nowMs
import app.patro.data.utils.plusDays
import app.patro.data.utils.toLocal
import app.patro.data.utils.zone
import app.patro.features.calendar.domain.entities.Bs
import app.patro.features.calendar.domain.entities.Np
import app.patro.features.calendar.domain.useCase.MonthUseCase
import app.patro.features.events.domain.useCase.EventDeviceUseCase
import app.patro.features.holidays.domain.useCase.HolidayStore
import app.patro.features.widget.domain.entities.WidgetContent
import app.patro.features.widget.domain.entities.WidgetKind
import app.patro.features.widget.domain.entities.WidgetLine
import app.patro.features.widget.domain.entities.WidgetTone
import app.patro.presentation.components.Strings
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Widget text for both platforms. */
class WidgetUseCase : KoinComponent {
    private val holidays: HolidayStore by inject()
    private val events: EventDeviceUseCase by inject()

    /** Re-reads data another process may have changed. Call before [content]. */
    suspend fun prepare() {
        holidays.reload()
        holidays.refreshDevice()
    }

    suspend fun content(kind: WidgetKind, today: LocalDate): WidgetContent {
        if (!Bs.inRange(today)) {
            // Outside the conversion range only the Gregorian date is known.
            val line = WidgetLine(Np.ad(today), WidgetTone.NORMAL)
            return WidgetContent(today.dayOfMonth.toString(), Np.adMonth(today), isDayOff = false, lines = listOf(line))
        }
        val bs = Bs.fromAd(today)
        val hols = holidays.on(today)
        val dayOff = MonthUseCase.isDayOff(today, hols)
        val npTone = if (dayOff) WidgetTone.RED else WidgetTone.NORMAL
        val adFull = WidgetLine(Np.ad(today), WidgetTone.NORMAL)                         // Fri, 13 Nov 2026
        val npFull = WidgetLine("${Np.full(bs)}, ${Np.weekday(today)}", npTone)          // २७ कात्तिक २०८३, शुक्रबार
        val holiday = hols.firstOrNull()?.let { WidgetLine(it.title, WidgetTone.RED) }
        val lines = when (kind) {
            WidgetKind.DAY -> emptyList()
            WidgetKind.WIDE -> listOfNotNull(adFull, npFull, holiday)
            WidgetKind.SMALL -> listOf(
                WidgetLine("${Np.adWeekday(today)}, ${Np.adShort(today)}", WidgetTone.NORMAL),
                WidgetLine(Np.full(bs), npTone),
                holiday ?: WidgetLine(Np.weekday(today), npTone),
            )

            WidgetKind.NEXT -> listOfNotNull(
                adFull,
                npFull,
                holiday,
                nextHoliday(today, excludeToday = holiday != null),
                nextEvent(today),
            )
        }
        return WidgetContent(Np.digits(bs.day), Np.month(bs.month), dayOff, lines)
    }

    private fun nextHoliday(today: LocalDate, excludeToday: Boolean): WidgetLine? {
        val h = holidays.next(if (excludeToday) today.plusDays(1) else today) ?: return null
        val days = h.ad.toEpochDays() - today.toEpochDays()
        if (days > 60) return null
        return WidgetLine("${h.title} · ${Np.daysLeft(days)}", if (h.isDayOff) WidgetTone.RED else WidgetTone.DIM)
    }

    private suspend fun nextEvent(today: LocalDate): WidgetLine? {
        val zone = zone()
        val now = nowMs()
        val e = events.events(today, today.plusDays(8)).values.flatten()
            .filter { it.end > now }
            .minByOrNull { it.begin } ?: return null
        val at = e.begin.toLocal(if (e.allDay) TimeZone.UTC else zone)
        val day = when (at.date) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            else -> Np.adWeekday(at.date)
        }
        val time = if (e.allDay) day else "$day ${at.time.hm()}"
        return WidgetLine("$time · ${e.title.ifBlank { Strings.NO_TITLE }}", WidgetTone.DIM)
    }
}
