package app.patro.features.events.domain.useCase

import app.patro.data.utils.DataUpdate
import app.patro.data.utils.DataUpdateBus
import app.patro.data.utils.zone
import app.patro.features.events.domain.entities.CalendarInfo
import app.patro.features.events.domain.entities.EventDraft
import app.patro.features.events.domain.entities.EventItem
import app.patro.features.events.domain.interfaces.EventDeviceInterface
import app.patro.features.holidays.domain.entities.Holiday
import app.patro.features.holidays.domain.entities.HolidayMerge
import app.patro.features.settings.domain.useCase.SettingsDatabaseUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Calendar access with the user's calendar choices applied. Everything slow runs off the main thread. */
class EventDeviceUseCase : KoinComponent {
    private val device: EventDeviceInterface by inject()
    private val settings: SettingsDatabaseUseCase by inject()

    fun canRead(): Boolean = device.canRead()

    /** Tells every screen and widget when the phone's calendars change. */
    fun startObserving() {
        if (device.canRead()) device.observe { DataUpdateBus.publish(DataUpdate.EVENTS) }
    }

    suspend fun calendars(): List<CalendarInfo> = io { if (device.canRead()) device.calendars() else emptyList() }

    suspend fun defaultCalendarId(): String? = io { device.defaultCalendarId() }

    /**
     * Calendars whose entries are treated as holidays (red dates) instead of events (dots):
     * the user's choice in Settings, or the auto-detected public-holiday calendars.
     */
    suspend fun holidayCalendarIds(all: List<CalendarInfo>? = null): Set<String> =
        settings.getSettings().holidayCalendarIds
            ?: (all ?: calendars()).filter { it.looksLikeHolidays }.map { it.id }.toSet()

    /** Holidays from the phone's holiday calendars over [from, toExclusive), keyed by date. */
    suspend fun holidays(from: LocalDate, toExclusive: LocalDate): Map<LocalDate, List<Holiday>> {
        if (!canRead()) return emptyMap()
        val ids = holidayCalendarIds()
        if (ids.isEmpty()) return emptyMap()
        val items = io { device.instances(from, toExclusive, only = ids, except = emptySet(), visibleOnly = false) }
        return byDate(items, from, toExclusive).mapValues { (date, list) ->
            list.mapNotNull { HolidayMerge.fromCalendarEvent(it.title, it.description, date) }
        }.filterValues { it.isNotEmpty() }
    }

    /** Events over [from, toExclusive), grouped by the local dates they cover. */
    suspend fun events(from: LocalDate, toExclusive: LocalDate): Map<LocalDate, List<EventItem>> {
        if (!canRead()) return emptyMap()
        val chosen = settings.getSettings().calendarIds
        if (chosen != null && chosen.isEmpty()) return emptyMap()
        // Holiday calendars show as holidays (red), not as event dots.
        val holidayIds = holidayCalendarIds()
        val items = io { device.instances(from, toExclusive, only = chosen, except = holidayIds, visibleOnly = true) }
        return byDate(items, from, toExclusive)
    }

    suspend fun load(eventId: String): EventDraft? = io { if (device.canRead()) device.load(eventId) else null }

    suspend fun save(draft: EventDraft) {
        io { device.save(draft) }
        settings.updateSettings { it.copy(lastEditCalendar = draft.calendarId) }
    }

    suspend fun delete(eventId: String) = io { device.delete(eventId) }

    private fun byDate(items: List<EventItem>, from: LocalDate, toExclusive: LocalDate): Map<LocalDate, List<EventItem>> {
        val zone = zone()
        val result = LinkedHashMap<LocalDate, MutableList<EventItem>>()
        for (item in items) for (date in item.dates(zone)) {
            if (date >= from && date < toExclusive) result.getOrPut(date) { ArrayList() } += item
        }
        return result
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }
}
