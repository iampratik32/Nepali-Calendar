package app.patro.features.events.repositories

import app.patro.data.utils.DataUpdate
import app.patro.data.utils.DataUpdateBus
import app.patro.data.utils.plusDays
import app.patro.data.utils.startMs
import app.patro.data.utils.toLocal
import app.patro.data.utils.toMs
import app.patro.data.utils.zone
import app.patro.features.events.domain.entities.CalendarInfo
import app.patro.features.events.domain.entities.EventDraft
import app.patro.features.events.domain.entities.EventItem
import app.patro.features.events.domain.entities.Repeat
import app.patro.features.events.domain.interfaces.EventDeviceInterface
import app.patro.features.holidays.domain.entities.HolidayMerge
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toKotlinInstant
import kotlinx.datetime.toNSDate
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import platform.CoreGraphics.CGFloatVar
import platform.EventKit.EKAlarm
import platform.EventKit.EKAuthorizationStatusFullAccess
import platform.EventKit.EKCalendar
import platform.EventKit.EKEntityType
import platform.EventKit.EKEvent
import platform.EventKit.EKEventStore
import platform.EventKit.EKEventStoreChangedNotification
import platform.EventKit.EKRecurrenceFrequency
import platform.EventKit.EKRecurrenceRule
import platform.EventKit.EKSpan
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIColor

actual fun provideEventDevice(): EventDeviceInterface = EventKitDevice()

/** Asks for full calendar access from Swift, then refreshes every screen and widget. */
class CalendarPermission : KoinComponent {
    private val device: EventDeviceInterface by inject()

    /** iOS only shows its prompt once; after that the user has to allow access in the Settings app. */
    fun request() {
        val store = (device as EventKitDevice).store
        store.requestFullAccessToEventsWithCompletion { granted, _ ->
            NSOperationQueue.mainQueue.addOperationWithBlock {
                // The store was created before access was granted, so drop what it cached.
                if (granted) store.reset()
                DataUpdateBus.publish(DataUpdate.EVENTS)
            }
        }
    }
}

