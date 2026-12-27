package studio.chessreview.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.chessreview.app.chess.Color
import studio.chessreview.app.chess.GameStatus
import studio.chessreview.app.chess.Piece
import studio.chessreview.app.chess.PieceType
import studio.chessreview.app.chess.Position
import studio.chessreview.app.chess.squareAt

class ChessCoreTest {
    @Test
    fun startPositionFenAndPerft() {
        val position = Position.startPosition()
        assertEquals(Position.START_FEN, position.toFen())
        assertEquals(20, position.legalMoves().size)
        assertEquals(400L, position.perft(2))
        assertEquals(8_902L, position.perft(3))
    }

    @Test
    fun foolsMateIsCheckmate() {
        var position = Position.startPosition()
        for (san in listOf("f3", "e5", "g4", "Qh4#")) {
            position = position.apply(position.moveFromSan(san))
        }
        assertEquals(GameStatus.CHECKMATE, position.status())
        assertTrue(position.isInCheck(position.turn))
    }

    @Test
    fun castlingMovesAreGeneratedAndSanParsed() {
        val position = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val sans = position.legalMoves().map { position.toSan(it) }
        assertTrue("O-O" in sans)
        assertTrue("O-O-O" in sans)

        val afterKingside = position.apply(position.moveFromSan("O-O"))
        assertEquals(
            "r3k2r/8/8/8/8/8/8/R4RK1 b kq - 1 1",
            afterKingside.toFen()
        )
    }

    @Test
    fun enPassantCaptureRemovesPawn() {
        var position = Position.startPosition()
        for (san in listOf("e4", "a6", "e5", "d5")) {
            position = position.apply(position.moveFromSan(san))
        }
        val after = position.apply(position.moveFromSan("exd6"))
        assertEquals(Piece(PieceType.PAWN, Color.WHITE), after.pieceAt(squareAt(3, 5))) // d6
        assertEquals(null, after.pieceAt(squareAt(3, 4))) // d5: captured pawn removed
        assertEquals(null, after.pieceAt(squareAt(4, 4))) // e5: pawn moved
    }
}
