package app.patro.features.settings.viewModel

import app.patro.features.settings.domain.entities.ThemeMode

data class SettingsState(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val adFirst: Boolean = false,
    val canReadCalendar: Boolean = false,
    val accounts: List<AccountUi> = emptyList(),
    val deviceHolidays: String = "",
    val deviceHolidaysHint: String = "",
    val builtInHolidays: String = "",
    val lastSync: String = "",
    val isSyncing: Boolean = false,
    val syncMessage: String? = null,
    val syncFailed: Boolean = false,
    val about: String = "",
)

data class AccountUi(val name: String, val calendars: List<CalendarChoice>)

data class CalendarChoice(
    val id: String,
    val name: String,
    val color: Long,
    /** Its events show as dots. */
    val isShown: Boolean,
    /** Its entries show as holidays. */
    val isHoliday: Boolean,
)