/** EventKit. iOS syncs the calendars of every account added under Settings → Calendar. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class EventKitDevice : EventDeviceInterface {
    internal val store = EKEventStore()
    private var observing = false

    override fun canRead(): Boolean =
        EKEventStore.authorizationStatusForEntityType(EKEntityType.EKEntityTypeEvent) == EKAuthorizationStatusFullAccess

    private fun ekCalendars(): List<EKCalendar> =
        store.calendarsForEntityType(EKEntityType.EKEntityTypeEvent).filterIsInstance<EKCalendar>()

    override fun calendars(): List<CalendarInfo> = ekCalendars().map {
        CalendarInfo(
            id = it.calendarIdentifier,
            name = it.title,
            account = it.source?.title.orEmpty(),
            color = it.argb(),
            writable = it.allowsContentModifications,
            looksLikeHolidays = HolidayMerge.looksLikeHolidayCalendar(null, it.title),
        )
    }.sortedWith(compareBy({ it.account }, { it.name }))

    override fun defaultCalendarId(): String? = store.defaultCalendarForNewEvents?.calendarIdentifier

    override fun instances(
        from: LocalDate,
        toExclusive: LocalDate,
        only: Set<String>?,
        except: Set<String>,
        visibleOnly: Boolean,
    ): List<EventItem> {
        val calendars = ekCalendars().filter {
            (only == null || it.calendarIdentifier in only) && it.calendarIdentifier !in except
        }
        // EventKit reads an empty list as "every calendar".
        if (calendars.isEmpty()) return emptyList()
        val zone = zone()
        val predicate = store.predicateForEventsWithStartDate(
            startDate = date(from.startMs(zone)),
            endDate = date(toExclusive.startMs(zone)),
            calendars = calendars,
        )
        return store.eventsMatchingPredicate(predicate).filterIsInstance<EKEvent>()
            .mapNotNull { it.toItem(zone) }
            .sortedWith(compareBy({ !it.allDay }, { it.begin }))
    }

    private fun EKEvent.toItem(zone: TimeZone): EventItem? {
        val start = startDate?.ms() ?: return null
        val end = endDate?.ms() ?: start
        return EventItem(
            eventId = eventIdentifier ?: return null,
            title = title.orEmpty(),
            allDay = allDay,
            // EventKit's all-day events run from local midnight to 23:59:59 on the last day.
            begin = if (allDay) start.toLocal(zone).date.startMs(TimeZone.UTC) else start,
            end = if (allDay) end.toLocal(zone).date.plusDays(1).startMs(TimeZone.UTC) else end,
            calendarId = calendar?.calendarIdentifier.orEmpty(),
            color = calendar?.argb() ?: DEFAULT_COLOR,
            recurring = hasRecurrenceRules,
            description = notes,
        )
    }

    override fun load(eventId: String): EventDraft? {
        // For a repeating event this is the first occurrence, so edits apply to the whole series.
        val event = store.eventWithIdentifier(eventId) ?: return null
        val zone = zone()
        val start = event.startDate?.ms() ?: return null
        val repeat = event.repeat()
        val offset = event.alarms?.filterIsInstance<EKAlarm>()?.firstOrNull { it.absoluteDate == null }?.relativeOffset
        return EventDraft(
            id = eventId,
            title = event.title.orEmpty(),
            allDay = event.allDay,
            start = start.toLocal(zone),
            end = (event.endDate?.ms() ?: start).toLocal(zone),
            calendarId = event.calendar?.calendarIdentifier,
            reminder = offset?.let { (-it / 60).toInt().coerceAtLeast(0) },
            repeat = repeat,
            customRrule = if (repeat == Repeat.CUSTOM) CUSTOM_RULE else null,
        )
    }

    private fun EKEvent.repeat(): Repeat {
        val rules = recurrenceRules?.filterIsInstance<EKRecurrenceRule>().orEmpty()
        val rule = rules.firstOrNull() ?: return Repeat.NONE
        val plain = rules.size == 1 && rule.interval == 1L && rule.recurrenceEnd == null &&
            rule.daysOfTheWeek.orEmpty().size <= 1 && rule.daysOfTheMonth.orEmpty().size <= 1 &&
            rule.monthsOfTheYear.orEmpty().size <= 1 && rule.setPositions.isNullOrEmpty()
        if (!plain) return Repeat.CUSTOM
        return FREQUENCIES.entries.firstOrNull { it.value == rule.frequency }?.key ?: Repeat.CUSTOM
    }

    override fun save(draft: EventDraft) {
        val event = if (draft.id == null) {
            EKEvent.eventWithEventStore(store)
        } else {
            store.eventWithIdentifier(draft.id) ?: error("Event no longer exists")
        }
        val zone = zone()
        event.title = draft.title.trim()
        event.calendar = draft.calendarId?.let { store.calendarWithIdentifier(it) } ?: error("Calendar no longer exists")
        event.allDay = draft.allDay
        if (draft.allDay) {
            event.startDate = date(draft.start.date.startMs(zone))
            event.endDate = date(maxOf(draft.end.date, draft.start.date).startMs(zone))
        } else {
            val start = draft.start.toMs(zone)
            event.startDate = date(start)
            event.endDate = date(maxOf(draft.end.toMs(zone), start))
        }
        event.alarms = draft.reminder?.let { listOf(EKAlarm.alarmWithRelativeOffset(-it * 60.0)) }
        // A custom rule stays exactly as it was. Rewriting an unchanged plain rule is skipped too.
        if (draft.repeat != Repeat.CUSTOM && draft.repeat != event.repeat()) {
            event.recurrenceRules = FREQUENCIES[draft.repeat]?.let {
                listOf(EKRecurrenceRule(recurrenceWithFrequency = it, interval = 1, end = null))
            }
        }
        check { error -> store.saveEvent(event, span = EKSpan.EKSpanFutureEvents, commit = true, error = error) }
    }

    override fun delete(eventId: String) {
        val event = store.eventWithIdentifier(eventId) ?: return
        check { error -> store.removeEvent(event, span = EKSpan.EKSpanFutureEvents, commit = true, error = error) }
    }

    /** Runs an NSError-style call and turns a failure into an exception with Apple's message. */
    private fun check(call: (kotlinx.cinterop.CPointer<ObjCObjectVar<NSError?>>) -> Boolean) = memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        if (!call(error.ptr)) error(error.value?.localizedDescription ?: "Calendar refused the change")
    }

    override fun observe(onChange: () -> Unit) {
        if (observing) return
        observing = true
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = EKEventStoreChangedNotification,
            `object` = store,
            queue = NSOperationQueue.mainQueue,
        ) { onChange() }
    }

    private fun date(ms: Long): NSDate = Instant.fromEpochMilliseconds(ms).toNSDate()
    private fun NSDate.ms(): Long = toKotlinInstant().toEpochMilliseconds()

    private fun EKCalendar.argb(): Long = memScoped {
        val cg = CGColor ?: return DEFAULT_COLOR
        val (r, g, b) = List(3) { alloc<CGFloatVar>() }
        if (!UIColor.colorWithCGColor(cg).getRed(r.ptr, green = g.ptr, blue = b.ptr, alpha = null)) return DEFAULT_COLOR
        listOf(r, g, b).fold(0xFFL) { acc, c -> (acc shl 8) or (c.value * 255).toLong().coerceIn(0, 255) }
    }

    private companion object {
        const val DEFAULT_COLOR = 0xFF8A8A8A
        const val CUSTOM_RULE = "custom"
        val FREQUENCIES = mapOf(
            Repeat.DAILY to EKRecurrenceFrequency.EKRecurrenceFrequencyDaily,
            Repeat.WEEKLY to EKRecurrenceFrequency.EKRecurrenceFrequencyWeekly,
            Repeat.MONTHLY to EKRecurrenceFrequency.EKRecurrenceFrequencyMonthly,
            Repeat.YEARLY to EKRecurrenceFrequency.EKRecurrenceFrequencyYearly,
        )
    }
}
