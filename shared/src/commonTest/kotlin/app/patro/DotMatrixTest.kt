package app.patro

import app.patro.features.calendar.domain.entities.Np
import app.patro.presentation.dotmatrix.DotMatrix
import app.patro.presentation.dotmatrix.Glyphs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DotMatrixTest {
    @Test fun everyDigitHasAGlyph() {
        for (ch in "0123456789" + Np.digits("0123456789") + "/:-") {
            assertTrue(Glyphs.has(ch), "missing glyph for $ch")
            var lit = 0
            for (r in 0 until Glyphs.ROWS) for (c in 0 until Glyphs.COLS) if (Glyphs.lit(ch, r, c)) lit++
            assertTrue(lit > 0, "glyph $ch is empty")
        }
    }

    @Test fun digitsAreDistinct() {
        val all = "0123456789" + Np.digits("0123456789")
        val shapes = all.map { ch ->
            buildString { for (r in 0 until Glyphs.ROWS) for (c in 0 until Glyphs.COLS) append(if (Glyphs.lit(ch, r, c)) '#' else '.') }
        }
        assertEquals(all.length, shapes.toSet().size)
    }

    @Test fun layoutWidth() {
        val m = DotMatrix("२६")
        assertEquals(2 * Glyphs.COLS + DotMatrix.GAP, m.cols)
        assertEquals(Glyphs.ROWS, m.rows)
        assertEquals(0, DotMatrix("").cols)
    }
}
