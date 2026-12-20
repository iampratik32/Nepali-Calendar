package app.patro.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.patro.components.Dot
import app.patro.components.MonthGrid
import app.patro.components.PatroCard
import app.patro.components.PatroSwitch
import app.patro.components.Pill
import app.patro.components.RoundButton
import app.patro.components.SectionLabel
import app.patro.components.SpacedRow
import app.patro.components.TopBar
import app.patro.features.events.viewModel.DateTimeUi
import app.patro.features.events.viewModel.EditorState
import app.patro.features.events.viewModel.EditorViewModel
import app.patro.presentation.components.Strings
import app.patro.utils.rememberViewModel
import app.patro.wrappers.LocalColors
import app.patro.wrappers.Type

/** Which end of the event a date or time dialog is editing. */
private enum class Picker(val isStart: Boolean, val isDate: Boolean) {
    START_DATE(true, true), START_TIME(true, false), END_DATE(false, true), END_TIME(false, false)
}

@Composable
fun EditorScreen(epochDay: Int, eventId: String?, onNavigateBack: () -> Unit) {
    val c = LocalColors.current
    val viewModel = rememberViewModel { EditorViewModel(epochDay, eventId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var picker by remember { mutableStateOf<Picker?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(state.isFinished) { if (state.isFinished) onNavigateBack() }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        TopBar(if (eventId == null) Strings.NEW_EVENT else Strings.EDIT_EVENT, onBack = onNavigateBack) {
            Pill(Strings.SAVE, enabled = state.isReady && !state.isBusy, onClick = { viewModel.save() })
        }
        if (!state.isReady) return@Column
        Spacer(Modifier.height(16.dp))
        TitleCard(state.title) { viewModel.setTitle(it) }
        Spacer(Modifier.height(12.dp))
        PatroCard {
            SpacedRow {
                Text(Strings.ALL_DAY, style = Type.body, color = c.fg)
                PatroSwitch(state.allDay) { viewModel.setAllDay(it) }
            }
            Spacer(Modifier.height(12.dp))
            DateTimeRow(Strings.STARTS, state.start, state.allDay, { picker = Picker.START_DATE }, { picker = Picker.START_TIME })
            Spacer(Modifier.height(12.dp))
            DateTimeRow(Strings.ENDS, state.end, state.allDay, { picker = Picker.END_DATE }, { picker = Picker.END_TIME })
        }
        Spacer(Modifier.height(12.dp))
        CalendarCard(state) { viewModel.setCalendar(it) }
        Spacer(Modifier.height(12.dp))
        ReminderAndRepeatCard(state, viewModel)
        state.error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, style = Type.body, color = c.accent)
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill(
                if (state.isBusy) Strings.SAVING else Strings.SAVE,
                accent = true,
                enabled = !state.isBusy,
                onClick = { viewModel.save() },
            )
            if (!state.isNew) Pill(Strings.DELETE, enabled = !state.isBusy, onClick = { confirmDelete = true })
        }
        Spacer(Modifier.height(32.dp))
    }

    picker?.let { p ->
        val at = if (p.isStart) state.start else state.end
        if (p.isDate) {
            DatePickDialog(viewModel, at.epochDay, onDismiss = { picker = null }) {
                viewModel.setDate(p.isStart, it)
                picker = null
            }
        } else {
            TimePickDialog(at, onDismiss = { picker = null }) { hour, minute ->
                viewModel.setTime(p.isStart, hour, minute)
                picker = null
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(Strings.DELETE_TITLE) },
            text = { Text(if (state.isSeries) Strings.DELETE_SERIES else Strings.DELETE_ONE) },
            confirmButton = {
                Pill(Strings.DELETE, accent = true, onClick = {
                    confirmDelete = false
                    viewModel.delete()
                })
            },
            dismissButton = { Pill(Strings.CANCEL, onClick = { confirmDelete = false }) },
            containerColor = c.card,
        )
    }
}

@Composable
private fun TitleCard(title: String, onChange: (String) -> Unit) {
    val c = LocalColors.current
    // The field keeps its own text: state coming back a frame later would make the cursor jump.
    var text by remember { mutableStateOf(title) }
    PatroCard {
        SectionLabel(Strings.TITLE)
        Spacer(Modifier.height(8.dp))
        BasicTextField(
            value = text,
            onValueChange = { text = it; onChange(it) },
            textStyle = Type.title.copy(color = c.fg),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box {
                    if (text.isEmpty()) Text(Strings.EVENT_NAME, style = Type.title, color = c.dim)
                    inner()
                }
            },
        )
    }
}

