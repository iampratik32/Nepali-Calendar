package app.patro.features.settings.domain.entities

/** All app settings. */
data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** Gregorian months with BS dates in the corner, instead of the other way round. */
    val adFirst: Boolean = false,
    /** Epoch milliseconds; 0 = never. */
    val lastSync: Long = 0,
    val lastSyncSummary: String = "",
    /** Version of the synced `calendar.json`; 0 = using the bundled table. */
    val calendarVersion: Int = 0,
    /** Calendar ids the user chose to show. `null` = not chosen yet (show all visible ones). */
    val calendarIds: Set<String>? = null,
    /** Calendars treated as holiday sources. `null` = auto-detect public-holiday calendars. */
    val holidayCalendarIds: Set<String>? = null,
    /** Calendar id last used in the event editor. */
    val lastEditCalendar: String? = null,
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
}
