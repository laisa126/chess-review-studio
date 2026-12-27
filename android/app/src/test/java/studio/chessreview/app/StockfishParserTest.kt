package studio.chessreview.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.chessreview.app.engine.EngineScore
import studio.chessreview.app.engine.ScoreKind
import studio.chessreview.app.engine.UciParser
import studio.chessreview.app.engine.mateToCp
import studio.chessreview.app.engine.scoreToWhiteCp
import studio.chessreview.app.engine.scoreToWhiteMate

class StockfishParserTest {
    @Test
    fun parsesInfoAndBestMove() {
        val info = UciParser.parseInfo(
            "info depth 16 seldepth 24 multipv 1 score cp 42 nodes 123456 nps 789000 hashfull 12 pv e2e4 e7e5 g1f3"
        )
        requireNotNull(info)
        assertEquals(16, info.depth)
        assertEquals(24, info.selDepth)
        assertEquals(EngineScore(ScoreKind.CP, 42), info.score)
        assertEquals(123_456L, info.nodes)
        assertEquals(789_000, info.nps)
        assertEquals(listOf("e2e4", "e7e5", "g1f3"), info.pv)

        assertEquals("e2e4" to "e7e5", UciParser.parseBestMove("bestmove e2e4 ponder e7e5"))
        assertEquals(null to null, UciParser.parseBestMove("bestmove (none)"))
        assertNull(UciParser.parseInfo("readyok"))
    }

    @Test
    fun convertsScoresToWhitePerspective() {
        assertEquals(-42, scoreToWhiteCp(EngineScore(ScoreKind.CP, 42), turnIsWhite = false))
        assertEquals(-3, scoreToWhiteMate(EngineScore(ScoreKind.MATE, 3), turnIsWhite = false))
        assertEquals(-99_800, mateToCp(-3))
        assertEquals(-100_000, scoreToWhiteCp(EngineScore(ScoreKind.MATE, 0), turnIsWhite = true))
    }
}