@Composable
private fun CalendarCard(state: EditorState, onPick: (String) -> Unit) {
    val c = LocalColors.current
    var open by remember { mutableStateOf(false) }
    PatroCard {
        SectionLabel(Strings.CALENDAR)
        Spacer(Modifier.height(8.dp))
        val current = state.calendar
        Box {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = state.calendars.isNotEmpty()) { open = true }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (current != null) Dot(Color(current.color), 10.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(current?.name ?: Strings.NO_WRITABLE_CALENDAR, style = Type.body, color = c.fg)
                    if (current != null && current.account != current.name) {
                        Text(current.account, style = Type.small, color = c.dim)
                    }
                }
                Text("▾", style = Type.body, color = c.dim)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                state.calendars.forEach { calendar ->
                    DropdownMenuItem(
                        text = { Text("${calendar.name}  ·  ${calendar.account}", style = Type.small) },
                        onClick = { onPick(calendar.id); open = false },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderAndRepeatCard(state: EditorState, viewModel: EditorViewModel) {
    val c = LocalColors.current
    PatroCard {
        SectionLabel(Strings.REMINDER)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.reminders.forEach { r ->
                Pill(r.label, selected = r.selected, onClick = { viewModel.setReminder(r.minutes) })
            }
        }
        Spacer(Modifier.height(20.dp))
        SectionLabel(Strings.REPEAT)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.repeats.forEach { r ->
                Pill(r.label, selected = r.selected, onClick = { viewModel.setRepeat(r.index) })
            }
        }
        if (state.isSeries) {
            Spacer(Modifier.height(10.dp))
            Text(Strings.REPEAT_NOTE, style = Type.small, color = c.dim)
        }
    }
}

@Composable
private fun DateTimeRow(label: String, at: DateTimeUi, allDay: Boolean, onDate: () -> Unit, onTime: () -> Unit) {
    val c = LocalColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Type.small, color = c.dim, modifier = Modifier.width(56.dp))
        Column(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(c.faint)
                .clickable(onClick = onDate)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (at.bsText.isNotEmpty()) Text(at.bsText, style = Type.body, color = c.fg)
            Text(at.adText, style = Type.small, color = c.dim)
        }
        if (!allDay) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.faint)
                    .clickable(onClick = onTime)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Text(at.time, style = Type.body, color = c.fg)
            }
        }
    }
}

@Composable
private fun DatePickDialog(viewModel: EditorViewModel, initial: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val c = LocalColors.current
    var page by remember { mutableIntStateOf(viewModel.pickerPageOf(initial)) }
    var selected by remember { mutableIntStateOf(initial) }
    val month = remember(page) { viewModel.pickerMonth(page) }
    val label = remember(selected) { viewModel.describe(selected) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = null,
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(month.title, style = Type.title, color = c.fg)
                        Text(month.subtitle, style = Type.small, color = c.dim)
                    }
                    RoundButton("‹", Strings.PREVIOUS_MONTH, { if (page > 0) page-- })
                    Spacer(Modifier.width(6.dp))
                    RoundButton("›", Strings.NEXT_MONTH, { if (page < viewModel.pickerPageCount - 1) page++ })
                }
                Spacer(Modifier.height(12.dp))
                MonthGrid(month, selected = selected, compact = true, onTap = { selected = it })
                Spacer(Modifier.height(8.dp))
                if (label.bsText.isNotEmpty()) Text(label.bsText, style = Type.body, color = c.fg)
                Text(label.adText, style = Type.small, color = c.dim)
            }
        },
        confirmButton = { Pill(Strings.OK, accent = true, onClick = { onPick(selected) }) },
        dismissButton = { Pill(Strings.CANCEL, onClick = onDismiss) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickDialog(initial: DateTimeUi, onDismiss: () -> Unit, onPick: (hour: Int, minute: Int) -> Unit) {
    val c = LocalColors.current
    val time = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        text = {
            TimePicker(
                state = time,
                colors = TimePickerDefaults.colors(
                    clockDialColor = c.faint,
                    selectorColor = c.accent,
                    timeSelectorSelectedContainerColor = c.fg,
                    timeSelectorSelectedContentColor = c.bg,
                    timeSelectorUnselectedContainerColor = c.faint,
                    timeSelectorUnselectedContentColor = c.fg,
                    clockDialSelectedContentColor = c.onAccent,
                    clockDialUnselectedContentColor = c.fg,
                ),
            )
        },
        confirmButton = { Pill(Strings.OK, accent = true, onClick = { onPick(time.hour, time.minute) }) },
        dismissButton = { Pill(Strings.CANCEL, onClick = onDismiss) },
    )
}
