package app.patro.data.utils

import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

fun zone(): TimeZone = TimeZone.currentSystemDefault()

/** "Today" follows the phone's time zone. */
fun today(): LocalDate = now().date

fun now(): LocalDateTime = Clock.System.now().toLocalDateTime(zone())

fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

fun LocalDate.plusDays(days: Int): LocalDate = LocalDate.fromEpochDays(toEpochDays() + days)

fun LocalDate.plusYears(years: Int): LocalDate = plus(DatePeriod(years = years))

fun LocalDate.startMs(zone: TimeZone): Long = atStartOfDayIn(zone).toEpochMilliseconds()

fun Long.toLocal(zone: TimeZone): LocalDateTime = Instant.fromEpochMilliseconds(this).toLocalDateTime(zone)

fun LocalDateTime.toMs(zone: TimeZone): Long = toInstant(zone).toEpochMilliseconds()

/** Wall-clock arithmetic: ignores daylight-saving jumps, so "one hour long" stays one hour on the dial. */
fun LocalDateTime.plusWallClockMs(ms: Long): LocalDateTime = (toMs(TimeZone.UTC) + ms).toLocal(TimeZone.UTC)

fun wallClockMsBetween(start: LocalDateTime, end: LocalDateTime): Long = end.toMs(TimeZone.UTC) - start.toMs(TimeZone.UTC)

/** `09:05` */
fun LocalTime.hm(): String = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
