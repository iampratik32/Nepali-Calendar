package app.patro.features.events.viewModel

import app.patro.data.utils.DataUpdate
import app.patro.data.utils.DataUpdateBus
import app.patro.data.utils.hm
import app.patro.data.utils.now
import app.patro.data.utils.plusWallClockMs
import app.patro.data.utils.today
import app.patro.data.utils.wallClockMsBetween
import app.patro.features.calendar.domain.entities.Bs
import app.patro.features.calendar.domain.entities.MonthPaging
import app.patro.features.calendar.domain.entities.MonthUi
import app.patro.features.calendar.domain.entities.Np
import app.patro.features.calendar.domain.useCase.MonthUseCase
import app.patro.features.events.domain.entities.CalendarInfo
import app.patro.features.events.domain.entities.EventDraft
import app.patro.features.events.domain.entities.Repeat
import app.patro.features.events.domain.useCase.EventDeviceUseCase
import app.patro.features.settings.domain.useCase.SettingsDatabaseUseCase
import app.patro.interfaces.ViewModelInterface
import app.patro.presentation.utils.collectNativelyForSwift
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.koin.core.component.inject
import kotlin.coroutines.CoroutineContext

/** Creates an event on [epochDay], or edits [eventId] when it's given. */
class EditorViewModel(epochDay: Int, eventId: String?) : ViewModelInterface<EditorState> {

    private val job = SupervisorJob()
    override val coroutineContext: CoroutineContext = Dispatchers.Main + job

    private val events: EventDeviceUseCase by inject()
    private val settings: SettingsDatabaseUseCase by inject()
    private val months: MonthUseCase by inject()

    private val paging = MonthPaging(settings.getSettings().adFirst)
    private var draft = newDraft(LocalDate.fromEpochDays(epochDay))
    private var calendars: List<CalendarInfo> = emptyList()

    private val _state = MutableStateFlow(EditorState())
    override val state: StateFlow<EditorState>
        get() = _state

    init {
        launch {
            if (eventId != null) {
                val loaded = events.load(eventId)
                if (loaded == null) {
                    _state.value = _state.value.copy(isFinished = true)
                    return@launch
                }
                draft = loaded
            }
            calendars = events.calendars().filter { it.writable }
            if (calendars.none { it.id == draft.calendarId }) {
                val preferred = events.defaultCalendarId()
                val pick = calendars.firstOrNull { it.id == preferred } ?: calendars.firstOrNull()
                draft = draft.copy(calendarId = pick?.id)
            }
            show()
        }
    }

    /** Next full hour today, 09:00 on other days; one hour long. */
    private fun newDraft(date: LocalDate): EventDraft {
        val now = now().time
        val time = if (date == today() && now.hour < 23) LocalTime(now.hour + 1, 0) else LocalTime(9, 0)
        val start = LocalDateTime(date, time)
        return EventDraft(
            start = start,
            end = start.plusWallClockMs(HOUR_MS),
            calendarId = settings.getSettings().lastEditCalendar,
            reminder = 10,
        )
    }

    fun setTitle(title: String) = edit { it.copy(title = title) }

    fun setAllDay(allDay: Boolean) = edit { it.copy(allDay = allDay) }

    fun setCalendar(id: String) = edit { it.copy(calendarId = id) }

    /** [minutes]: null = no reminder. */
    fun setReminder(minutes: Int?) = edit { it.copy(reminder = minutes) }

    fun setRepeat(index: Int) = edit { it.copy(repeat = Repeat.entries[index]) }

    fun setDate(isStart: Boolean, epochDay: Int) {
        val date = LocalDate.fromEpochDays(epochDay)
        if (isStart) moveStart(LocalDateTime(date, draft.start.time))
        else edit { it.copy(end = LocalDateTime(date, it.end.time)) }
    }

    fun setTime(isStart: Boolean, hour: Int, minute: Int) {
        val time = LocalTime(hour, minute)
        if (isStart) moveStart(LocalDateTime(draft.start.date, time))
        else edit { it.copy(end = LocalDateTime(it.end.date, time)) }
    }

    /** Moving the start keeps the duration. */
    private fun moveStart(start: LocalDateTime) = edit {
        it.copy(start = start, end = start.plusWallClockMs(wallClockMsBetween(it.start, it.end)))
    }

    private fun edit(change: (EventDraft) -> EventDraft) {
        draft = change(draft)
        show()
    }

    fun save() {
        if (_state.value.isBusy) return
        val d = draft
        val problem = when {
            d.title.isBlank() -> "Add a title"
            calendars.none { it.id == d.calendarId } -> "No writable calendar on this phone"
            if (d.allDay) d.end.date < d.start.date else d.end < d.start -> "End is before start"
            else -> null
        }
        if (problem != null) {
            _state.value = _state.value.copy(error = problem)
            return
        }
        finishWith("Couldn't save") { events.save(d) }
    }

    fun delete() {
        val id = draft.id ?: return
        if (_state.value.isBusy) return
        finishWith("Couldn't delete") { events.delete(id) }
    }

    private fun finishWith(fallbackError: String, action: suspend () -> Unit) {
        _state.value = _state.value.copy(isBusy = true, error = null)
        launch {
            try {
                action()
                DataUpdateBus.publish(DataUpdate.EVENTS)
                _state.value = _state.value.copy(isBusy = false, isFinished = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(isBusy = false, error = e.message ?: fallbackError)
            }
        }
    }

    // Date picker: the same month grid as the home screen.
    val pickerPageCount: Int get() = paging.count
    fun pickerPageOf(epochDay: Int): Int = paging.pageOf(LocalDate.fromEpochDays(epochDay))
    fun pickerMonth(page: Int): MonthUi = months.month(paging.page(page), today())

    fun describe(epochDay: Int): DateTimeUi = ui(LocalDateTime(LocalDate.fromEpochDays(epochDay), LocalTime(0, 0)))

    private fun show() {
        val d = draft
        _state.value = _state.value.copy(
            isReady = true,
            isNew = d.id == null,
            title = d.title,
            allDay = d.allDay,
            start = ui(d.start),
            end = ui(d.end),
            calendars = calendars,
            calendar = calendars.firstOrNull { it.id == d.calendarId },
            reminders = buildList {
                REMINDERS.forEach { (minutes, label) -> add(ReminderOption(minutes, label, minutes == d.reminder)) }
                // Keep an existing reminder that isn't one of our presets.
                if (none { it.selected }) add(ReminderOption(d.reminder, "${d.reminder} min", selected = true))
            },
            repeats = Repeat.entries
                .filter { it != Repeat.CUSTOM || d.customRrule != null }
                .map { RepeatOption(it.ordinal, it.label, it == d.repeat) },
            isSeries = d.id != null && d.repeat != Repeat.NONE,
            error = null,
        )
    }

    private fun ui(at: LocalDateTime) = DateTimeUi(
        epochDay = at.date.toEpochDays(),
        bsText = if (Bs.inRange(at.date)) Np.full(Bs.fromAd(at.date)) else "",
        adText = Np.ad(at.date),
        time = at.time.hm(),
        hour = at.hour,
        minute = at.minute,
    )

    override fun collectStateFromSwift(flow: Flow<EditorState>, onStateCollected: (EditorState) -> Unit) {
        collectNativelyForSwift(flow, onStateCollected)
    }

    override fun cancelJob() {
        job.cancel()
    }

    private companion object {
        const val HOUR_MS = 3_600_000L
        val REMINDERS: List<Pair<Int?, String>> =
            listOf(null to "None", 10 to "10 min", 30 to "30 min", 60 to "1 hour", 1440 to "1 day")
    }
}
