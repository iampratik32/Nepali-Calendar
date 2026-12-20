package app.patro.features.calendar.viewModel

import app.patro.data.utils.DataUpdate
import app.patro.data.utils.DataUpdateBus
import app.patro.data.utils.nowMs
import app.patro.data.utils.plusDays
import app.patro.data.utils.startMs
import app.patro.data.utils.today
import app.patro.data.utils.zone
import app.patro.features.calendar.di.CalendarInject
import app.patro.features.calendar.domain.entities.MonthPaging
import app.patro.features.calendar.domain.entities.MonthUi
import app.patro.features.calendar.domain.useCase.MonthUseCase
import app.patro.features.events.domain.useCase.EventDeviceUseCase
import app.patro.features.holidays.domain.useCase.HolidayStore
import app.patro.features.settings.domain.useCase.SettingsDatabaseUseCase
import app.patro.interfaces.ViewModelInterface
import app.patro.presentation.utils.collectNativelyForSwift
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.core.component.inject
import kotlin.coroutines.CoroutineContext

/** The month view, which is the home screen. Lives as long as the app's UI does. */
class CalendarViewModel : ViewModelInterface<CalendarState> {

    init {
        CalendarInject()
    }

    private val job = SupervisorJob()
    override val coroutineContext: CoroutineContext = Dispatchers.Main + job

    private val settings: SettingsDatabaseUseCase by inject()
    private val events: EventDeviceUseCase by inject()
    private val holidays: HolidayStore by inject()
    private val months: MonthUseCase by inject()

    private var today: LocalDate = today()
    private var paging = MonthPaging(adFirst = false)

    /** Epoch days with events, by page. Missing = not loaded yet. */
    private val eventDays = HashMap<Int, Set<Int>>()
    private val loading = HashMap<Int, Job>()

    private val _state = MutableStateFlow(CalendarState())
    override val state: StateFlow<CalendarState>
        get() = _state

    init {
        refresh()
        events.startObserving()
        launch { DataUpdateBus.updates.collect { onUpdate(it) } }
        refreshDeviceHolidays()
        launch { rollOverAtMidnight() }
    }

    private fun onUpdate(update: DataUpdate) {
        when (update) {
            DataUpdate.EVENTS -> {
                events.startObserving()
                reloadEvents()
                refresh()
                refreshDeviceHolidays()
            }

            // A synced calendar.json can change month lengths, and with them which days a page covers.
            DataUpdate.HOLIDAYS -> {
                reloadEvents()
                refresh()
            }

            DataUpdate.SETTINGS -> refresh()
            DataUpdate.SHOW_TODAY -> {
                refresh()
                _state.value = _state.value.copy(jumpToToday = _state.value.jumpToToday + 1)
            }
        }
    }

    /** The app came to the foreground: the date or the calendar permission may have changed. */
    fun onResume() {
        if (events.canRead() != _state.value.canReadCalendar) {
            DataUpdateBus.publish(DataUpdate.EVENTS)
        } else {
            refresh()
        }
    }

    /** One page of the month view. Cheap enough to call while drawing. */
    fun month(page: Int): MonthUi = months.month(paging.page(page), today, eventDays[page].orEmpty())

    /** Loads a page's event dots; [CalendarState.revision] changes when they arrive. */
    fun loadEvents(page: Int) {
        if (page in eventDays || loading[page]?.isActive == true) return
        loading[page] = launch {
            val month = paging.page(page)
            val days = events.events(month.first, month.endExclusive).keys.map { it.toEpochDays() }.toSet()
            eventDays[page] = days
            if (days.isNotEmpty()) bumpRevision()
        }
    }

    fun toggleAdFirst() {
        settings.updateSettings { it.copy(adFirst = !it.adFirst) }
        DataUpdateBus.publish(DataUpdate.SETTINGS)
    }

    private fun reloadEvents() {
        val shown = eventDays.keys + loading.keys
        clearEvents()
        shown.forEach { loadEvents(it) }
    }

    private fun clearEvents() {
        loading.values.forEach { it.cancel() }
        loading.clear()
        eventDays.clear()
    }

    private fun refresh() {
        val s = settings.getSettings()
        val old = _state.value
        if (s.adFirst != old.adFirst) clearEvents() // Page numbers now mean different months.
        today = today()
        paging = MonthPaging(s.adFirst)
        _state.value = old.copy(
            theme = s.theme,
            adFirst = s.adFirst,
            canReadCalendar = events.canRead(),
            today = months.today(today),
            todayEpochDay = today.toEpochDays(),
            pageCount = paging.count,
            todayPage = paging.pageOf(today),
            revision = old.revision + 1,
        )
    }

    private fun bumpRevision() {
        _state.value = _state.value.copy(revision = _state.value.revision + 1)
    }

    private fun refreshDeviceHolidays() {
        launch { if (holidays.refreshDevice()) DataUpdateBus.publish(DataUpdate.HOLIDAYS) }
    }

    /** Rolls the date over at local midnight while the app is open. */
    private suspend fun rollOverAtMidnight() {
        while (true) {
            val midnight = today().plusDays(1).startMs(zone())
            delay(midnight - nowMs() + 1_000)
            refresh()
        }
    }

    override fun collectStateFromSwift(flow: Flow<CalendarState>, onStateCollected: (CalendarState) -> Unit) {
        collectNativelyForSwift(flow, onStateCollected)
    }

    override fun cancelJob() {
        job.cancel()
    }
}
