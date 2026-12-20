package app.patro.features.holidays.domain.interfaces

interface HolidayDatabaseInterface {
    /** The synced `calendar.json`, or null when the bundled month lengths are in use. */
    fun getCalendar(): String?
    fun saveCalendar(text: String)

    /** Synced holiday files by BS year. */
    fun getHolidays(): Map<Int, String>
    fun saveHolidays(year: Int, text: String)
}
