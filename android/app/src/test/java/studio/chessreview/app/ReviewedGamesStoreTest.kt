package studio.chessreview.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.chessreview.app.ui.ChessComGameSummary
import studio.chessreview.app.ui.MoveLabel
import studio.chessreview.app.ui.PositionAnalysis
import studio.chessreview.app.ui.StoredGame
import studio.chessreview.app.ui.StoredLibrary
import studio.chessreview.app.ui.decodeAnalysesBlock
import studio.chessreview.app.ui.decodeLabelsBlock
import studio.chessreview.app.ui.encodeAnalysesBlock
import studio.chessreview.app.ui.encodeLabelsBlock
import studio.chessreview.app.ui.mergeChessComGames
import studio.chessreview.app.ui.storedGameIdForPgn

class ReviewedGamesStoreTest {

    private fun analysis(evalWhiteCp: Int, bestMove: String?): PositionAnalysis =
        PositionAnalysis(
            fen = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1",
            evalWhiteCp = evalWhiteCp,
            mateWhite = null,
            bestMove = bestMove,
            bestSan = bestMove?.let { "e5" },
            pvSan = listOf("e5", "Nf3"),
            depth = 16,
            nodes = 123456L,
            nps = 789L,
            secondEvalWhiteCp = evalWhiteCp - 40,
            secondMateWhite = null,
            pvUci = listOf("e7e5", "g1f3")
        )

    private fun storedGame(id: String, reviewedAtMs: Long): StoredGame = StoredGame(
        id = id,
        title = "Laisa wekesa vs natural_born_chiller",
        whiteUsername = "Laisa wekesa",
        blackUsername = "natural_born_chiller",
        result = "1-0",
        source = "chess.com (@Laisa wekesa)",
        perspectiveUsername = "Laisa wekesa",
        flipped = true,
        currentPly = 23,
        moveCount = 40,
        reviewedAtMs = reviewedAtMs,
        pgn = "[Event \"Live Chess\"]\n[White \"Laisa wekesa\"]\n[Black \"natural_born_chiller\"]\n\n1. e4 e5 2. Nf3 Nc6 1-0",
        analyses = mapOf(
            0 to analysis(20, "e2e4"),
            1 to analysis(-10, "e7e5")
        ),
        labels = mapOf(
            0 to MoveLabel("Book", 0, "e2e4", 0.0),
            1 to MoveLabel("Mistake", 180, "e7e5", 0.18)
        ),
        summaryText = "Best 3 • Mistake 1"
    )

    @Test
    fun gameIdIsStableForTheSamePgn() {
        val pgn = storedGame("x", 1L).pgn
        assertEquals(storedGameIdForPgn(pgn), storedGameIdForPgn(pgn))
        assertEquals(20, storedGameIdForPgn(pgn).length)
    }

    @Test
    fun analysesAndLabelsBlocksRoundTrip() {
        val analyses = mapOf(
            0 to analysis(20, "e2e4"),
            3 to analysis(-150, null)
        )
        val decodedAnalyses = decodeAnalysesBlock(encodeAnalysesBlock(analyses))
        assertEquals(analyses, decodedAnalyses)

        val labels = mapOf(
            0 to MoveLabel("Book", 0, "e2e4", 0.0),
            2 to MoveLabel("Blunder", 900, "d1h5", 0.42)
        )
        assertEquals(labels, decodeLabelsBlock(encodeLabelsBlock(labels)))

        // Corrupt lines are skipped, never fatal.
        assertTrue(decodeAnalysesBlock("garbage\n0|fen|1").isEmpty())
        assertTrue(decodeLabelsBlock("not a label line").isEmpty())
    }

    @Test
    fun librarySerializesAndParsesBack() {
        val store = studio.chessreview.app.ui.ReviewedGamesStore(
            java.io.File("build/nonexistent-dir/library.txt")
        )
        val library = StoredLibrary(
            games = listOf(storedGame("abc123", 1_700_000_000_000L)),
            linkedUsername = "Laisa wekesa",
            linkedAvatarUrl = "https://images.chesscomfiles.com/uploads/profile.jpg",
            linkedProfileUrl = "https://www.chess.com/member/Laisa%20wekesa",
            lastGameId = "abc123",
            lastPly = 23
        )
        val parsed = store.parse(store.serialize(library))
        assertEquals(library.linkedUsername, parsed.linkedUsername)
        assertEquals(library.linkedAvatarUrl, parsed.linkedAvatarUrl)
        assertEquals(library.lastGameId, parsed.lastGameId)
        assertEquals(library.lastPly, parsed.lastPly)
        assertEquals(1, parsed.games.size)
        val game = parsed.games.single()
        assertEquals("Laisa wekesa", game.whiteUsername)
        assertEquals("natural_born_chiller", game.blackUsername)
        assertTrue(game.flipped)
        assertEquals(23, game.currentPly)
        assertEquals(40, game.moveCount)
        assertEquals(library.games.single().pgn, game.pgn)
        assertEquals(library.games.single().analyses, game.analyses)
        assertEquals(library.games.single().labels, game.labels)
        assertEquals("Best 3 • Mistake 1", game.summaryText)

        // A corrupt file parses to an empty library instead of crashing.
        val corrupt = store.parse("complete garbage\n|||")
        assertTrue(corrupt.games.isEmpty())
        assertTrue(corrupt.linkedUsername.isBlank())
    }

    @Test
    fun overlappingArchivesMergeNewestFirstWithoutDuplicates() {
        fun game(white: String, black: String, end: Long, pgn: String) =
            ChessComGameSummary(
                pgn = pgn,
                whiteUsername = white,
                blackUsername = black,
                whiteRating = 1500,
                blackRating = 1400,
                whiteResult = "win",
                blackResult = "resigned",
                timeClass = "blitz",
                rated = true,
                endTimeSec = end
            )
        val older = game("me", "you", 1_000L, "pgn-old")
        val middle = game("me", "them", 2_000L, "pgn-mid")
        val newest = game("opp", "me", 3_000L, "pgn-new")

        val merged = mergeChessComGames(listOf(older, newest, middle, middle.copy()))

        assertEquals(3, merged.size)
        assertEquals(listOf(3_000L, 2_000L, 1_000L), merged.map { it.endTimeSec })
        assertEquals(newest, merged.first())
    }
}
