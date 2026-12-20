package app.patro.features.events.viewModel

import app.patro.features.events.domain.entities.CalendarInfo

data class EditorState(
    /** False while an existing event is being read. */
    val isReady: Boolean = false,
    val isNew: Boolean = true,
    val title: String = "",
    val allDay: Boolean = false,
    val start: DateTimeUi = DateTimeUi(),
    val end: DateTimeUi = DateTimeUi(),
    val calendars: List<CalendarInfo> = emptyList(),
    val calendar: CalendarInfo? = null,
    val reminders: List<ReminderOption> = emptyList(),
    val repeats: List<RepeatOption> = emptyList(),
    /** An existing event with a repeat rule: saving or deleting affects every occurrence. */
    val isSeries: Boolean = false,
    val error: String? = null,
    val isBusy: Boolean = false,
    /** Saved, deleted or gone: leave the editor. */
    val isFinished: Boolean = false,
)

data class DateTimeUi(
    val epochDay: Int = 0,
    /** Empty when the date is outside the years we can convert. */
    val bsText: String = "",
    val adText: String = "",
    val time: String = "",
    val hour: Int = 0,
    val minute: Int = 0,
)

/** [minutes]: null = no reminder. */
data class ReminderOption(val minutes: Int?, val label: String, val selected: Boolean)

/** [index] is the rule's position in `Repeat`. */
data class RepeatOption(val index: Int, val label: String, val selected: Boolean)
