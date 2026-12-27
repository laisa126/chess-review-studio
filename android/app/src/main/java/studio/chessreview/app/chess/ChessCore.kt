package studio.chessreview.app.chess

import kotlin.math.abs

enum class Color {
    WHITE,
    BLACK;

    fun opposite(): Color = if (this == WHITE) BLACK else WHITE
}

enum class PieceType {
    PAWN,
    KNIGHT,
    BISHOP,
    ROOK,
    QUEEN,
    KING;

    fun letter(): Char = when (this) {
        PAWN -> 'P'
        KNIGHT -> 'N'
        BISHOP -> 'B'
        ROOK -> 'R'
        QUEEN -> 'Q'
        KING -> 'K'
    }
}

data class Piece(val type: PieceType, val color: Color)

data class Move(
    val from: Int,
    val to: Int,
    val promotion: PieceType? = null
) {
    fun uci(): String {
        val promo = promotion?.letter()?.lowercaseChar()?.toString() ?: ""
        return squareName(from) + squareName(to) + promo
    }

    companion object {
        fun parseUci(uci: String): Move? {
            val text = uci.trim()
            if (text.length < 4 || text.length > 5) return null
            val from = parseSquare(text.substring(0, 2)) ?: return null
            val to = parseSquare(text.substring(2, 4)) ?: return null
            val promotion = if (text.length == 5) {
                when (text[4].lowercaseChar()) {
                    'q' -> PieceType.QUEEN
                    'r' -> PieceType.ROOK
                    'b' -> PieceType.BISHOP
                    'n' -> PieceType.KNIGHT
                    else -> return null
                }
            } else {
                null
            }
            return Move(from, to, promotion)
        }
    }
}

enum class GameStatus {
    ONGOING,
    CHECKMATE,
    STALEMATE,
    DRAW
}

fun fileOf(square: Int): Int = square % 8

fun rankOf(square: Int): Int = square / 8

fun squareAt(file: Int, rank: Int): Int = rank * 8 + file

fun squareName(square: Int): String = "${'a' + fileOf(square)}${rankOf(square) + 1}"

fun parseSquare(name: String): Int? {
    if (name.length != 2) return null
    val file = name[0] - 'a'
    val rank = name[1] - '1'
    if (file !in 0..7 || rank !in 0..7) return null
    return squareAt(file, rank)
}

