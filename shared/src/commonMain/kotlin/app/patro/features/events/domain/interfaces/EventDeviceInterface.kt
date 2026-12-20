package app.patro.features.events.domain.interfaces

import app.patro.features.events.domain.entities.CalendarInfo
import app.patro.features.events.domain.entities.EventDraft
import app.patro.features.events.domain.entities.EventItem
import kotlinx.datetime.LocalDate

/**
 * The phone's calendar store: Calendar Provider on Android, EventKit on iOS. The phone syncs events
 * to and from Google or iCloud; this app never talks to those services directly.
 */
interface EventDeviceInterface {
    fun canRead(): Boolean

    fun calendars(): List<CalendarInfo>

    /** The system's default calendar for new events, when it has one. */
    fun defaultCalendarId(): String?

    /**
     * Occurrences overlapping [from, toExclusive), recurring events expanded, all-day first and then by
     * start time. [only] limits the calendars (null = all of them); [except] leaves some out.
     * [visibleOnly] also leaves out calendars hidden in Google Calendar (Android only).
     */
    fun instances(
        from: LocalDate,
        toExclusive: LocalDate,
        only: Set<String>?,
        except: Set<String>,
        visibleOnly: Boolean,
    ): List<EventItem>

    fun load(eventId: String): EventDraft?

    /** Inserts or updates the whole series. Throws on failure. */
    fun save(draft: EventDraft)

    /** Deletes the whole series. Throws on failure. */
    fun delete(eventId: String)

    /** Calls [onChange] whenever the phone's calendar data changes. Safe to call repeatedly. */
    fun observe(onChange: () -> Unit)
}
