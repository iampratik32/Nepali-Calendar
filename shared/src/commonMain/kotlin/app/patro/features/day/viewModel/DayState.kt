package app.patro.features.day.viewModel

data class DayState(
    val epochDay: Int = 0,
    /** BS day in Devanagari digits. */
    val day: String = "",
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val isDayOff: Boolean = false,
    val holidays: List<HolidayRow> = emptyList(),
    val events: List<EventRow> = emptyList(),
    val canReadCalendar: Boolean = false,
)

data class HolidayRow(val title: String, val subtitle: String, val isDayOff: Boolean)

data class EventRow(val eventId: String, val title: String, val time: String, val color: Long)
