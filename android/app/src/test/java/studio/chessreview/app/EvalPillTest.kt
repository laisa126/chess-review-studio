package studio.chessreview.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.chessreview.app.ui.PositionAnalysis
import studio.chessreview.app.ui.evalPillWhiteFavourable

class EvalPillTest {

    private fun analysis(cp: Int? = null, mateWhite: Int? = null) = PositionAnalysis(
        fen = "",
        evalWhiteCp = cp,
        mateWhite = mateWhite,
        bestMove = null,
        bestSan = null,
        pvSan = emptyList(),
        depth = 0,
        nodes = null,
        nps = null
    )

    @Test
    fun positiveEvalUsesLightPill() {
        assertEquals(true, evalPillWhiteFavourable(analysis(cp = 17)))
        assertEquals(true, evalPillWhiteFavourable(analysis(cp = 0)))
    }

    @Test
    fun negativeEvalUsesDarkPill() {
        assertEquals(false, evalPillWhiteFavourable(analysis(cp = -9)))
        assertEquals(false, evalPillWhiteFavourable(analysis(cp = -195)))
    }

    @Test
    fun mateSignDecidesPill() {
        assertEquals(true, evalPillWhiteFavourable(analysis(mateWhite = 3)))
        assertEquals(false, evalPillWhiteFavourable(analysis(mateWhite = -2)))
    }

    @Test
    fun missingEvalReturnsNull() {
        assertNull(evalPillWhiteFavourable(null))
        assertNull(evalPillWhiteFavourable(analysis()))
    }
}
