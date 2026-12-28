package studio.chessreview.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.chessreview.app.chess.Move
import studio.chessreview.app.chess.Position
import studio.chessreview.app.ui.CoachText
import studio.chessreview.app.ui.LoadedGame
import studio.chessreview.app.ui.MoveLabel
import studio.chessreview.app.ui.PositionAnalysis

class CoachTextTest {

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
        evalWhiteCp: Int? = 0,
        mateWhite: Int? = null,
        bestMove: String? = null,
        bestSan: String? = null,
        pvSan: List<String> = emptyList(),
        secondEvalWhiteCp: Int? = null,
        secondMateWhite: Int? = null
    ): PositionAnalysis = PositionAnalysis(
        fen = fen,
        evalWhiteCp = evalWhiteCp,
        mateWhite = mateWhite,
        bestMove = bestMove,
        bestSan = bestSan,
        pvSan = pvSan,
        depth = 16,
        nodes = null,
        nps = null,
        secondEvalWhiteCp = secondEvalWhiteCp,
        secondMateWhite = secondMateWhite
    )

    @Test
    fun bookMoveNamesTheOpeningAndExplainsTheIdea() {
        val game = gameFromSans(listOf("e4", "c5"))
        val analyses = mapOf(
            0 to analysis(evalWhiteCp = 20, bestMove = "e2e4", bestSan = "e4"),
            1 to analysis(fen = game.positions[1].toFen(), evalWhiteCp = 25, bestMove = "c7c5", bestSan = "c5"),
            2 to analysis(fen = game.positions[2].toFen(), evalWhiteCp = 30)
        )
        val labels = mapOf(
            0 to MoveLabel("Book", 0, "e2e4", 0.0),
            1 to MoveLabel("Book", 0, "c7c5", 0.0)
        )

        assertEquals(
            "Sicilian Defense: c5",
            CoachText.headline(game, analyses, labels, ply = 2)
        )
        val body = CoachText.body(game, analyses, labels, ply = 2)
        assertTrue(body, body.contains("moves the pawn from c7 to c5"))
        assertTrue(body, body.contains("Sicilian Defence"))
    }

    @Test
    fun blunderExplainsTheBetterMoveReplyAndCost() {
        val game = gameFromSans(listOf("e4", "e5"))
        val analyses = mapOf(
            0 to analysis(evalWhiteCp = 20, bestMove = "e2e4", bestSan = "e4"),
            1 to analysis(
                fen = game.positions[1].toFen(),
                evalWhiteCp = 30,
                bestMove = "c7c5",
                bestSan = "c5"
            ),
            2 to analysis(fen = game.positions[2].toFen(), evalWhiteCp = 500, bestMove = "d2d4", bestSan = "d4")
        )
        val labels = mapOf(
            0 to MoveLabel("Book", 0, "e2e4", 0.0),
            1 to MoveLabel("Blunder", 450, "c7c5", 0.4)
        )

        assertEquals(
            "A costly slip: e5",
            CoachText.headline(game, analyses, labels, ply = 2)
        )
        val body = CoachText.body(game, analyses, labels, ply = 2)
        assertTrue(body, body.contains("Better was c5"))
        assertTrue(body, body.contains("strongest reply"))
        assertTrue(body, body.contains("4.5 pawns"))
    }

    @Test
    fun missNamesTheChanceThatWasAvailable() {
        val game = gameFromSans(listOf("e4", "e5", "Nf3"))
        val analyses = mapOf(
            2 to analysis(fen = game.positions[2].toFen(), evalWhiteCp = 200, bestMove = "d2d4", bestSan = "d4"),
            3 to analysis(fen = game.positions[3].toFen(), evalWhiteCp = -100, bestMove = "b8c6", bestSan = "Nc6")
        )
        val labels = mapOf(2 to MoveLabel("Miss", 300, "d2d4", 0.3))

        assertEquals(
            "There was d4",
            CoachText.headline(game, analyses, labels, ply = 3)
        )
        val body = CoachText.body(game, analyses, labels, ply = 3)
        assertTrue(body, body.contains("The chance was d4: it claims a central square"))
    }

    @Test
    fun greatMoveCitesTheRunnerUpGap() {
        val game = gameFromSans(listOf("e4"))
        val analyses = mapOf(
            0 to analysis(
                evalWhiteCp = 30,
                bestMove = "e2e4",
                bestSan = "e4",
                pvSan = listOf("e4", "c5", "Nf3"),
                secondEvalWhiteCp = -250
            ),
            1 to analysis(fen = game.positions[1].toFen(), evalWhiteCp = 35)
        )
        val labels = mapOf(0 to MoveLabel("Great", 0, "e2e4", 0.0))

        assertEquals(
            "Only e4 preserves the result",
            CoachText.headline(game, analyses, labels, ply = 1)
        )
        val body = CoachText.body(game, analyses, labels, ply = 1)
        assertTrue(body, body.contains("runner-up drops about"))
        assertTrue(body, body.contains("points of expected score"))
    }

    @Test
    fun startingPositionBodyUsesTheEngineEvaluation() {
        val game = gameFromSans(listOf("e4"))
        val analyses = mapOf(
            0 to analysis(evalWhiteCp = 20, bestMove = "e2e4", bestSan = "e4")
        )

        assertEquals(
            "Starting position",
            CoachText.headline(game, analyses, emptyMap(), ply = 0)
        )
        val body = CoachText.body(game, analyses, emptyMap(), ply = 0)
        assertTrue(body, body.contains("evaluates the start at +0.20"))
        assertTrue(body, body.contains("begins with e4"))
    }
}
