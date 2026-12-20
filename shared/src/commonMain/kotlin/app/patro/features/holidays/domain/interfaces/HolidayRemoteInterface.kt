package app.patro.features.holidays.domain.interfaces

/** Raw data files, exactly as published. Parsing and validation happen in Sync. */
interface HolidayRemoteInterface {
    suspend fun fetchIndex(): String
    suspend fun fetchCalendar(): String
    suspend fun fetchHolidays(year: Int): String
}
