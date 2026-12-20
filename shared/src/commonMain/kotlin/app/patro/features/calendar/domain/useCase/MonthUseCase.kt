package app.patro.features.calendar.domain.useCase

import app.patro.data.utils.plusDays
import app.patro.features.calendar.domain.entities.Bs
import app.patro.features.calendar.domain.entities.DayUi
import app.patro.features.calendar.domain.entities.HolidayLine
import app.patro.features.calendar.domain.entities.MonthPage
import app.patro.features.calendar.domain.entities.MonthUi
import app.patro.features.calendar.domain.entities.Np
import app.patro.features.calendar.domain.entities.TodayUi
import app.patro.features.holidays.domain.entities.Holiday
import app.patro.features.holidays.domain.useCase.HolidayStore
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class MonthUseCase : KoinComponent {
    private val holidays: HolidayStore by inject()

    /** [eventDays]: epoch days that have events. */
    fun month(page: MonthPage, today: LocalDate, eventDays: Set<Int> = emptySet()): MonthUi {
        val byDay = page.days.associateWith { holidays.on(it) }
        return MonthUi(
            title = page.title,
            subtitle = page.subtitle,
            weekdays = if (page.bsMode) Np.WEEKDAYS_SHORT else Np.WEEKDAYS_EN_SHORT,
            lead = Np.sundayIndex(page.first.dayOfWeek),
            days = page.days.map { day(it, page.bsMode, today, byDay.getValue(it), it.toEpochDays() in eventDays) },
            holidays = page.days.flatMap { byDay.getValue(it) }.distinctBy { it.ad to it.title }.map { h ->
                HolidayLine(
                    text = listOf("${Np.digits(h.bs.day)} ${Np.month(h.bs.month)}", h.title, h.subtitle)
                        .filter { it.isNotBlank() }.joinToString(" · "),
                    isDayOff = h.isDayOff,
                )
            },
        )
    }

    private fun day(date: LocalDate, bsMode: Boolean, today: LocalDate, hols: List<Holiday>, hasEvents: Boolean): DayUi {
        val bs = Bs.fromAd(date)
        return DayUi(
            epochDay = date.toEpochDays(),
            main = if (bsMode) Np.digits(bs.day) else date.dayOfMonth.toString(),
            corner = when {
                bsMode && date.dayOfMonth == 1 -> "${Np.adMonth(date)} 1"
                bsMode -> date.dayOfMonth.toString()
                bs.day == 1 -> Np.month(bs.month)
                else -> Np.digits(bs.day)
            },
            isToday = date == today,
            isDayOff = isDayOff(date, hols),
            isFestival = hols.isNotEmpty() && hols.none { it.isDayOff },
            hasEvents = hasEvents,
            description = buildString {
                append(Np.fullEn(bs)).append(", ").append(Np.ad(date))
                hols.forEach { append(", ").append(it.en) }
                if (hasEvents) append(", has events")
            },
        )
    }

    /** Null when the phone's date is outside the years we can convert. */
    fun today(today: LocalDate): TodayUi? {
        if (!Bs.inRange(today)) return null
        val hols = holidays.on(today)
        val next = holidays.next(today.plusDays(1))
        return TodayUi(
            bsText = "${Np.full(Bs.fromAd(today))}, ${Np.weekday(today)}",
            adText = Np.ad(today),
            isDayOff = isDayOff(today, hols),
            holidays = hols.map { it.title },
            next = next?.let {
                "Next: ${it.title} · ${Np.daysLeft(it.ad.toEpochDays() - today.toEpochDays())} · ${Np.adShort(it.ad)}"
            },
        )
    }

    companion object {
        fun isDayOff(date: LocalDate, holidays: List<Holiday>): Boolean =
            date.dayOfWeek == DayOfWeek.SATURDAY || holidays.any { it.isDayOff }
    }
}
