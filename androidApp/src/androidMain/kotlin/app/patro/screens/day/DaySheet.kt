package app.patro.screens.day

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.patro.components.Dot
import app.patro.components.DotText
import app.patro.components.EventRow
import app.patro.components.Pill
import app.patro.components.SectionLabel
import app.patro.components.SpacedRow
import app.patro.features.day.viewModel.DayState
import app.patro.features.day.viewModel.DayViewModel
import app.patro.presentation.components.Strings
import app.patro.presentation.utils.FeatureFlags
import app.patro.wrappers.LocalColors
import app.patro.wrappers.Type

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaySheet(
    epochDay: Int,
    onDismiss: () -> Unit,
    onAddEvent: () -> Unit,
    onOpenEvent: (eventId: String) -> Unit,
    onRequestCalendar: () -> Unit,
) {
    val c = LocalColors.current
    val viewModel = remember(epochDay) { DayViewModel(epochDay) }
    DisposableEffect(viewModel) { onDispose { viewModel.cancelJob() } }
    val state by viewModel.state.collectAsStateWithLifecycle()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.card,
        contentColor = c.fg,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DayNumber(state)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(state.title, style = Type.title, color = c.fg)
                    Text(state.subtitle, style = Type.small, color = c.dim)
                }
            }
            if (state.holidays.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                SectionLabel(Strings.HOLIDAY)
                state.holidays.forEach { h ->
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Dot(if (h.isDayOff) c.accent else c.dim, 8.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(h.title, style = Type.body, color = if (h.isDayOff) c.accent else c.fg)
                            Text(h.subtitle, style = Type.small, color = c.dim)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            SpacedRow {
                SectionLabel(Strings.EVENTS)
                if (state.canReadCalendar) Pill(Strings.ADD_EVENT, onClick = onAddEvent)
            }
            Spacer(Modifier.height(4.dp))
            when {
                !state.canReadCalendar -> {
                    Spacer(Modifier.height(8.dp))
                    Pill(Strings.ALLOW_CALENDAR, onClick = onRequestCalendar)
                }

                state.events.isEmpty() ->
                    Text(Strings.NO_EVENTS, style = Type.body, color = c.dim, modifier = Modifier.padding(vertical = 8.dp))

                else -> state.events.forEach { EventRow(it) { onOpenEvent(it.eventId) } }
            }
        }
    }
}

@Composable
private fun DayNumber(state: DayState) {
    val c = LocalColors.current
    val color = if (state.isDayOff) c.accent else c.fg
    if (FeatureFlags.DOT_MATRIX_DIGITS) {
        DotText(state.day, dot = 6.dp, color = color, contentDescription = state.description)
    } else {
        Text(
            state.day,
            style = Type.hero,
            color = color,
            modifier = Modifier.semantics { contentDescription = state.description },
        )
    }
}
