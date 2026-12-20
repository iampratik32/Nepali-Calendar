package app.patro.features.holidays.domain.useCase

import app.patro.data.utils.err
import app.patro.data.utils.plusYears
import app.patro.data.utils.today
import app.patro.features.calendar.domain.entities.Bs
import app.patro.features.events.domain.useCase.EventDeviceUseCase
import app.patro.features.holidays.domain.entities.CalendarData
import app.patro.features.holidays.domain.entities.DataFormatException
import app.patro.features.holidays.domain.entities.Holiday
import app.patro.features.holidays.domain.entities.HolidayFile
import app.patro.features.holidays.domain.entities.HolidayMerge
import app.patro.features.holidays.domain.entities.HolidaySeeds
import app.patro.features.settings.domain.useCase.SettingsDatabaseUseCase
import kotlinx.datetime.LocalDate
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.concurrent.Volatile

/**
 * Holiday data in memory, shared by every screen and widget (a Koin single).
 *
 * - Month lengths: bundled in code (`BsData`); a synced `calendar.json` wins if there is one.
 * - Holidays: bundled seeds (`HolidaySeeds`); a synced file wins if its version is at least as high.
 * - Plus entries from the phone's own holiday calendars, see [refreshDevice].
 */
class HolidayStore : KoinComponent {
    private val database: HolidayDatabaseUseCase by inject()
    private val settings: SettingsDatabaseUseCase by inject()
    private val events: EventDeviceUseCase by inject()

    @Volatile
    private var files: Map<Int, HolidayFile> = emptyMap()

    @Volatile
    private var device: Map<LocalDate, List<Holiday>> = emptyMap()

    @Volatile
    private var loaded = false

    /** Small (a few KB of JSON). Must run before anything converts dates. */
    fun ensureLoaded() {
        if (!loaded) reload()
    }

    fun reload() {
        loadCalendar()
        val result = HashMap<Int, HolidayFile>()
        for ((year, text) in HolidaySeeds.FILES) parse(year, text)?.let { result[year] = it }
        for ((year, text) in database.getHolidays()) {
            val synced = parse(year, text) ?: continue
            if (synced.version >= localVersion(year, result)) result[year] = synced
        }
        files = result
        loaded = true
    }

    private fun parse(year: Int, text: String): HolidayFile? = try {
        HolidayFile.parse(text).takeIf { it.bsYear == year }
    } catch (e: DataFormatException) {
        err("Bad holiday file $year: ${e.message}")
        null
    }

    private fun loadCalendar() {
        val text = database.getCalendar() ?: return
        try {
            Bs.install(CalendarData.parse(text))
        } catch (e: DataFormatException) {
            err("Ignoring bad calendar.json: ${e.message}")
            settings.updateSettings { it.copy(calendarVersion = 0) }
        }
    }

    /**
     * Re-reads holidays from the phone's holiday calendars for about a year back and two ahead.
     * Returns true if anything changed.
     */
    suspend fun refreshDevice(): Boolean {
        val today = today()
        val fresh = events.holidays(today.plusYears(-1), today.plusYears(2))
        if (fresh == device) return false
        device = fresh
        return true
    }

    /** Number of distinct holidays read from the phone's holiday calendars. */
    fun deviceCount(): Int = device.values.sumOf { day -> day.distinctBy { HolidayMerge.norm(it.en) }.size }

    /** Number of holidays in Patro's own files. */
    fun ownCount(): Int = files.values.sumOf { it.holidays.size }

    fun localVersion(year: Int): Int = localVersion(year, files)
    private fun localVersion(year: Int, from: Map<Int, HolidayFile>): Int = from[year]?.version ?: -1

    fun file(year: Int): HolidayFile? = files[year]

    /** Holidays on [date] that pass the display rule: Patro's data plus the phone's holiday calendars. */
    fun on(date: LocalDate): List<Holiday> {
        if (!Bs.inRange(date)) return emptyList()
        val own = files[Bs.fromAd(date).year]?.holidays?.filter { it.ad == date && it.isShown }.orEmpty()
        return HolidayMerge.merge(own, device[date].orEmpty())
    }

    /** Next shown holiday on or after [from], within about a year. */
    fun next(from: LocalDate): Holiday? {
        if (!Bs.inRange(from)) return null
        val year = Bs.fromAd(from).year
        val own = (year..year + 1)
            .flatMap { files[it]?.holidays.orEmpty() }
            .filter { it.isShown && it.ad >= from }
            .minByOrNull { it.ad }
        val other = device.entries
            .filter { it.key >= from && it.value.isNotEmpty() }
            .minByOrNull { it.key }
        return when {
            other == null -> own
            own == null || other.key < own.ad -> on(other.key).firstOrNull() ?: other.value.first()
            else -> own
        }
    }
}
