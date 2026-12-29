package studio.chessreview.app

import org.junit.Assert.assertEquals
import org.junit.Test
import studio.chessreview.app.ui.expectedBandLabel
import studio.chessreview.app.ui.outcomeBand

/**
 * The base expected-points bands follow Chess.com's published
 * Classification V2 cutoffs (Excellent <=0.02, Good <=0.05,
 * Inaccuracy <=0.10, Mistake <=0.20, Blunder above), widened by the
 * rating factor.
 */
class ClassificationBandsTest {

    @Test
    fun zeroLossIsBest() {
        assertEquals("Best", expectedBandLabel(0.0, 1.0))
    }

    @Test
    fun publishedCutoffsAtFactorOne() {
        assertEquals("Excellent", expectedBandLabel(0.02, 1.0))
        assertEquals("Good", expectedBandLabel(0.0201, 1.0))
        assertEquals("Good", expectedBandLabel(0.05, 1.0))
        assertEquals("Inaccuracy", expectedBandLabel(0.0501, 1.0))
        assertEquals("Inaccuracy", expectedBandLabel(0.10, 1.0))
        assertEquals("Mistake", expectedBandLabel(0.1001, 1.0))
        assertEquals("Mistake", expectedBandLabel(0.20, 1.0))
        assertEquals("Blunder", expectedBandLabel(0.2001, 1.0))
        assertEquals("Blunder", expectedBandLabel(0.95, 1.0))
    }

    @Test
    fun lowerRatedPlayersGetWiderBands() {
        // <900 rating factor 1.22: Excellent widened to 0.0244.
        assertEquals("Excellent", expectedBandLabel(0.024, 1.22))
        assertEquals("Good", expectedBandLabel(0.0245, 1.22))
        // High-rated factor 0.9: Mistake threshold tightens to 0.18.
        assertEquals("Blunder", expectedBandLabel(0.19, 0.9))
        assertEquals("Mistake", expectedBandLabel(0.17, 0.9))
    }

    @Test
    fun outcomeBandsSplitAtEqual() {
        assertEquals(0, outcomeBand(0.0))
        assertEquals(0, outcomeBand(0.399))
        assertEquals(1, outcomeBand(0.40))
        assertEquals(1, outcomeBand(0.50))
        assertEquals(1, outcomeBand(0.60))
        assertEquals(2, outcomeBand(0.601))
        assertEquals(2, outcomeBand(1.0))
    }
}
