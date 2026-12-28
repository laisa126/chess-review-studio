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

    private fun gameFromFen(fen: String, sans: List<String>): LoadedGame {
        var position = Position.fromFen(fen)
        val startPosition = position
        val moves = mutableListOf<Move>()
        for (san in sans) {
            val move = position.moveFromSan(san)
            moves += move
            position = position.apply(move)
        }
        return LoadedGame(
            title = "Test",
            headers = emptyMap(),
            startPosition = startPosition,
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
            "c5 is a book move",
            CoachText.headline(game, analyses, labels, ply = 2)
        )
        val body = CoachText.body(game, analyses, labels, ply = 2)
        assertTrue(body, body.contains("claims the center with a pawn"))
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
            "e5 is a blunder",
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
            "Nf3 is a miss",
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
            "e4 is a great move",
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

    // The reference-game patterns from the screenshots: POV-aware coach
    // sentences for development, restriction, setup play, equal trades,
    // recaptures and material-losing mistakes.

    private fun labelsOf(vararg entries: Pair<Int, String>): Map<Int, MoveLabel> =
        entries.associate { (index, label) -> index to MoveLabel(label, 0, "", 0.0) }

    @Test
    fun developingTheKnightUsesReferenceWording() {
        val game = gameFromSans(listOf("e4", "e5", "d3", "Nc6"))
        val analyses = mapOf(
            3 to analysis(
                fen = game.positions[3].toFen(),
                evalWhiteCp = 15,
                bestMove = "b8c6",
                bestSan = "Nc6",
                pvSan = listOf("Nc6", "c3")
            ),
            4 to analysis(fen = game.positions[4].toFen(), evalWhiteCp = -5)
        )
        val labels = labelsOf(3 to "Best")

        assertEquals(
            "Nc6 is best",
            CoachText.headline(game, analyses, labels, ply = 4)
        )
        val body = CoachText.body(
            game, analyses, labels, ply = 4,
            userColor = studio.chessreview.app.chess.Color.BLACK
        )
        assertTrue(body, body.contains("You are bringing your knight into play, eyeing the central squares."))
    }

    @Test
    fun equalExchangeIsNamedAsSuch() {
        val game = gameFromSans(listOf("e4", "e5", "d4", "exd4"))
        val analyses = mapOf(
            3 to analysis(
                fen = game.positions[3].toFen(),
                evalWhiteCp = 40,
                bestMove = "e5d4",
                bestSan = "exd4"
            ),
            4 to analysis(fen = game.positions[4].toFen(), evalWhiteCp = 35)
        )
        val labels = labelsOf(3 to "Best")

        val body = CoachText.body(
            game, analyses, labels, ply = 4,
            userColor = studio.chessreview.app.chess.Color.BLACK
        )
        assertTrue(body, body.contains("You exchange pieces of equal value."))
    }

    @Test
    fun recaptureIsNamedAsSuch() {
        val game = gameFromSans(listOf("e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4"))
        val analyses = mapOf(
            6 to analysis(
                fen = game.positions[6].toFen(),
                evalWhiteCp = 20,
                bestMove = "f3d4",
                bestSan = "Nxd4"
            ),
            7 to analysis(fen = game.positions[7].toFen(), evalWhiteCp = 25)
        )
        val labels = labelsOf(6 to "Best")

        val body = CoachText.body(
            game, analyses, labels, ply = 7,
            userColor = studio.chessreview.app.chess.Color.WHITE
        )
        assertTrue(body, body.contains("You recaptured the pawn."))
    }

    @Test
    fun pawnRestrictingAKnightUsesReferenceWording() {
        val game = gameFromSans(listOf("e4", "e5", "d3", "Nc6", "c3"))
        val analyses = mapOf(
            4 to analysis(
                fen = game.positions[4].toFen(),
                evalWhiteCp = -10,
                bestMove = "c2c3",
                bestSan = "c3",
                pvSan = listOf("c3", "Bc5")
            ),
            5 to analysis(fen = game.positions[5].toFen(), evalWhiteCp = -16)
        )
        val labels = labelsOf(4 to "Excellent")

        val body = CoachText.body(
            game, analyses, labels, ply = 5,
            userColor = studio.chessreview.app.chess.Color.BLACK
        )
        assertTrue(body, body.contains("Your opponent uses a pawn to restrict your knight."))
    }

    @Test
    fun edgeBishopDevelopmentInOpeningIsASetupPattern() {
        // The reference sequence: ...b5 vacates b7, so the c8 bishop
        // reaches a6 (a c5 bishop cannot — that is not a diagonal).
        val game = gameFromSans(
            listOf("e4", "e5", "d3", "Nc6", "c3", "Bc5", "h3", "a5", "a3", "b5", "g4", "Ba6")
        )
        val analyses = mapOf(
            11 to analysis(
                fen = game.positions[11].toFen(),
                evalWhiteCp = -51,
                bestMove = "c8a6",
                bestSan = "Ba6",
                pvSan = listOf("Ba6", "Bd2")
            ),
            12 to analysis(fen = game.positions[12].toFen(), evalWhiteCp = -56)
        )
        val labels = labelsOf(11 to "Excellent")

        val body = CoachText.body(
            game, analyses, labels, ply = 12,
            userColor = studio.chessreview.app.chess.Color.BLACK
        )
        assertTrue(body, body.contains("Your opening setup is taking shape nicely."))
    }

    @Test
    fun materialLosingMistakeNamesTheMaterialLoss() {
        val game = gameFromSans(
            listOf("e4", "e5", "d3", "Nc6", "c3", "Bc5", "h3", "a5", "a3", "b5", "g4", "Ba6", "Bd2", "b4")
        )
        val analyses = mapOf(
            13 to analysis(
                fen = game.positions[13].toFen(),
                evalWhiteCp = 60,
                bestMove = "d7d5",
                bestSan = "d5"
            ),
            14 to analysis(fen = game.positions[14].toFen(), evalWhiteCp = 97)
        )
        val labels = mapOf(13 to MoveLabel("Mistake", 180, "b5b4", 0.18))

        val body = CoachText.body(
            game, analyses, labels, ply = 14,
            userColor = studio.chessreview.app.chess.Color.BLACK
        )
        assertTrue(body, body.contains("You are losing material this way."))
    }

    // Reference patterns from the newest screenshots: the Kh6 blunder
    // where both sides' tactics are forks, and Kg7 as the best move
    // stepping the king out of check.

    @Test
    fun blunderAllowingAForkNamesBothForks() {
        // Black to move. ...Nc2 would royal-fork Ke1/Ra1 (and the a3
        // pawn, so Black wins a pawn); the played ...h6 instead lets
        // White reply Nc7+, forking Ke8 and Ra8 — Black loses material.
        val fen = "r3k3/pp1ppppp/8/1N6/1n6/P7/8/R3K3 b - - 0 1"
        val game = gameFromFen(fen, listOf("h6"))
        val analyses = mapOf(
            0 to analysis(
                fen = fen,
                evalWhiteCp = -400,
                bestMove = "b4c2",
                bestSan = "Nc2+"
            ),
            1 to analysis(
                fen = game.positions[1].toFen(),
                evalWhiteCp = 900,
                bestMove = "b5c7",
                bestSan = "Nc7+"
            )
        )
        val labels = mapOf(0 to MoveLabel("Blunder", 900, "b4c2", 0.0))

        assertEquals(
            "h6 is a blunder",
            CoachText.headline(game, analyses, labels, ply = 1)
        )
        val body = CoachText.body(
            game, analyses, labels, ply = 1,
            userColor = studio.chessreview.app.chess.Color.BLACK
        )
        assertTrue(
            body,
            body.contains("You permitted the opponent to win material through an eventual fork.")
        )
        assertTrue(
            body,
            body.contains("You had an opportunity to win a pawn through an eventual fork.")
        )
    }

    @Test
    fun kingEscapingCheckUsesReferenceWording() {
        // Black king on e8 is in check from the queen on h5; Kd8 steps
        // out of check and is the best move.
        val fen = "4k3/8/8/7Q/8/8/8/4K3 b - - 0 1"
        val game = gameFromFen(fen, listOf("Kd8"))
        val analyses = mapOf(
            0 to analysis(
                fen = fen,
                evalWhiteCp = -325,
                bestMove = "e8d8",
                bestSan = "Kd8",
                pvSan = listOf("Kd8", "a3")
            ),
            1 to analysis(fen = game.positions[1].toFen(), evalWhiteCp = -310)
        )
        val labels = labelsOf(0 to "Best")

        val body = CoachText.body(
            game, analyses, labels, ply = 1,
            userColor = studio.chessreview.app.chess.Color.BLACK
        )
        assertEquals(
            "You step your king away from the checking queen.",
            body
        )
    }

    @Test
    fun playedForkIsNamedAsAForKWithItsTargets() {
        // White Nc7+ forks the black king on e8 and rook on a8.
        val fen = "r3k3/pp1ppppp/8/1N6/1n6/P7/8/R3K3 w - - 0 1"
        val game = gameFromFen(fen, listOf("Nc7+"))
        val analyses = mapOf(
            0 to analysis(
                fen = fen,
                evalWhiteCp = 900,
                bestMove = "b5c7",
                bestSan = "Nc7+"
            ),
            1 to analysis(fen = game.positions[1].toFen(), evalWhiteCp = 920)
        )
        val labels = labelsOf(0 to "Best")

        val body = CoachText.body(
            game, analyses, labels, ply = 1,
            userColor = studio.chessreview.app.chess.Color.WHITE
        )
        assertTrue(
            body,
            body.contains("You fork the king and the rook with your knight.")
        )
    }
}
