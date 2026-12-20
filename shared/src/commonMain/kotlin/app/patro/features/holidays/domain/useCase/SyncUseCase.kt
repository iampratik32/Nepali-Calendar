package app.patro.features.holidays.domain.useCase

import app.patro.data.utils.DataUpdate
import app.patro.data.utils.DataUpdateBus
import app.patro.data.utils.nowMs
import app.patro.features.calendar.domain.entities.Bs
import app.patro.features.holidays.domain.entities.CalendarData
import app.patro.features.holidays.domain.entities.DataFormatException
import app.patro.features.holidays.domain.entities.DataIndex
import app.patro.features.holidays.domain.entities.HolidayFile
import app.patro.features.settings.domain.useCase.SettingsDatabaseUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

data class SyncResult(val ok: Boolean, val summary: String)

/**
 * Manual Sync: fetches `index.json`, then any calendar/holiday file whose upstream version is
 * newer than ours. Each file is validated before it replaces the old one, so a bad download never
 * leaves invalid data behind.
 */
class SyncUseCase : KoinComponent {
    private val remote: HolidayRemoteUseCase by inject()
    private val database: HolidayDatabaseUseCase by inject()
    private val settings: SettingsDatabaseUseCase by inject()
    private val store: HolidayStore by inject()

    suspend fun run(): SyncResult = withContext(Dispatchers.IO) {
        store.ensureLoaded()
        val result = try {
            val changes = download()
            val summary = if (changes.isEmpty()) "Already up to date" else changes.joinToString("\n")
            settings.updateSettings { it.copy(lastSync = nowMs(), lastSyncSummary = summary) }
            SyncResult(true, summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: DataFormatException) {
            SyncResult(false, "Rejected: ${e.message}. Kept existing data.")
        } catch (e: Exception) {
            SyncResult(false, "Sync failed: ${e.message ?: e::class.simpleName}. Kept existing data.")
        }
        // Also after a failure: an earlier file in this run may have been saved.
        store.reload()
        DataUpdateBus.publish(DataUpdate.HOLIDAYS)
        result
    }

    private suspend fun download(): List<String> {
        val index = DataIndex.parse(remote.fetchIndex())
        val changes = ArrayList<String>()

        // 1. Calendar first, so holiday files are checked against the newest month lengths.
        if (index.calendarVersion > settings.getSettings().calendarVersion) {
            val text = remote.fetchCalendar()
            val table = CalendarData.parse(text)
            database.saveCalendar(text)
            Bs.install(table)
            settings.updateSettings { it.copy(calendarVersion = index.calendarVersion) }
            changes += "Calendar data updated (v${index.calendarVersion})"
        }

        // 2. Holiday files.
        for ((year, remoteVersion) in index.holidays.entries.sortedBy { it.key }) {
            if (remoteVersion <= store.localVersion(year)) continue
            val text = remote.fetchHolidays(year)
            val parsed = try {
                HolidayFile.parse(text)
            } catch (e: DataFormatException) {
                throw DataFormatException("$year.json: ${e.message}")
            }
            if (parsed.bsYear != year) throw DataFormatException("$year.json says bsYear ${parsed.bsYear}")
            database.saveHolidays(year, text)
            changes += describe(year, store.file(year), parsed)
        }
        return changes
    }

    private fun describe(year: Int, before: HolidayFile?, after: HolidayFile): String {
        if (before == null) return "$year: ${after.holidays.size} holidays"
        val old = before.holidays.map { it.bs to it.en }.toSet()
        val new = after.holidays.map { it.bs to it.en }.toSet()
        val added = (new - old).size
        val removed = (old - new).size
        val parts = buildList {
            if (added > 0) add("$added added")
            if (removed > 0) add("$removed removed")
            if (isEmpty()) add("details updated")
        }
        return "$year: ${parts.joinToString(", ")}"
    }
}
