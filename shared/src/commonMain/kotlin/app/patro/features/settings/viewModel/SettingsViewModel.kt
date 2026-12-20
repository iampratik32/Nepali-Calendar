package app.patro.features.settings.viewModel

import app.patro.data.utils.DataUpdate
import app.patro.data.utils.DataUpdateBus
import app.patro.data.utils.hm
import app.patro.data.utils.toLocal
import app.patro.data.utils.zone
import app.patro.features.calendar.domain.entities.Bs
import app.patro.features.calendar.domain.entities.Np
import app.patro.features.events.domain.entities.CalendarInfo
import app.patro.features.events.domain.useCase.EventDeviceUseCase
import app.patro.features.holidays.domain.useCase.HolidayStore
import app.patro.features.holidays.domain.useCase.SyncUseCase
import app.patro.features.settings.domain.entities.ThemeMode
import app.patro.features.settings.domain.useCase.SettingsDatabaseUseCase
import app.patro.interfaces.ViewModelInterface
import app.patro.presentation.utils.collectNativelyForSwift
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.koin.core.component.inject
import kotlin.coroutines.CoroutineContext

class SettingsViewModel : ViewModelInterface<SettingsState> {

    private val job = SupervisorJob()
    override val coroutineContext: CoroutineContext = Dispatchers.Main + job

    private val settings: SettingsDatabaseUseCase by inject()
    private val events: EventDeviceUseCase by inject()
    private val holidays: HolidayStore by inject()
    private val sync: SyncUseCase by inject()

    private var calendars: List<CalendarInfo> = emptyList()
    private var holidayIds: Set<String> = emptySet()

    private val _state = MutableStateFlow(SettingsState())
    override val state: StateFlow<SettingsState>
        get() = _state

    init {
        show()
        loadCalendars()
        launch {
            DataUpdateBus.updates.collect {
                show()
                if (it == DataUpdate.EVENTS) loadCalendars()
            }
        }
    }

    private fun loadCalendars() {
        launch {
            calendars = events.calendars()
            holidayIds = events.holidayCalendarIds(calendars)
            show()
        }
    }

    fun setTheme(theme: ThemeMode) {
        settings.updateSettings { it.copy(theme = theme) }
        DataUpdateBus.publish(DataUpdate.SETTINGS)
    }

    fun setAdFirst(adFirst: Boolean) {
        settings.updateSettings { it.copy(adFirst = adFirst) }
        DataUpdateBus.publish(DataUpdate.SETTINGS)
    }

    fun toggleCalendar(id: String) {
        settings.updateSettings { s ->
            val shown = s.calendarIds ?: calendars.map { it.id }.toSet()
            s.copy(calendarIds = if (id in shown) shown - id else shown + id)
        }
        DataUpdateBus.publish(DataUpdate.EVENTS)
    }

    fun toggleHolidayCalendar(id: String) {
        holidayIds = if (id in holidayIds) holidayIds - id else holidayIds + id
        settings.updateSettings { it.copy(holidayCalendarIds = holidayIds) }
        DataUpdateBus.publish(DataUpdate.EVENTS)
    }

    fun syncNow() {
        if (_state.value.isSyncing) return
        _state.value = _state.value.copy(isSyncing = true, syncMessage = null)
        launch {
            val result = sync.run()
            _state.value = _state.value.copy(isSyncing = false, syncMessage = result.summary, syncFailed = !result.ok)
            show()
        }
    }

    private fun show() {
        val s = settings.getSettings()
        val count = holidays.deviceCount()
        _state.value = _state.value.copy(
            theme = s.theme,
            adFirst = s.adFirst,
            canReadCalendar = events.canRead(),
            accounts = calendars.groupBy { it.account }.map { (account, list) ->
                AccountUi(account, list.map { c ->
                    CalendarChoice(
                        id = c.id,
                        name = c.name,
                        color = c.color,
                        isShown = s.calendarIds?.contains(c.id) ?: true,
                        isHoliday = c.id in holidayIds,
                    )
                })
            },
            deviceHolidays = if (count > 0) "From your calendars: $count holidays" else "From your calendars: none",
            deviceHolidaysHint = if (count > 0) "From calendars marked \"Holidays\" below."
            else "Mark a \"Holidays in Nepal\" calendar as Holidays below.",
            builtInHolidays = "Built into Patro: ${holidays.ownCount()}",
            lastSync = if (s.lastSync == 0L) "Never synced" else {
                val at = s.lastSync.toLocal(zone())
                "Last synced: ${Np.adShort(at.date)} ${at.year}, ${at.time.hm()}"
            },
            about = "BS ${Bs.minYear}–${Bs.maxYear} · no ads, no tracking, network only when you tap Sync.",
        )
    }

    override fun collectStateFromSwift(flow: Flow<SettingsState>, onStateCollected: (SettingsState) -> Unit) {
        collectNativelyForSwift(flow, onStateCollected)
    }

    override fun cancelJob() {
        job.cancel()
    }
}
