package app.patro.features.holidays.repositories

import app.patro.features.holidays.domain.interfaces.HolidayDatabaseInterface
import org.koin.core.component.KoinComponent
import sql.AppDatabase

class HolidayDatabaseImplementation(private val database: Lazy<AppDatabase>) : HolidayDatabaseInterface, KoinComponent {

    private val queries get() = database.value.syncedFileQueries

    override fun getCalendar(): String? =
        queries.selectAllFiles().executeAsList().firstOrNull { it.name == CALENDAR }?.body

    override fun saveCalendar(text: String) {
        queries.insertOrReplaceFile(CALENDAR, text)
    }

    override fun getHolidays(): Map<Int, String> = queries.selectAllFiles().executeAsList()
        .mapNotNull { file ->
            val year = file.name.removeSurrounding(HOLIDAYS_PREFIX, JSON).toIntOrNull() ?: return@mapNotNull null
            year to file.body
        }.toMap()

    override fun saveHolidays(year: Int, text: String) {
        queries.insertOrReplaceFile("$HOLIDAYS_PREFIX$year$JSON", text)
    }

    private companion object {
        const val CALENDAR = "calendar.json"
        const val HOLIDAYS_PREFIX = "holidays/"
        const val JSON = ".json"
    }
}
