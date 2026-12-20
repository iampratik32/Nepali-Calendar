package app.patro.screens.month

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.patro.components.CardShape
import app.patro.components.Dot
import app.patro.components.MonthGrid
import app.patro.components.Pill
import app.patro.components.RoundButton
import app.patro.components.TopBar
import app.patro.features.calendar.domain.entities.MonthUi
import app.patro.features.calendar.domain.entities.TodayUi
import app.patro.features.calendar.viewModel.CalendarViewModel
import app.patro.presentation.components.Strings
import app.patro.screens.day.DaySheet
import app.patro.wrappers.LocalColors
import app.patro.wrappers.Type
import kotlinx.coroutines.launch

@Composable
fun MonthScreen(
    viewModel: CalendarViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToEditor: (epochDay: Int, eventId: String?) -> Unit,
    onRequestCalendar: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var sheetDay by rememberSaveable { mutableStateOf<Int?>(null) }

    // New pager when switching BS/AD: page numbers mean different months.
    val pager = key(state.adFirst) { rememberPagerState(initialPage = state.todayPage) { state.pageCount } }
    var handledJump by rememberSaveable { mutableStateOf(state.jumpToToday) }
    LaunchedEffect(state.jumpToToday) {
        if (state.jumpToToday != handledJump) {
            handledJump = state.jumpToToday
            sheetDay = null
            pager.scrollToPage(state.todayPage)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp),
    ) {
        TopBar(Strings.APP_NAME) {
            Pill(if (state.adFirst) Strings.BS else Strings.AD, onClick = { viewModel.toggleAdFirst() })
            Pill(Strings.SETTINGS, onClick = onNavigateToSettings)
        }
        state.today?.let { today ->
            TodayHeader(today, state.canReadCalendar, onRequestCalendar) {
                scope.launch { pager.animateScrollToPage(state.todayPage) }
                sheetDay = state.todayEpochDay
            }
        }
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().weight(1f),
            beyondViewportPageCount = 1,
        ) { page ->
            LaunchedEffect(page, state.adFirst) { viewModel.loadEvents(page) }
            val month = remember(page, state.revision) { viewModel.month(page) }
            MonthPageView(
                month = month,
                onPrevious = { scope.launch { pager.animateScrollToPage(page - 1) } },
                onNext = { scope.launch { pager.animateScrollToPage(page + 1) } },
                onTap = { sheetDay = it },
            )
        }
    }

    sheetDay?.let { day ->
        DaySheet(
            epochDay = day,
            onDismiss = { sheetDay = null },
            onAddEvent = { sheetDay = null; onNavigateToEditor(day, null) },
            onOpenEvent = { sheetDay = null; onNavigateToEditor(day, it) },
            onRequestCalendar = onRequestCalendar,
        )
    }
}

/** Today in both calendars, plus the next holiday. Tapping it opens today's day sheet. */
@Composable
private fun TodayHeader(today: TodayUi, canReadCalendar: Boolean, onRequestCalendar: () -> Unit, onTap: () -> Unit) {
    val c = LocalColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(CardShape)
            .background(c.card)
            .clickable(onClick = onTap)
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Text(today.bsText, style = Type.title, color = if (today.isDayOff) c.accent else c.fg)
        Text(today.adText, style = Type.body, color = c.fg)
        today.holidays.forEach { Text(it, style = Type.small, color = c.accent) }
        today.next?.let { Text(it, style = Type.small, color = c.dim) }
        if (!canReadCalendar) {
            Spacer(Modifier.height(10.dp))
            Text(Strings.ALLOW_CALENDAR_HINT, style = Type.small, color = c.dim)
            Spacer(Modifier.height(8.dp))
            Pill(Strings.ALLOW_CALENDAR, onClick = onRequestCalendar)
        }
    }
}

@Composable
private fun MonthPageView(month: MonthUi, onPrevious: () -> Unit, onNext: () -> Unit, onTap: (Int) -> Unit) {
    val c = LocalColors.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(month.title, style = Type.headline, color = c.fg)
                Text(month.subtitle, style = Type.small, color = c.dim)
            }
            RoundButton("‹", Strings.PREVIOUS_MONTH, onPrevious)
            Spacer(Modifier.width(8.dp))
            RoundButton("›", Strings.NEXT_MONTH, onNext)
        }
        MonthGrid(month, onTap = onTap)
        Spacer(Modifier.height(12.dp))
        month.holidays.forEach { h ->
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Dot(if (h.isDayOff) c.accent else c.dim, 6.dp)
                Spacer(Modifier.width(10.dp))
                Text(h.text, style = Type.small, color = c.fg)
            }
        }
    }
}
