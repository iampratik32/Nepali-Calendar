package app.patro.features.calendar.domain.entities

import app.patro.data.utils.plusDays
import kotlinx.datetime.LocalDate

/** One page of the month view: either a BS month or (AD-first mode) a Gregorian month. */
data class MonthPage(val title: String, val subtitle: String, val days: List<LocalDate>, val bsMode: Boolean) {
    val first: LocalDate get() = days.first()
    val endExclusive: LocalDate get() = days.last().plusDays(1)

    companion object {
        fun bs(year: Int, month: Int): MonthPage {
            val start = Bs.monthStart(year, month)
            val days = List(Bs.daysInMonth(year, month)) { start.plusDays(it) }
            val a = days.first()
            val b = days.last()
            val subtitle = if (a.year == b.year) {
                "${Np.adMonth(a)} – ${Np.adMonth(b)} ${b.year}"
            } else {
                "${Np.adMonth(a)} ${a.year} – ${Np.adMonth(b)} ${b.year}"
            }
            return MonthPage(Np.monthYear(year, month), subtitle, days, bsMode = true)
        }

        fun ad(year: Int, month: Int): MonthPage {
            val start = LocalDate(year, month, 1)
            val next = if (month == 12) LocalDate(year + 1, 1, 1) else LocalDate(year, month + 1, 1)
            // The first/last AD months of the range are only partly convertible; keep those days.
            val days = List(next.toEpochDays() - start.toEpochDays()) { start.plusDays(it) }.filter { Bs.inRange(it) }
            val a = Bs.fromAd(days.first())
            val b = Bs.fromAd(days.last())
            val subtitle = if (a.year == b.year) {
                "${Np.month(a.month)} – ${Np.month(b.month)} ${Np.digits(b.year)}"
            } else {
                "${Np.monthYear(a.year, a.month)} – ${Np.monthYear(b.year, b.month)}"
            }
            return MonthPage("${Np.adMonthFull(month)} $year", subtitle, days, bsMode = false)
        }
    }
}

/** Maps pager pages to months. BS pages cover the converter's whole range; AD pages the same span. */
class MonthPaging(private val adFirst: Boolean) {
    private val firstMonth = if (adFirst) monthIndex(Bs.table.firstAd) else Bs.minYear * 12

    val count: Int =
        if (adFirst) monthIndex(Bs.table.lastAd) - firstMonth + 1 else (Bs.maxYear - Bs.minYear + 1) * 12

    fun pageOf(date: LocalDate): Int {
        if (!Bs.inRange(date)) return if (date < Bs.table.firstAd) 0 else count - 1
        val month = if (adFirst) monthIndex(date) else Bs.fromAd(date).let { it.year * 12 + it.month - 1 }
        return month - firstMonth
    }

    fun page(index: Int): MonthPage {
        val month = firstMonth + index.coerceIn(0, count - 1)
        return if (adFirst) MonthPage.ad(month / 12, month % 12 + 1) else MonthPage.bs(month / 12, month % 12 + 1)
    }

    private fun monthIndex(date: LocalDate) = date.year * 12 + date.monthNumber - 1
}
