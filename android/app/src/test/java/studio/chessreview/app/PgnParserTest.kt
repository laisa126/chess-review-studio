package studio.chessreview.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.chessreview.app.chess.GameStatus
import studio.chessreview.app.chess.PgnParser

class PgnParserTest {
    @Test
    fun sampleGameParsesToCheckmate() {
        val games = PgnParser.parseGames(PgnParser.SAMPLE_PGN)
        assertEquals(1, games.size)
        val game = games.single()
        assertEquals("1-0", game.result)
        assertEquals(33, game.moves.size)
        assertEquals("Rd8#", game.sans.last())

        var position = game.startPosition
        for (move in game.moves) position = position.apply(move)
        assertEquals(GameStatus.CHECKMATE, position.status())
        assertTrue(game.title.contains("Paul Morphy"))
    }

    @Test
    fun commentsVariationsAndMoveNumbersAreHandled() {
        val pgn = """
            [Event "Test"]
            [White "A"]
            [Black "B"]
            [Result "*"]

            1. e4 {best by test} e5 (1... c5 2. Nf3 d6) 2. Nf3 Nc6 *
        """.trimIndent()

        val game = PgnParser.parseGames(pgn).single()
        assertEquals(listOf("e4", "e5", "Nf3", "Nc6"), game.sans)
    }
}
