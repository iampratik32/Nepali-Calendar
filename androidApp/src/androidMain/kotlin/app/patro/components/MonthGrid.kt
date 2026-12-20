package app.patro.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.patro.features.calendar.domain.entities.DayUi
import app.patro.features.calendar.domain.entities.MonthUi
import app.patro.wrappers.LocalColors
import app.patro.wrappers.Type

/**
 * Sunday-first grid. Saturdays and day-off holidays are red; festivals get a red dot,
 * dates with events a plain dot; today has a ring; [selected] (an epoch day) is filled.
 */
@Composable
fun MonthGrid(month: MonthUi, selected: Int? = null, compact: Boolean = false, onTap: (Int) -> Unit) {
    val rows = (month.lead + month.days.size + 6) / 7
    Column(Modifier.fillMaxWidth()) {
        WeekdayHeader(month.weekdays)
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val day = month.days.getOrNull(r * 7 + col - month.lead)
                    Box(Modifier.weight(1f).aspectRatio(if (compact) 1.1f else 0.82f).padding(2.dp)) {
                        if (day != null) DayCell(day, day.epochDay == selected, compact) { onTap(day.epochDay) }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayHeader(names: List<String>) {
    val c = LocalColors.current
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        names.forEachIndexed { i, name ->
            Text(
                name,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = Type.label.copy(letterSpacing = 0.5.sp),
                color = if (i == 6) c.accent else c.dim,
            )
        }
    }
}

@Composable
private fun DayCell(day: DayUi, isSelected: Boolean, compact: Boolean, onTap: () -> Unit) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .fillMaxSize()
            .clip(shape)
            .then(if (isSelected) Modifier.background(c.fg) else Modifier)
            .then(if (day.isToday && !isSelected) Modifier.border(1.5.dp, c.fg, shape) else Modifier)
            .clickable(onClick = onTap)
            // One label per day instead of two loose numbers.
            .clearAndSetSemantics {
                contentDescription = day.description
                onClick { onTap(); true }
            },
    ) {
        Text(
            day.corner,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 6.dp),
            style = TextStyle(fontSize = if (compact) 8.sp else 9.sp, lineHeight = 10.sp),
            color = if (isSelected) c.bg.copy(alpha = 0.7f) else c.dim,
            maxLines = 1,
        )
        Text(
            day.main,
            modifier = Modifier.align(Alignment.Center),
            style = TextStyle(
                fontSize = if (compact) 16.sp else 21.sp,
                fontWeight = if (day.isToday) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = when {
                isSelected -> c.bg
                day.isDayOff -> c.accent
                else -> c.fg
            },
        )
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (day.isFestival) Dot(c.accent, 4.dp)
            if (day.hasEvents) Dot(if (isSelected) c.bg else c.fg, 4.dp)
        }
    }
}
