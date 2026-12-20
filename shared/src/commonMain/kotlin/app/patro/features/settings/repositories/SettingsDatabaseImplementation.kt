package app.patro.features.settings.repositories

import app.patro.features.settings.domain.entities.AppSettings
import app.patro.features.settings.domain.entities.ThemeMode
import app.patro.features.settings.domain.interfaces.SettingsDatabaseInterface
import org.koin.core.component.KoinComponent
import sql.AppDatabase

class SettingsDatabaseImplementation(private val database: Lazy<AppDatabase>) :
    SettingsDatabaseInterface, KoinComponent {

    private val queries get() = database.value.appSettingsQueries

    override fun getSettings(): AppSettings {
        val row = queries.findSettings().executeAsOneOrNull() ?: return AppSettings()
        return AppSettings(
            theme = ThemeMode.entries.getOrElse(row.theme.toInt()) { ThemeMode.SYSTEM },
            adFirst = row.ad_first != 0L,
            lastSync = row.last_sync,
            lastSyncSummary = row.last_sync_summary,
            calendarVersion = row.calendar_version.toInt(),
            calendarIds = row.calendar_ids?.toIds(),
            holidayCalendarIds = row.holiday_calendar_ids?.toIds(),
            lastEditCalendar = row.last_edit_calendar,
        )
    }

    override fun updateSettings(change: (AppSettings) -> AppSettings) {
        database.value.transaction {
            val s = change(getSettings())
            queries.insertOrReplaceSettings(
                theme = s.theme.ordinal.toLong(),
                ad_first = if (s.adFirst) 1 else 0,
                last_sync = s.lastSync,
                last_sync_summary = s.lastSyncSummary,
                calendar_version = s.calendarVersion.toLong(),
                calendar_ids = s.calendarIds?.joinToString("\n"),
                holiday_calendar_ids = s.holidayCalendarIds?.joinToString("\n"),
                last_edit_calendar = s.lastEditCalendar,
            )
        }
    }

    private fun String.toIds(): Set<String> = split('\n').filter { it.isNotEmpty() }.toSet()
}
