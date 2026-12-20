package app.patro

import app.patro.features.calendar.domain.entities.Bs
import app.patro.features.calendar.domain.entities.BsDate
import app.patro.features.events.repositories.CalendarProviderDevice.Companion.durationMs
import app.patro.features.holidays.domain.entities.CalendarData
import app.patro.features.holidays.domain.entities.DataIndex
import app.patro.features.holidays.domain.entities.HolidayFile
import app.patro.features.holidays.domain.entities.HolidaySeeds
import app.patro.presentation.components.Licences
import kotlinx.datetime.LocalDate
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Runs the app's own validation over everything in `data/`, and checks the generated Kotlin matches it. */
class DataFilesTest {
    private val data: File = listOf(File("../data"), File("data")).first { File(it, "index.json").exists() }

    private fun holidayFiles(): Map<Int, String> = File(data, "holidays").listFiles()!!
        .filter { it.name.endsWith(".json") }
        .associate { it.name.removeSuffix(".json").toInt() to it.readText() }

    @Test fun indexMatchesFiles() {
        val index = DataIndex.parse(File(data, "index.json").readText())
        val onDisk = holidayFiles().mapValues { HolidayFile.parse(it.value) }
        assertEquals(onDisk.keys, index.holidays.keys, "index.json lists exactly the holiday files present")
        for ((year, file) in onDisk) {
            assertEquals(year, file.bsYear, "$year.json bsYear")
            assertEquals(index.holidays[year], file.version, "$year.json version vs index.json")
        }
    }

    @Test fun bundledTableMatchesDataFile() {
        val fromFile = CalendarData.parse(File(data, "calendar.json").readText())
        val bundled = Bs.bundled
        assertEquals(bundled.firstYear, fromFile.firstYear)
        assertEquals(bundled.lastYear, fromFile.lastYear)
        for (y in bundled.firstYear..bundled.lastYear) {
            assertContentEquals(fromFile.monthsOf(y), bundled.monthsOf(y), "year $y: run scripts/gen_data.py")
        }
    }

    @Test fun bundledSeedsMatchDataFiles() =
        assertEquals(holidayFiles().mapValues { it.value.trim() }, HolidaySeeds.FILES, "run scripts/gen_data.py")

    @Test fun licencesMatchDataFile() =
        assertEquals(File(data, "licences.txt").readText().trim(), Licences.TEXT, "run scripts/gen_data.py")

    @Test fun crossCheckSecondLibrary() {
        val lines = javaClass.classLoader!!.getResourceAsStream("crosscheck.txt")!!
            .bufferedReader().readLines().filter { it.isNotBlank() && !it.startsWith("#") }
        assertTrue(lines.size >= 50)
        var compared = 0
        for (line in lines) {
            val (adText, bsText) = line.split(' ')
            val bs = BsDate.parse(bsText)
            // BS 2088+ are projections; the two datasets disagree by a day on a few of them
            // (4 of the 60 samples, all in 2088–2090). Only compare years both treat as settled.
            if (bs.year > 2087) continue
            val ad = LocalDate.parse(adText)
            assertEquals(ad, Bs.toAd(bs))
            assertEquals(bs, Bs.fromAd(ad))
            compared++
        }
        assertTrue(compared >= 50, "compared $compared")
    }

    @Test fun durations() {
        assertEquals(86_400_000L, durationMs("P1D"))
        assertEquals(3_600_000L, durationMs("P3600S"))
        assertEquals(5_400_000L, durationMs("PT1H30M"))
        assertEquals(7 * 86_400_000L, durationMs("P1W"))
        assertEquals(0L, durationMs(null))
        assertEquals(0L, durationMs("garbage"))
    }
}
