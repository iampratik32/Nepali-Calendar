package app.patro.features.holidays.domain.entities

import app.patro.features.calendar.domain.entities.Bs
import app.patro.features.calendar.domain.entities.BsDate
import app.patro.features.calendar.domain.entities.BsTable
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class DataFormatException(message: String) : Exception(message)

private fun JsonObject.string(key: String): String = getValue(key).jsonPrimitive.content
private fun JsonObject.stringOrEmpty(key: String): String = get(key)?.jsonPrimitive?.content.orEmpty()
private fun JsonObject.int(key: String): Int = getValue(key).jsonPrimitive.int

/**
 * Parses [text] and hands the root object to [read]. Broken JSON, missing keys and wrong types all
 * become a [DataFormatException], so callers only have one failure to handle.
 */
private inline fun <T> parseData(what: String, text: String, read: (JsonObject) -> T): T = try {
    read(Json.parseToJsonElement(text).jsonObject)
} catch (e: IllegalArgumentException) { // includes SerializationException and NumberFormatException
    throw DataFormatException("Not valid $what JSON: ${e.message}")
} catch (e: NoSuchElementException) {
    throw DataFormatException("Not valid $what JSON: ${e.message}")
}

data class HolidayFile(
    val bsYear: Int,
    val version: Int,
    val source: String,
    val updated: String,
    val holidays: List<Holiday>,
) {
    companion object {
        /**
         * Parses and validates a holiday file. Every entry's `bs` and `ad` must agree with the
         * converter, so a typo in either is caught before the file replaces the old one.
         */
        fun parse(text: String): HolidayFile = parseData("holiday", text) { o ->
            val year = o.int("bsYear")
            val version = o.int("version")
            if (version < 0) throw DataFormatException("version must be ≥ 0")
            val list = o.getValue("holidays").jsonArray
                .mapIndexed { i, h -> parseHoliday(h.jsonObject, year, i) }
                .sortedBy { it.ad }
            HolidayFile(year, version, o.stringOrEmpty("source"), o.stringOrEmpty("updated"), list)
        }

        private fun parseHoliday(h: JsonObject, year: Int, i: Int): Holiday {
            fun fail(msg: String): Nothing = throw DataFormatException("Entry #${i + 1}: $msg")
            val bsText = h.string("bs")
            val bs = try {
                BsDate.parse(bsText)
            } catch (_: IllegalArgumentException) {
                fail("bad bs date")
            }
            if (bs.year != year) fail("bs $bs is not in $year")
            if (!Bs.isValid(bs)) fail("bs $bs does not exist")
            val adText = h.string("ad")
            val ad = try {
                LocalDate.parse(adText)
            } catch (_: IllegalArgumentException) {
                fail("bad ad date")
            }
            val expected = Bs.toAd(bs)
            if (expected != ad) fail("bs $bs is $expected, not $ad")
            val np = h.string("np").trim()
            val en = h.string("en").trim()
            if (np.isEmpty() && en.isEmpty()) fail("no name")
            val kind = h.string("kind")
            if (kind !in Holiday.KINDS) fail("unknown kind '$kind'")
            val scope = h.string("scope")
            if (scope !in Holiday.SCOPES) fail("unknown scope '$scope'")
            return Holiday(bs, ad, np, en, kind, scope, h["major"]?.jsonPrimitive?.booleanOrNull ?: false)
        }
    }
}

/** `index.json`: which data files exist upstream and their versions. */
data class DataIndex(val calendarVersion: Int, val holidays: Map<Int, Int>) {
    companion object {
        fun parse(text: String): DataIndex = parseData("index", text) { o ->
            val calendar = o["calendar"]?.jsonObject?.get("version")?.jsonPrimitive?.int ?: 0
            val holidays = o["holidays"]?.jsonObject.orEmpty().entries.associate { (k, v) ->
                val year = k.toIntOrNull() ?: throw DataFormatException("Bad year key '$k'")
                year to v.jsonPrimitive.int
            }
            DataIndex(calendar, holidays)
        }
    }
}

/** `calendar.json`: `{"2000":[30,32,...], ...}`. */
object CalendarData {
    fun parse(text: String): BsTable = parseData("calendar", text) { o ->
        val map = HashMap<Int, IntArray>()
        for ((k, v) in o) {
            val year = k.toIntOrNull() ?: continue // ignore "$schema", comments, etc.
            map[year] = v.jsonArray.map { it.jsonPrimitive.int }.toIntArray()
        }
        val table = try {
            BsTable.fromYearMap(map)
        } catch (e: IllegalArgumentException) {
            throw DataFormatException(e.message ?: "Bad calendar data")
        }
        // Must not shrink the range we already support, or saved dates could stop converting.
        val bundled = Bs.bundled
        if (table.lastYear < bundled.lastYear) {
            throw DataFormatException("Calendar data ends at ${table.lastYear}, need ${bundled.lastYear}")
        }
        for (y in table.firstYear..table.lastYear) {
            val days = table.daysInYear(y)
            if (days !in 364..367) throw DataFormatException("BS $y has $days days")
        }
        table
    }
}
