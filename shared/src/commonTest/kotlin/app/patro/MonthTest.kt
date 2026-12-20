package app.patro

import app.patro.features.calendar.domain.entities.Bs
import app.patro.features.calendar.domain.entities.MonthPaging
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MonthTest {
    private val today = LocalDate(2026, 12, 20) // 5 Poush 2083

    @Test fun bsPage() {
        val paging = MonthPaging(adFirst = false)
        val page = paging.page(paging.pageOf(today))
        assertEquals("पुस २०८३", page.title)
        assertEquals("Dec 2026 – Jan 2027", page.subtitle)
        assertTrue(today in page.days)
    }

    @Test fun adPage() {
        val paging = MonthPaging(adFirst = true)
        val page = paging.page(paging.pageOf(today))
        assertEquals("December 2026", page.title)
        assertEquals(31, page.days.size)
    }

    /** Every page holds real days, and together they cover each convertible date exactly once. */
    @Test fun pagesCoverTheWholeRange() {
        for (adFirst in listOf(false, true)) {
            val paging = MonthPaging(adFirst)
            var expected = Bs.table.firstAd.toEpochDays()
            for (i in 0 until paging.count) for (date in paging.page(i).days) {
                assertEquals(expected++, date.toEpochDays())
                assertEquals(i, paging.pageOf(date))
            }
            assertEquals(Bs.table.lastAd.toEpochDays() + 1, expected)
        }
    }

    @Test fun datesOutsideTheRangeClampToTheEnds() {
        val paging = MonthPaging(adFirst = false)
        assertEquals(0, paging.pageOf(LocalDate(1900, 1, 1)))
        assertEquals(paging.count - 1, paging.pageOf(LocalDate(2100, 1, 1)))
    }
}
