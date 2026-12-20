package app.patro.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.patro.BuildConfig
import app.patro.components.PatroCard
import app.patro.components.PatroSwitch
import app.patro.components.Pill
import app.patro.components.SectionLabel
import app.patro.components.SpacedRow
import app.patro.components.TopBar
import app.patro.features.settings.domain.entities.ThemeMode
import app.patro.features.settings.viewModel.CalendarChoice
import app.patro.features.settings.viewModel.SettingsState
import app.patro.features.settings.viewModel.SettingsViewModel
import app.patro.presentation.components.Licences
import app.patro.presentation.components.Strings
import app.patro.utils.rememberViewModel
import app.patro.wrappers.LocalColors
import app.patro.wrappers.Type

@Composable
fun SettingsScreen(onNavigateBack: () -> Unit, onRequestCalendar: () -> Unit) {
    val viewModel = rememberViewModel { SettingsViewModel() }
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        TopBar(Strings.SETTINGS, onBack = onNavigateBack)
        Spacer(Modifier.height(16.dp))
        HolidaysCard(state, onSync = { viewModel.syncNow() })
        Spacer(Modifier.height(12.dp))
        CalendarsCard(state, viewModel, onRequestCalendar)
        Spacer(Modifier.height(12.dp))
        DisplayCard(state, viewModel)
        Spacer(Modifier.height(12.dp))
        AboutCard(state)
        Spacer(Modifier.height(32.dp))
    }
}

/** Where holidays come from. */
@Composable
private fun HolidaysCard(state: SettingsState, onSync: () -> Unit) {
    val c = LocalColors.current
    PatroCard {
        SectionLabel(Strings.HOLIDAYS)
        Spacer(Modifier.height(10.dp))
        Text(state.deviceHolidays, style = Type.body, color = c.fg)
        Text(state.deviceHolidaysHint, style = Type.small, color = c.dim)
        Spacer(Modifier.height(10.dp))
        Text(state.builtInHolidays, style = Type.body, color = c.fg)
        Text(Strings.BUILT_IN_NOTE, style = Type.small, color = c.dim)
        Spacer(Modifier.height(10.dp))
        Text(state.lastSync, style = Type.small, color = c.dim)
        state.syncMessage?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = Type.small, color = if (state.syncFailed) c.accent else c.fg)
        }
        Spacer(Modifier.height(12.dp))
        Pill(
            if (state.isSyncing) Strings.SYNCING else Strings.SYNC_NOW,
            accent = true,
            enabled = !state.isSyncing,
            onClick = onSync,
        )
    }
}

@Composable
private fun CalendarsCard(state: SettingsState, viewModel: SettingsViewModel, onRequestCalendar: () -> Unit) {
    val c = LocalColors.current
    PatroCard {
        SectionLabel(Strings.CALENDARS)
        Spacer(Modifier.height(10.dp))
        when {
            !state.canReadCalendar -> {
                Text(
                    "Patro reads and writes the events your phone already syncs with Google Calendar.",
                    style = Type.small,
                    color = c.dim,
                )
                Spacer(Modifier.height(12.dp))
                Pill(Strings.ALLOW_CALENDAR, onClick = onRequestCalendar)
            }

            state.accounts.isEmpty() -> Text(
                "No calendars found. Make sure Google Calendar is installed and \"Share Google Calendar data with other apps\" is on.",
                style = Type.small,
                color = c.dim,
            )

            else -> {
                Text(Strings.CALENDARS_HINT, style = Type.small, color = c.dim)
                state.accounts.forEach { account ->
                    Text(account.name, style = Type.small, color = c.dim, modifier = Modifier.padding(top = 10.dp))
                    account.calendars.forEach { calendar ->
                        CalendarRow(
                            calendar,
                            onToggle = { viewModel.toggleCalendar(calendar.id) },
                            onToggleHoliday = { viewModel.toggleHolidayCalendar(calendar.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarRow(calendar: CalendarChoice, onToggle: () -> Unit, onToggleHoliday: () -> Unit) {
    val c = LocalColors.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).clickable(enabled = !calendar.isHoliday, onClick = onToggle).padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = calendar.isShown && !calendar.isHoliday,
                onCheckedChange = null,
                enabled = !calendar.isHoliday,
                colors = CheckboxDefaults.colors(checkedColor = Color(calendar.color), uncheckedColor = c.dim),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(calendar.name, style = Type.body, color = c.fg)
                if (calendar.isHoliday) Text(Strings.SHOWN_AS_HOLIDAYS, style = Type.small, color = c.accent)
            }
        }
        Pill(Strings.HOLIDAYS, selected = calendar.isHoliday, onClick = onToggleHoliday)
    }
}

@Composable
private fun DisplayCard(state: SettingsState, viewModel: SettingsViewModel) {
    val c = LocalColors.current
    PatroCard {
        SectionLabel(Strings.DISPLAY)
        Spacer(Modifier.height(6.dp))
        SpacedRow {
            Column(Modifier.weight(1f)) {
                Text(Strings.AD_FIRST, style = Type.body, color = c.fg)
                Text(Strings.AD_FIRST_HINT, style = Type.small, color = c.dim)
            }
            PatroSwitch(state.adFirst) { viewModel.setAdFirst(it) }
        }
        Spacer(Modifier.height(16.dp))
        Text(Strings.THEME, style = Type.body, color = c.fg)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { Pill(it.label, selected = state.theme == it, onClick = { viewModel.setTheme(it) }) }
        }
    }
}

@Composable
private fun AboutCard(state: SettingsState) {
    val c = LocalColors.current
    var showLicences by remember { mutableStateOf(false) }
    PatroCard(onClick = { showLicences = !showLicences }) {
        SectionLabel(Strings.ABOUT)
        Spacer(Modifier.height(8.dp))
        Text("${Strings.APP_NAME} ${BuildConfig.VERSION_NAME}", style = Type.body, color = c.fg)
        Text(state.about, style = Type.small, color = c.dim)
        Spacer(Modifier.height(8.dp))
        Text(if (showLicences) Strings.HIDE_LICENCES else Strings.SHOW_LICENCES, style = Type.small, color = c.fg)
        if (showLicences) {
            Spacer(Modifier.height(8.dp))
            Text(Licences.TEXT, style = Type.small, color = c.dim)
        }
    }
}
