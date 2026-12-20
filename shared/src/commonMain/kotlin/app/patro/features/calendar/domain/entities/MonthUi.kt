package app.patro.features.calendar.domain.entities

/** Everything a month grid draws, already worked out, so both apps show exactly the same thing. */
data class MonthUi(
    val title: String,
    val subtitle: String,
    /** Sunday first. */
    val weekdays: List<String>,
    /** Empty cells before day 1. */
    val lead: Int,
    val days: List<DayUi>,
    /** Holidays this month, listed under the grid like a paper patro's footer. */
    val holidays: List<HolidayLine>,
)

data class DayUi(
    val epochDay: Int,
    val main: String,
    /** The other calendar's date. */
    val corner: String,
    val isToday: Boolean,
    /** Saturday or a public holiday. */
    val isDayOff: Boolean,
    /** A festival that isn't a day off. */
    val isFestival: Boolean,
    val hasEvents: Boolean,
    /** For screen readers. */
    val description: String,
)

data class HolidayLine(val text: String, val isDayOff: Boolean)

/** The card above the month grid: today in both calendars. */
data class TodayUi(
    val bsText: String,
    val adText: String,
    val isDayOff: Boolean,
    val holidays: List<String>,
    val next: String?,
)
