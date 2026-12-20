package app.patro

import app.patro.data.utils.plusDays
import app.patro.features.calendar.domain.entities.Bs
import app.patro.features.calendar.domain.entities.BsDate
import app.patro.features.calendar.domain.entities.Np
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

class BsTest {
    private fun check(bs: BsDate, ad: LocalDate) {
        assertEquals(ad, Bs.toAd(bs), "BS→AD $bs")
        assertEquals(bs, Bs.fromAd(ad), "AD→BS $ad")
    }

    @Test fun anchor() = check(BsDate(2000, 1, 1), LocalDate(1943, 4, 14))

    // From the MoHA 2083 notice.
    @Test fun newYear2083() = check(BsDate(2083, 1, 1), LocalDate(2026, 4, 14))
    // The plan lists "2083-12-31 ↔ 2027-04-13" from the MoHA notice. The bundled dataset gives
    // Chaitra 2083 only 30 days, so the year's last day is 2083-12-30. What both agree on is that
    // BS 2083 ends on 2027-04-13 and 2084 starts on 2027-04-14. See README "Open questions".
    @Test fun lastDay2083() {
        val last = BsDate(2083, 12, Bs.daysInMonth(2083, 12))
        check(last, LocalDate(2027, 4, 13))
        check(BsDate(2084, 1, 1), LocalDate(2027, 4, 14))
    }

    // Bhai Tika, from the 2083 holiday list.
    @Test fun bhaiTika2083() = check(BsDate(2083, 7, 25), LocalDate(2026, 11, 11))

    @Test fun kartik26IsThursday() {
        val ad = Bs.toAd(BsDate(2083, 7, 26))
        assertEquals(LocalDate(2026, 11, 12), ad)
        assertEquals(DayOfWeek.THURSDAY, ad.dayOfWeek)
        assertEquals("बिहीबार", Np.weekday(ad))
    }

    @Test fun roundTripEveryDay() {
        val t = Bs.table
        var expected = t.firstAd
        var count = 0
        for (y in t.firstYear..t.lastYear) for (m in 1..12) for (d in 1..t.daysInMonth(y, m)) {
            val bs = BsDate(y, m, d)
            val ad = Bs.toAd(bs)
            assertEquals(expected, ad, "consecutive at $bs")
            assertEquals(bs, Bs.fromAd(ad))
            expected = expected.plusDays(1)
            count++
        }
        assertEquals(t.lastAd.plusDays(1), expected)
        assertTrue(count > 36_000)
    }

    @Test fun outOfRangeThrows() {
        assertFailsWith<IllegalArgumentException> { Bs.fromAd(LocalDate(1900, 1, 1)) }
        assertFailsWith<IllegalArgumentException> { Bs.toAd(BsDate(2083, 7, 33)) }
    }

    @Test fun addMonths() {
        assertEquals(2084 to 1, Bs.addMonths(2083, 12, 1))
        assertEquals(2082 to 12, Bs.addMonths(2083, 1, -1))
        assertEquals(2083 to 7, Bs.addMonths(2083, 7, 0))
        assertEquals(2081 to 6, Bs.addMonths(2083, 7, -25))
    }

    @Test fun devanagari() {
        assertEquals("२०८३", Np.digits(2083))
        assertEquals("०१२३४५६७८९", Np.digits("0123456789"))
        assertEquals("2083-07-26", Np.ascii("२०८३-०७-२६"))
        assertEquals("कात्तिक २०८३ · बिहीबार", Np.subtitle(BsDate(2083, 7, 26), LocalDate(2026, 11, 12)))
        assertEquals("Thu, 12 Nov 2026", Np.ad(LocalDate(2026, 11, 12)))
        assertEquals("३ दिन बाँकी", Np.daysLeft(3))
    }

    @Test fun bsDateFormat() {
        assertEquals("2083-07-05", BsDate(2083, 7, 5).toString())
        assertEquals(BsDate(2083, 7, 5), BsDate.parse("2083-07-05"))
    }
}
