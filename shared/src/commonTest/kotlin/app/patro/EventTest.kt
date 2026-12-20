package app.patro

import app.patro.data.utils.plusDays
import app.patro.data.utils.startMs
import app.patro.data.utils.toMs
import app.patro.features.events.domain.entities.EventItem
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class EventTest {
    private val ktm = TimeZone.of("Asia/Kathmandu")
    private val day = LocalDate(2026, 11, 12)

    private fun item(begin: Long, end: Long, allDay: Boolean) = EventItem("1", "t", allDay, begin, end, "1", 0, false)

    private fun at(date: LocalDate, hour: Int) = LocalDateTime(date, LocalTime(hour, 0)).toMs(ktm)

    @Test fun allDaySingleDayUsesUtcDate() {
        val e = item(day.startMs(TimeZone.UTC), day.plusDays(1).startMs(TimeZone.UTC), allDay = true)
        // Must not leak into the 13th even though UTC midnight is 05:45 in Kathmandu.
        assertEquals(listOf(day), e.dates(ktm))
    }

    @Test fun allDayMultiDay() {
        val e = item(day.startMs(TimeZone.UTC), day.plusDays(3).startMs(TimeZone.UTC), allDay = true)
        assertEquals(listOf(day, day.plusDays(1), day.plusDays(2)), e.dates(ktm))
    }

    @Test fun timedEventEndingAtMidnightStaysOnOneDay() =
        assertEquals(listOf(day), item(at(day, 22), at(day.plusDays(1), 0), allDay = false).dates(ktm))

    @Test fun timedEventOverMidnightSpansTwoDays() =
        assertEquals(listOf(day, day.plusDays(1)), item(at(day, 23), at(day.plusDays(1), 1), allDay = false).dates(ktm))
}
