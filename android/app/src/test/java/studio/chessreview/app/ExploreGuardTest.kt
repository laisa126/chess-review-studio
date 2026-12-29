package studio.chessreview.app

import org.junit.Assert.assertEquals
import org.junit.Test
import studio.chessreview.app.ui.ExploreMoveAction
import studio.chessreview.app.ui.exploreMoveAction

class ExploreGuardTest {

    @Test
    fun atGameEndExploredMoveJustPlays() {
        assertEquals(
            ExploreMoveAction.PLAY,
            exploreMoveAction(currentIndex = 10, totalMoves = 10, playedUci = "g1f3", recordedUci = null)
        )
        assertEquals(
            ExploreMoveAction.PLAY,
            exploreMoveAction(currentIndex = 0, totalMoves = 0, playedUci = "e2e4", recordedUci = null)
        )
    }

    @Test
    fun replayingRecordedMoveMidGameAdvancesWithoutReplacing() {
        assertEquals(
            ExploreMoveAction.ADVANCE_RECORDED,
            exploreMoveAction(currentIndex = 3, totalMoves = 20, playedUci = "g1f3", recordedUci = "g1f3")
        )
    }

    @Test
    fun alternativeMidGameMustConfirmBeforeReplacing() {
        assertEquals(
            ExploreMoveAction.CONFIRM_REPLACE,
            exploreMoveAction(currentIndex = 3, totalMoves = 20, playedUci = "d2d4", recordedUci = "g1f3")
        )
        // Even a one-move-deep future needs confirmation.
        assertEquals(
            ExploreMoveAction.CONFIRM_REPLACE,
            exploreMoveAction(currentIndex = 19, totalMoves = 20, playedUci = "a2a3", recordedUci = "h2h3")
        )
    }

    @Test
    fun promotionChoiceIsPartOfTheUciComparison() {
        // Queen promotion recorded; the same from/to as a knight promotion
        // is a different move and must not silently advance.
        assertEquals(
            ExploreMoveAction.CONFIRM_REPLACE,
            exploreMoveAction(currentIndex = 5, totalMoves = 9, playedUci = "e7e8n", recordedUci = "e7e8q")
        )
        assertEquals(
            ExploreMoveAction.ADVANCE_RECORDED,
            exploreMoveAction(currentIndex = 5, totalMoves = 9, playedUci = "e7e8q", recordedUci = "e7e8q")
        )
    }
}
