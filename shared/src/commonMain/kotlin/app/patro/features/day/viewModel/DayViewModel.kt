package app.patro.features.day.viewModel

import app.patro.data.utils.DataUpdateBus
import app.patro.data.utils.hm
import app.patro.data.utils.plusDays
import app.patro.data.utils.toLocal
import app.patro.data.utils.zone
import app.patro.features.calendar.domain.entities.Bs
import app.patro.features.calendar.domain.entities.Np
import app.patro.features.calendar.domain.useCase.MonthUseCase
import app.patro.features.events.domain.entities.EventItem
import app.patro.features.events.domain.useCase.EventDeviceUseCase
import app.patro.features.holidays.domain.useCase.HolidayStore
import app.patro.interfaces.ViewModelInterface
import app.patro.presentation.components.Strings
import app.patro.presentation.utils.collectNativelyForSwift
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.core.component.inject
import kotlin.coroutines.CoroutineContext

/** The sheet for one date: its names in both calendars, holidays and events. */
class DayViewModel(epochDay: Int) : ViewModelInterface<DayState> {

    private val job = SupervisorJob()
    override val coroutineContext: CoroutineContext = Dispatchers.Main + job

    private val events: EventDeviceUseCase by inject()
    private val holidays: HolidayStore by inject()

    private val date = LocalDate.fromEpochDays(epochDay)

    private val _state = MutableStateFlow(DayState(epochDay = epochDay))
    override val state: StateFlow<DayState>
        get() = _state

    init {
        load()
        launch { DataUpdateBus.updates.collect { load() } }
    }

    private fun load() {
        val bs = Bs.fromAd(date)
        val hols = holidays.on(date)
        _state.value = _state.value.copy(
            day = Np.digits(bs.day),
            title = Np.subtitle(bs, date),
            subtitle = "${Np.ad(date)} · ${Np.fullEn(bs)}",
            description = Np.fullEn(bs),
            isDayOff = MonthUseCase.isDayOff(date, hols),
            holidays = hols.map { h ->
                HolidayRow(
                    title = h.title,
                    subtitle = listOf(
                        h.subtitle,
                        if (h.isDayOff) "public holiday" else "festival",
                        if (h.fromGoogle) "from your calendar" else "",
                    ).filter { it.isNotBlank() }.joinToString(" · "),
                    isDayOff = h.isDayOff,
                )
            },
            canReadCalendar = events.canRead(),
        )
        launch {
            val rows = events.events(date, date.plusDays(1))[date].orEmpty().map { row(it) }
            _state.value = _state.value.copy(events = rows)
        }
    }

    private fun row(e: EventItem): EventRow {
        val zone = zone()
        val time = if (e.allDay) Strings.ALL_DAY else "${e.begin.toLocal(zone).time.hm()}–${e.end.toLocal(zone).time.hm()}"
        return EventRow(
            eventId = e.eventId,
            title = e.title.ifBlank { Strings.NO_TITLE },
            time = if (e.recurring) "$time · repeats" else time,
            color = e.color,
        )
    }

    override fun collectStateFromSwift(flow: Flow<DayState>, onStateCollected: (DayState) -> Unit) {
        collectNativelyForSwift(flow, onStateCollected)
    }

    override fun cancelJob() {
        job.cancel()
    }
}
