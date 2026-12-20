package app.patro.features.events.domain.entities

import app.patro.data.utils.plusDays
import app.patro.data.utils.toLocal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

/** Ids are strings because EventKit uses them; Android's numeric ids are converted at the edge. */
data class CalendarInfo(
    val id: String,
    val name: String,
    val account: String,
    /** 0xAARRGGBB, always opaque. */
    val color: Long,
    val writable: Boolean,
    /** Looks like a public-holiday calendar ("Holidays in Nepal"). */
    val looksLikeHolidays: Boolean = false,
)

/**
 * One occurrence of an event. All-day events run from UTC midnight to UTC midnight with an
 * exclusive end (Android's convention; the iOS source converts to it).
 */
data class EventItem(
    val eventId: String,
    val title: String,
    val allDay: Boolean,
    val begin: Long,
    val end: Long,
    val calendarId: String,
    val color: Long,
    val recurring: Boolean,
    val description: String? = null,
) {
    /** Local dates this occurrence covers. */
    fun dates(zone: TimeZone): List<LocalDate> {
        val first: LocalDate
        val lastInclusive: LocalDate
        if (allDay) {
            first = begin.toLocal(TimeZone.UTC).date
            val endExclusive = end.toLocal(TimeZone.UTC).date
            lastInclusive = if (endExclusive > first) endExclusive.plusDays(-1) else first
        } else {
            first = begin.toLocal(zone).date
            lastInclusive = (if (end > begin) end - 1 else begin).toLocal(zone).date
        }
        val days = lastInclusive.toEpochDays() - first.toEpochDays() + 1
        return List(days.coerceAtMost(MAX_DAYS)) { first.plusDays(it) }
    }

    private companion object {
        const val MAX_DAYS = 366
    }
}

enum class Repeat(val label: String, val rrule: String?) {
    NONE("Doesn't repeat", null),
    DAILY("Daily", "FREQ=DAILY"),
    WEEKLY("Weekly", "FREQ=WEEKLY"),
    MONTHLY("Monthly", "FREQ=MONTHLY"),
    YEARLY("Yearly", "FREQ=YEARLY"),
    CUSTOM("Custom (kept as is)", null),
}

/** What the editor works on. */
data class EventDraft(
    val id: String? = null,
    val title: String = "",
    val allDay: Boolean = false,
    val start: LocalDateTime,
    /** For all-day events the date is the last day, inclusive. */
    val end: LocalDateTime,
    val calendarId: String? = null,
    /** Minutes before; null = no reminder. */
    val reminder: Int? = null,
    val repeat: Repeat = Repeat.NONE,
    /** Keeps a rule we can't edit so saving doesn't destroy it. */
    val customRrule: String? = null,
)
