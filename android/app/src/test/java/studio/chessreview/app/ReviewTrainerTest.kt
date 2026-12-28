package studio.chessreview.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.chessreview.app.chess.Move
import studio.chessreview.app.chess.Position
import studio.chessreview.app.chess.squareAt
import studio.chessreview.app.ui.LoadedGame
import studio.chessreview.app.ui.MoveLabel
import studio.chessreview.app.ui.PositionAnalysis
import studio.chessreview.app.ui.SCAN_PASCAL_QUOTE
import studio.chessreview.app.ui.attackTargetsFor
import studio.chessreview.app.ui.buildSkillDrills
import studio.chessreview.app.ui.scanPercentOf
import studio.chessreview.app.ui.skillMoveCount

class ReviewTrainerTest {

    private fun gameFromSans(sans: List<String>): LoadedGame {
        var position = Position.startPosition()
        val moves = mutableListOf<Move>()
        for (san in sans) {
            val move = position.moveFromSan(san)
            moves += move
            position = position.apply(move)
        }
        return LoadedGame(
            title = "Test",
            headers = emptyMap(),
            startPosition = Position.startPosition(),
            moves = moves,
            sans = sans,
            result = "*"
        )
    }

    private fun analysis(
        fen: String = Position.START_FEN,
        bestMove: String? = null,
        bestSan: String? = null
    ): PositionAnalysis = PositionAnalysis(
        fen = fen,
        evalWhiteCp = 0,
        mateWhite = null,
        bestMove = bestMove,
        bestSan = bestSan,
        pvSan = emptyList(),
        depth = 16,
        nodes = null,
        nps = null
    )

    @Test
    fun knightDevelopmentArrowsPointAtTheCentreItControls() {
        // Reference shot: after ...Nc6 the orange arrow runs from the
        // knight to e5, the central pawn it defends/controls.
        val game = gameFromSans(listOf("e4", "e5", "d3", "Nc6"))
        val targets = attackTargetsFor(game, ply = 4)
        assertTrue(targets.toString(), targets.contains(squareAt(4, 4)))
    }

    @Test
    fun equalTradeCaptureBecomesAnEqualTradesDrill() {
        val game = gameFromSans(listOf("e4", "e5", "d4", "exd4"))
        val analyses = mapOf(
            3 to analysis(bestMove = "e5d4", bestSan = "exd4")
        )

        val drills = buildSkillDrills(game, analyses, emptyMap())

        assertEquals(1, drills.size)
        assertEquals("Equal Trades", drills[0].category)
        assertEquals(4, drills[0].ply)
        assertEquals("e5d4", drills[0].answerUci)
        assertEquals("exd4", drills[0].bestSan)
    }

    @Test
    fun scanPercentGoesFromZeroToOneHundred() {
        // Reference scan panel: 0% at the start, 83% mid-scan, 100% done.
        assertEquals(0, scanPercentOf(0, 60))
        assertEquals(83, scanPercentOf(50, 60))
        assertEquals(100, scanPercentOf(60, 60))
        assertEquals(100, scanPercentOf(75, 60))
        assertEquals(0, scanPercentOf(0, 0))
        assertEquals("Chess is the gymnasium of the mind. - Blaise Pascal", SCAN_PASCAL_QUOTE)
    }

    @Test
    fun skillMoveCountCountsBrilliantAndGreatPerColour() {
        val game = gameFromSans(listOf("e4", "e5", "Nf3", "Nc6"))
        val labels = mapOf(
            0 to MoveLabel("Great", 0, "", 0.0),
            1 to MoveLabel("Best", 0, "", 0.0),
            2 to MoveLabel("Brilliant", 0, "", 0.0),
            3 to MoveLabel("Great", 0, "", 0.0)
        )
        assertEquals(2, skillMoveCount(game, labels, isWhite = true))
        assertEquals(1, skillMoveCount(game, labels, isWhite = false))
        assertEquals(0, skillMoveCount(game, emptyMap(), isWhite = true))
    }

    @Test
    fun missedBestMovesBecomeFindTheBestMoveDrills() {
        val game = gameFromSans(listOf("e4", "e5", "Nf3"))
        val analyses = mapOf(
            2 to analysis(bestMove = "d2d4", bestSan = "d4")
        )
        val labels = mapOf(2 to MoveLabel("Mistake", 220, "d2d4", 0.22))

        val drills = buildSkillDrills(game, analyses, labels)

        assertEquals(1, drills.size)
        assertEquals("Find the Best Move", drills[0].category)
        assertEquals(3, drills[0].ply)
        assertEquals("d2d4", drills[0].answerUci)
    }
}
