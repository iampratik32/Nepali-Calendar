package app.patro.features.calendar.viewModel

import app.patro.features.calendar.domain.entities.TodayUi
import app.patro.features.settings.domain.entities.ThemeMode

data class CalendarState(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val adFirst: Boolean = false,
    val canReadCalendar: Boolean = false,
    val today: TodayUi? = null,
    val todayEpochDay: Int = 0,
    val pageCount: Int = 0,
    /** The page that shows the current month. */
    val todayPage: Int = 0,
    /** Bumped whenever a month may look different; re-read [CalendarViewModel.month] when it changes. */
    val revision: Int = 0,
    /** Bumped to make the month view go back to the current month. */
    val jumpToToday: Int = 0,
)