data class Position(
    val board: List<Piece?>,
    val turn: Color,
    val castlingRights: Int,
    val enPassantSquare: Int = -1,
    val halfmoveClock: Int = 0,
    val fullmoveNumber: Int = 1
) {
    init {
        require(board.size == 64) { "A position board must contain exactly 64 squares" }
    }

    fun pieceAt(square: Int): Piece? = board.getOrNull(square)

    fun apply(move: Move): Position {
        val moving = board[move.from] ?: error("No piece on ${squareName(move.from)}")
        val captured = board[move.to]
        val isEnPassantCapture = moving.type == PieceType.PAWN &&
            move.to == enPassantSquare &&
            captured == null &&
            fileOf(move.from) != fileOf(move.to)

        val nextBoard = board.toMutableList()
        nextBoard[move.from] = null
        if (isEnPassantCapture) {
            val capturedPawnSquare = squareAt(fileOf(move.to), rankOf(move.from))
            nextBoard[capturedPawnSquare] = null
        }

        if (moving.type == PieceType.KING && abs(fileOf(move.to) - fileOf(move.from)) == 2) {
            when (move.to) {
                squareAt(6, 0) -> { // White O-O: rook h1 -> f1
                    nextBoard[squareAt(5, 0)] = nextBoard[squareAt(7, 0)]
                    nextBoard[squareAt(7, 0)] = null
                }
                squareAt(2, 0) -> { // White O-O-O: rook a1 -> d1
                    nextBoard[squareAt(3, 0)] = nextBoard[squareAt(0, 0)]
                    nextBoard[squareAt(0, 0)] = null
                }
                squareAt(6, 7) -> { // Black O-O: rook h8 -> f8
                    nextBoard[squareAt(5, 7)] = nextBoard[squareAt(7, 7)]
                    nextBoard[squareAt(7, 7)] = null
                }
                squareAt(2, 7) -> { // Black O-O-O: rook a8 -> d8
                    nextBoard[squareAt(3, 7)] = nextBoard[squareAt(0, 7)]
                    nextBoard[squareAt(0, 7)] = null
                }
            }
        }

        nextBoard[move.to] = if (move.promotion != null) {
            Piece(move.promotion, moving.color)
        } else {
            moving
        }

        var rights = castlingRights
        if (moving.type == PieceType.KING) {
            rights = if (moving.color == Color.WHITE) {
                rights and (CASTLING_WHITE_KINGSIDE or CASTLING_WHITE_QUEENSIDE).inv()
            } else {
                rights and (CASTLING_BLACK_KINGSIDE or CASTLING_BLACK_QUEENSIDE).inv()
            }
        }
        when (move.from) {
            squareAt(0, 0) -> rights = rights and CASTLING_WHITE_QUEENSIDE.inv()
            squareAt(7, 0) -> rights = rights and CASTLING_WHITE_KINGSIDE.inv()
            squareAt(0, 7) -> rights = rights and CASTLING_BLACK_QUEENSIDE.inv()
            squareAt(7, 7) -> rights = rights and CASTLING_BLACK_KINGSIDE.inv()
        }
        when (move.to) {
            squareAt(0, 0) -> rights = rights and CASTLING_WHITE_QUEENSIDE.inv()
            squareAt(7, 0) -> rights = rights and CASTLING_WHITE_KINGSIDE.inv()
            squareAt(0, 7) -> rights = rights and CASTLING_BLACK_QUEENSIDE.inv()
            squareAt(7, 7) -> rights = rights and CASTLING_BLACK_KINGSIDE.inv()
        }

        val newEnPassant = if (
            moving.type == PieceType.PAWN &&
            abs(rankOf(move.to) - rankOf(move.from)) == 2
        ) {
            squareAt(fileOf(move.from), (rankOf(move.from) + rankOf(move.to)) / 2)
        } else {
            -1
        }
        val resetsHalfmove = moving.type == PieceType.PAWN || captured != null || isEnPassantCapture
        return Position(
            board = nextBoard,
            turn = moving.color.opposite(),
            castlingRights = rights,
            enPassantSquare = newEnPassant,
            halfmoveClock = if (resetsHalfmove) 0 else halfmoveClock + 1,
            fullmoveNumber = if (moving.color == Color.BLACK) fullmoveNumber + 1 else fullmoveNumber
        )
    }

    fun legalMoves(): List<Move> {
        val movingColor = turn
        return pseudoMoves(movingColor).filter { move ->
            !apply(move).isInCheck(movingColor)
        }
    }

    fun status(): GameStatus {
        if (legalMoves().isEmpty()) {
            return if (isInCheck(turn)) GameStatus.CHECKMATE else GameStatus.STALEMATE
        }
        if (halfmoveClock >= 100 || insufficientMaterial()) return GameStatus.DRAW
        return GameStatus.ONGOING
    }

    fun isInCheck(color: Color): Boolean {
        val kingSquare = board.indexOfFirst { it?.type == PieceType.KING && it.color == color }
        if (kingSquare < 0) return false
        return isSquareAttacked(kingSquare, color.opposite())
    }

    fun isSquareAttacked(square: Int, attacker: Color): Boolean {
        val file = fileOf(square)
        val rank = rankOf(square)

        val pawnRank = if (attacker == Color.WHITE) rank - 1 else rank + 1
        if (pawnRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val pf = file + df
                if (pf in 0..7) {
                    val piece = pieceAt(squareAt(pf, pawnRank))
                    if (piece != null && piece.color == attacker && piece.type == PieceType.PAWN) return true
                }
            }
        }

        for ((df, dr) in KNIGHT_OFFSETS) {
            val nf = file + df
            val nr = rank + dr
            if (nf in 0..7 && nr in 0..7) {
                val piece = pieceAt(squareAt(nf, nr))
                if (piece != null && piece.color == attacker && piece.type == PieceType.KNIGHT) return true
            }
        }

        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val nf = file + df
                val nr = rank + dr
                if (nf in 0..7 && nr in 0..7) {
                    val piece = pieceAt(squareAt(nf, nr))
                    if (piece != null && piece.color == attacker && piece.type == PieceType.KING) return true
                }
            }
        }

        return slidingAttacks(square, attacker, ORTHOGONAL_DIRECTIONS, PieceType.ROOK) ||
            slidingAttacks(square, attacker, DIAGONAL_DIRECTIONS, PieceType.BISHOP)
    }

    fun toSan(move: Move): String {
        val legal = legalMoves()
        require(move in legal) { "Illegal move ${move.uci()} in position ${toFen()}" }
        val piece = pieceAt(move.from) ?: error("No piece on ${squareName(move.from)}")
        val captured = pieceAt(move.to)
        val isEnPassantCapture = piece.type == PieceType.PAWN &&
            move.to == enPassantSquare &&
            captured == null &&
            fileOf(move.from) != fileOf(move.to)
        val isCapture = captured != null || isEnPassantCapture

        var san = when {
            piece.type == PieceType.KING && abs(fileOf(move.to) - fileOf(move.from)) == 2 -> {
                if (fileOf(move.to) == 6) "O-O" else "O-O-O"
            }
            piece.type == PieceType.PAWN -> {
                if (isCapture) {
                    "${'a' + fileOf(move.from)}x${squareName(move.to)}"
                } else {
                    squareName(move.to)
                }
            }
            else -> {
                val rivals = legal.filter { candidate ->
                    candidate.to == move.to &&
                        candidate.from != move.from &&
                        pieceAt(candidate.from)?.type == piece.type
                }
                val disambiguation = if (rivals.isEmpty()) {
                    ""
                } else {
                    val sameFile = rivals.any { fileOf(it.from) == fileOf(move.from) }
                    val sameRank = rivals.any { rankOf(it.from) == rankOf(move.from) }
                    when {
                        !sameFile -> "${'a' + fileOf(move.from)}"
                        !sameRank -> "${rankOf(move.from) + 1}"
                        else -> squareName(move.from)
                    }
                }
                "${piece.type.letter()}$disambiguation${if (isCapture) "x" else ""}${squareName(move.to)}"
            }
        }

        if (move.promotion != null) {
            san += "=${move.promotion.letter()}"
        }

        val after = apply(move)
        return san + when (after.status()) {
            GameStatus.CHECKMATE -> "#"
            else -> if (after.isInCheck(after.turn)) "+" else ""
        }
    }

    fun moveFromSan(tokenRaw: String): Move {
        val legal = legalMoves()
        val raw = tokenRaw.trim().removeSuffix("e.p.").trim()
        val noSuffix = raw.trimEnd('+', '#', '!', '?')
        val upper = noSuffix.uppercase().replace("0", "O")
        if (upper.startsWith("O-O-O")) {
            return legal.firstOrNull {
                pieceAt(it.from)?.type == PieceType.KING && fileOf(it.to) == 2
            } ?: error("Castling queenside is not legal in position ${toFen()}")
        }
        if (upper.startsWith("O-O")) {
            return legal.firstOrNull {
                pieceAt(it.from)?.type == PieceType.KING && fileOf(it.to) == 6
            } ?: error("Castling kingside is not legal in position ${toFen()}")
        }

        val candidate = noSuffix.replace(":", "x")
        return legal.firstOrNull { move ->
            toSan(move).trimEnd('+', '#', '!', '?') == candidate
        } ?: legal.firstOrNull { it.uci() == candidate } ?: error(
            "Could not parse SAN '$tokenRaw' in position ${toFen()}"
        )
    }

    fun findLegalByUci(uci: String): Move? {
        val parsed = Move.parseUci(uci) ?: return null
        val legal = legalMoves()
        legal.firstOrNull {
            it.from == parsed.from && it.to == parsed.to && it.promotion == parsed.promotion
        }?.let { return it }
        return legal.filter { it.from == parsed.from && it.to == parsed.to }
            .sortedBy { promotionPreference(it.promotion) }
            .firstOrNull()
    }

    fun perft(depth: Int): Long {
        if (depth == 0) return 1L
        val moves = legalMoves()
        if (depth == 1) return moves.size.toLong()
        return moves.sumOf { apply(it).perft(depth - 1) }
    }

    fun toFen(): String {
        val rows = mutableListOf<String>()
        for (rank in 7 downTo 0) {
            var empty = 0
            val row = StringBuilder()
            for (file in 0..7) {
                val piece = pieceAt(squareAt(file, rank))
                if (piece == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        row.append(empty)
                        empty = 0
                    }
                    val letter = piece.type.letter()
                    row.append(if (piece.color == Color.WHITE) letter else letter.lowercaseChar())
                }
            }
            if (empty > 0) row.append(empty)
            rows += row.toString()
        }

        val castling = buildString {
            if ((castlingRights and CASTLING_WHITE_KINGSIDE) != 0) append('K')
            if ((castlingRights and CASTLING_WHITE_QUEENSIDE) != 0) append('Q')
            if ((castlingRights and CASTLING_BLACK_KINGSIDE) != 0) append('k')
            if ((castlingRights and CASTLING_BLACK_QUEENSIDE) != 0) append('q')
        }.ifEmpty { "-" }
        val ep = if (enPassantSquare >= 0) squareName(enPassantSquare) else "-"
        val turnChar = if (turn == Color.WHITE) "w" else "b"
        return "${rows.joinToString("/")} $turnChar $castling $ep $halfmoveClock $fullmoveNumber"
    }

    fun positionKey(): String = toFen().split(' ').take(4).joinToString(" ")

    private fun slidingAttacks(
        square: Int,
        attacker: Color,
        directions: List<Pair<Int, Int>>,
        sliderType: PieceType
    ): Boolean {
        val file = fileOf(square)
        val rank = rankOf(square)
        for ((df, dr) in directions) {
            var nf = file + df
            var nr = rank + dr
            while (nf in 0..7 && nr in 0..7) {
                val piece = pieceAt(squareAt(nf, nr))
                if (piece != null) {
                    if (piece.color == attacker &&
                        (piece.type == sliderType || piece.type == PieceType.QUEEN)
                    ) {
                        return true
                    }
                    break
                }
                nf += df
                nr += dr
            }
        }
        return false
    }

    private fun pseudoMoves(color: Color): List<Move> {
        val moves = mutableListOf<Move>()
        for (from in board.indices) {
            val piece = board[from] ?: continue
            if (piece.color != color) continue
            when (piece.type) {
                PieceType.PAWN -> addPawnMoves(moves, from, piece)
                PieceType.KNIGHT -> addJumpMoves(moves, from, piece, KNIGHT_OFFSETS)
                PieceType.KING -> {
                    addJumpMoves(moves, from, piece, KING_OFFSETS)
                    addCastlingMoves(moves, from, piece)
                }
                PieceType.BISHOP -> addSlidingMoves(moves, from, piece, DIAGONAL_DIRECTIONS)
                PieceType.ROOK -> addSlidingMoves(moves, from, piece, ORTHOGONAL_DIRECTIONS)
                PieceType.QUEEN -> {
                    addSlidingMoves(moves, from, piece, ORTHOGONAL_DIRECTIONS)
                    addSlidingMoves(moves, from, piece, DIAGONAL_DIRECTIONS)
                }
            }
        }
        return moves
    }

    private fun addPawnMoves(moves: MutableList<Move>, from: Int, piece: Piece) {
        val dir = if (piece.color == Color.WHITE) 1 else -1
        val startRank = if (piece.color == Color.WHITE) 1 else 6
        val promotionRank = if (piece.color == Color.WHITE) 7 else 0
        val file = fileOf(from)
        val rank = rankOf(from)

        val oneRank = rank + dir
        if (oneRank in 0..7) {
            val one = squareAt(file, oneRank)
            if (pieceAt(one) == null) {
                addPawnMove(moves, from, one, promotionRank)
                val twoRank = rank + dir * 2
                if (rank == startRank && twoRank in 0..7) {
                    val two = squareAt(file, twoRank)
                    if (pieceAt(two) == null) moves += Move(from, two)
                }
            }
            for (df in intArrayOf(-1, 1)) {
                val cf = file + df
                if (cf !in 0..7) continue
                val target = squareAt(cf, oneRank)
                val targetPiece = pieceAt(target)
                if ((targetPiece != null && targetPiece.color != piece.color) || target == enPassantSquare) {
                    addPawnMove(moves, from, target, promotionRank)
                }
            }
        }
    }

    private fun addPawnMove(moves: MutableList<Move>, from: Int, to: Int, promotionRank: Int) {
        if (rankOf(to) == promotionRank) {
            for (promotion in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
                moves += Move(from, to, promotion)
            }
        } else {
            moves += Move(from, to)
        }
    }

    private fun addJumpMoves(
        moves: MutableList<Move>,
        from: Int,
        piece: Piece,
        offsets: List<Pair<Int, Int>>
    ) {
        val file = fileOf(from)
        val rank = rankOf(from)
        for ((df, dr) in offsets) {
            val tf = file + df
            val tr = rank + dr
            if (tf !in 0..7 || tr !in 0..7) continue
            val to = squareAt(tf, tr)
            val target = pieceAt(to)
            if (target == null || target.color != piece.color) moves += Move(from, to)
        }
    }

    private fun addSlidingMoves(
        moves: MutableList<Move>,
        from: Int,
        piece: Piece,
        directions: List<Pair<Int, Int>>
    ) {
        val file = fileOf(from)
        val rank = rankOf(from)
        for ((df, dr) in directions) {
            var tf = file + df
            var tr = rank + dr
            while (tf in 0..7 && tr in 0..7) {
                val to = squareAt(tf, tr)
                val target = pieceAt(to)
                if (target == null) {
                    moves += Move(from, to)
                } else {
                    if (target.color != piece.color) moves += Move(from, to)
                    break
                }
                tf += df
                tr += dr
            }
        }
    }

    private fun addCastlingMoves(moves: MutableList<Move>, from: Int, piece: Piece) {
        val opponent = piece.color.opposite()
        if (piece.color == Color.WHITE) {
            if (from != squareAt(4, 0)) return
            if ((castlingRights and CASTLING_WHITE_KINGSIDE) != 0 &&
                pieceAt(squareAt(7, 0))?.type == PieceType.ROOK &&
                pieceAt(squareAt(5, 0)) == null &&
                pieceAt(squareAt(6, 0)) == null &&
                !isSquareAttacked(squareAt(4, 0), opponent) &&
                !isSquareAttacked(squareAt(5, 0), opponent) &&
                !isSquareAttacked(squareAt(6, 0), opponent)
            ) {
                moves += Move(from, squareAt(6, 0))
            }
            if ((castlingRights and CASTLING_WHITE_QUEENSIDE) != 0 &&
                pieceAt(squareAt(0, 0))?.type == PieceType.ROOK &&
                pieceAt(squareAt(3, 0)) == null &&
                pieceAt(squareAt(2, 0)) == null &&
                pieceAt(squareAt(1, 0)) == null &&
                !isSquareAttacked(squareAt(4, 0), opponent) &&
                !isSquareAttacked(squareAt(3, 0), opponent) &&
                !isSquareAttacked(squareAt(2, 0), opponent)
            ) {
                moves += Move(from, squareAt(2, 0))
            }
        } else {
            if (from != squareAt(4, 7)) return
            if ((castlingRights and CASTLING_BLACK_KINGSIDE) != 0 &&
                pieceAt(squareAt(7, 7))?.type == PieceType.ROOK &&
                pieceAt(squareAt(5, 7)) == null &&
                pieceAt(squareAt(6, 7)) == null &&
                !isSquareAttacked(squareAt(4, 7), opponent) &&
                !isSquareAttacked(squareAt(5, 7), opponent) &&
                !isSquareAttacked(squareAt(6, 7), opponent)
            ) {
                moves += Move(from, squareAt(6, 7))
            }
            if ((castlingRights and CASTLING_BLACK_QUEENSIDE) != 0 &&
                pieceAt(squareAt(0, 7))?.type == PieceType.ROOK &&
                pieceAt(squareAt(3, 7)) == null &&
                pieceAt(squareAt(2, 7)) == null &&
                pieceAt(squareAt(1, 7)) == null &&
                !isSquareAttacked(squareAt(4, 7), opponent) &&
                !isSquareAttacked(squareAt(3, 7), opponent) &&
                !isSquareAttacked(squareAt(2, 7), opponent)
            ) {
                moves += Move(from, squareAt(2, 7))
            }
        }
    }

    private fun insufficientMaterial(): Boolean {
        val nonKings = board.mapIndexedNotNull { square, piece ->
            if (piece != null && piece.type != PieceType.KING) square to piece else null
        }
        if (nonKings.isEmpty()) return true
        if (nonKings.size == 1 && nonKings.single().second.type in listOf(PieceType.BISHOP, PieceType.KNIGHT)) {
            return true
        }
        if (nonKings.all { it.second.type == PieceType.BISHOP }) {
            val bishopColors = nonKings.map { (square, _) -> (fileOf(square) + rankOf(square)) % 2 }.toSet()
            return bishopColors.size <= 1
        }
        return false
    }

    companion object {
        const val CASTLING_WHITE_KINGSIDE = 1
        const val CASTLING_WHITE_QUEENSIDE = 2
        const val CASTLING_BLACK_KINGSIDE = 4
        const val CASTLING_BLACK_QUEENSIDE = 8

        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun startPosition(): Position = fromFen(START_FEN)

        fun fromFen(fen: String): Position {
            val parts = fen.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            require(parts.isNotEmpty()) { "Empty FEN" }
            val rows = parts[0].split('/')
            require(rows.size == 8) { "FEN board must contain 8 ranks: $fen" }

            val board = MutableList<Piece?>(64) { null }
            for ((rowIndex, row) in rows.withIndex()) {
                val rank = 7 - rowIndex
                var file = 0
                for (ch in row) {
                    if (ch.isDigit()) {
                        file += ch.digitToInt()
                    } else {
                        require(file in 0..7) { "Too many squares in FEN rank: $fen" }
                        val type = when (ch.uppercaseChar()) {
                            'P' -> PieceType.PAWN
                            'N' -> PieceType.KNIGHT
                            'B' -> PieceType.BISHOP
                            'R' -> PieceType.ROOK
                            'Q' -> PieceType.QUEEN
                            'K' -> PieceType.KING
                            else -> error("Unknown FEN piece '$ch' in $fen")
                        }
                        val color = if (ch.isUpperCase()) Color.WHITE else Color.BLACK
                        board[squareAt(file, rank)] = Piece(type, color)
                        file++
                    }
                }
                require(file == 8) { "FEN rank must contain 8 squares: $fen" }
            }

            val turn = if (parts.getOrElse(1) { "w" } == "b") Color.BLACK else Color.WHITE
            val castlingText = parts.getOrElse(2) { "-" }
            var rights = 0
            if ('K' in castlingText) rights = rights or CASTLING_WHITE_KINGSIDE
            if ('Q' in castlingText) rights = rights or CASTLING_WHITE_QUEENSIDE
            if ('k' in castlingText) rights = rights or CASTLING_BLACK_KINGSIDE
            if ('q' in castlingText) rights = rights or CASTLING_BLACK_QUEENSIDE

            val ep = parseSquare(parts.getOrElse(3) { "-" }) ?: -1
            val half = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val full = parts.getOrNull(5)?.toIntOrNull() ?: 1
            return Position(board, turn, rights, ep, half, full)
        }

        private val KNIGHT_OFFSETS = listOf(
            1 to 2, 2 to 1, 2 to -1, 1 to -2,
            -1 to -2, -2 to -1, -2 to 1, -1 to 2
        )
        private val KING_OFFSETS = listOf(
            1 to 0, 1 to 1, 0 to 1, -1 to 1,
            -1 to 0, -1 to -1, 0 to -1, 1 to -1
        )
        private val ORTHOGONAL_DIRECTIONS = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        private val DIAGONAL_DIRECTIONS = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
    }
}

private fun promotionPreference(promotion: PieceType?): Int = when (promotion) {
    PieceType.QUEEN -> 0
    null -> 1
    PieceType.KNIGHT -> 2
    PieceType.BISHOP -> 3
    PieceType.ROOK -> 4
    else -> 5
}
