package studio.chessreview.app.ui

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import studio.chessreview.app.chess.Color
import studio.chessreview.app.chess.GameStatus
import studio.chessreview.app.chess.Move
import studio.chessreview.app.chess.OpeningBook
import studio.chessreview.app.chess.Piece
import studio.chessreview.app.chess.PieceType
import studio.chessreview.app.chess.Position
import studio.chessreview.app.chess.fileOf
import studio.chessreview.app.chess.rankOf
import studio.chessreview.app.chess.squareAt
import studio.chessreview.app.chess.squareName

/**
 * Coach copy for the Game Review bubble.
 *
 * The classification caption above the bubble already tells the user the
 * label ("Book Move", "Miss", "Blunder", ...), so the coach should not just
 * repeat it. These helpers turn the move itself, Stockfish's preferred
 * alternative, the opponent's best reply and the evaluation swing into a
 * short, concrete explanation that stays well inside the bubble budget.
 */
object CoachText {

    fun headline(
        game: LoadedGame,
        analyses: Map<Int, PositionAnalysis>,
        moveLabels: Map<Int, MoveLabel>,
        ply: Int
    ): String {
        if (ply <= 0) return "Starting position"
        val index = ply - 1
        val san = game.sans.getOrNull(index) ?: return "Move $ply"
        val labelObj = moveLabels[index]
        val before = game.positions.getOrNull(index) ?: return "$san played"
        val after = game.positions.getOrNull(ply) ?: before
        val beforeAnalysis = analyses[index]
        val afterAnalysis = analyses[ply]
        val mover = before.turn
        val opponent = mover.opposite()

        // Headline shape follows the reference Game Review screens
        // ("e4 is a book move", "Nc6 is best", "b4 is a mistake"); the
        // body underneath carries the specific explanation.
        return when (labelObj?.label) {
            "Book" -> "$san is a book move"
            "Brilliant" -> if (san.contains('#')) "$san is checkmate!!" else "$san is brilliant!!"
            "Great" -> "$san is a great move"
            "Tricky" -> "$san is tricky"
            "Best" -> if (after.status() == GameStatus.CHECKMATE) "$san is checkmate" else "$san is best"
            "Excellent" -> "$san is excellent"
            "Good" -> "$san is good"
            "Inaccuracy" -> "$san is an inaccuracy"
            "Mistake" -> "$san is a mistake"
            "Miss" -> "$san is a miss"
            "Blunder" -> when {
                hasMateFor(afterAnalysis, opponent) -> "$san walks into mate"
                else -> "$san is a blunder"
            }
            else -> "$san played"
        }
    }

    fun body(
        game: LoadedGame,
        analyses: Map<Int, PositionAnalysis>,
        moveLabels: Map<Int, MoveLabel>,
        ply: Int,
        userColor: Color? = null
    ): String {
        if (ply <= 0) {
            val start = analyses[0]
            val startEval = evalText(start)
            val bestSan = start?.bestSan?.takeIf { it.isNotBlank() }
            return when {
                start == null ->
                    "No scan yet — tap Analyze game and I'll point out the book moves, turning points and blunders."
                !bestSan.isNullOrBlank() && startEval.isNotBlank() ->
                    "Stockfish evaluates the start at $startEval and begins with $bestSan. Press Next and I'll flag the moments that matter."
                startEval.isNotBlank() ->
                    "Stockfish evaluates the start at $startEval. Press Next to walk through the game."
                else ->
                    "Press Next to walk through the game — I'll flag the book moves, turning points and blunders."
            }
        }

        val index = ply - 1
        val san = game.sans.getOrNull(index).orEmpty()
        val before = game.positions.getOrNull(index)
            ?: return "Not analysed yet. Open Explain and tap Analyze game."
        val after = game.positions.getOrNull(ply) ?: before
        val move = game.moves.getOrNull(index)
            ?: return "Not analysed yet. Open Explain and tap Analyze game."
        val labelObj = moveLabels[index]
        val label = labelObj?.label
        val beforeAnalysis = analyses[index]
        val afterAnalysis = analyses[ply]
        val mover = before.turn
        val opponent = mover.opposite()
        val (bestMove, bestSan) = resolveBestMove(before, beforeAnalysis)
        val (playedSentence, playedKind) = playedPovSentence(game, ply, before, move, san, userColor)

        val baseText = when (label) {
            "Book" -> {
                val history = game.sans.take(ply)
                val parts = mutableListOf(playedSentence)
                val commentary = OpeningBook.commentary(history)
                val generic = commentary?.endsWith("a well-known opening move.") == true
                if (!commentary.isNullOrBlank() && !generic) {
                    parts += commentary
                } else {
                    OpeningBook.identify(history)?.let { identification ->
                        parts += "This is the ${identification.name} (${identification.eco})."
                    }
                }
                if (OpeningBook.isLastBookMove(history)) {
                    parts += "The book stops here, so the next moves are about plans rather than recall."
                }
                parts.joinToString(" ")
            }

            "Brilliant" -> {
                val parts = mutableListOf(playedSentence)
                if (after.status() == GameStatus.CHECKMATE) {
                    parts += "It is checkmate, so the calculation is complete."
                } else if (captureOfferExists(after, move)) {
                    val offered = after.pieceAt(move.to)
                    val offeredName = offered?.let { pieceName(it.type) } ?: "piece"
                    parts += "It offers the $offeredName on ${squareName(move.to)}, and Stockfish judges the compensation enough."
                } else {
                    parts += "Stockfish ranks it first, and the position holds up against the forcing replies."
                }
                continuationText(beforeAnalysis)?.let { parts += "Play continues $it." }
                parts.joinToString(" ")
            }

            "Great" -> {
                val parts = mutableListOf(playedSentence)
                val gap = greatGapPoints(beforeAnalysis, mover)
                if (gap != null && gap >= 3) {
                    parts += "The runner-up drops about $gap points of expected score, so this really is the move that matters."
                } else {
                    parts += "Stockfish's alternatives fall away quickly, so this is the move that matters."
                }
                continuationText(beforeAnalysis)?.let { parts += "Play continues $it." }
                parts.joinToString(" ")
            }

            "Tricky" -> {
                val parts = mutableListOf(playedSentence)
                val fork = forkInfo(before, move)
                when {
                    fork != null -> parts += "It creates a fork problem that is hard to solve over the board."
                    captureOfferExists(after, move) ->
                        parts += "It offers material and creates problems that are hard to face over the board."
                    bestSan != null && bestSan != san ->
                        parts += "Stockfish preferred $bestSan, but this makes the position much harder to play against."
                    else ->
                        parts += "It makes the position hard to play against, even though the evaluation barely changes."
                }
                parts.joinToString(" ")
            }

            "Best" -> {
                val parts = mutableListOf(playedSentence)
                when {
                    after.status() == GameStatus.CHECKMATE -> parts += "That is checkmate."
                    // Equal trades, recaptures, check escapes and forks
                    // read completely on their own, exactly as in the
                    // reference coach ("You exchange pieces of equal
                    // value.", "You recaptured the pawn.", "You step your
                    // king away from the checking queen.").
                    playedKind == PlayedKind.EQUAL || playedKind == PlayedKind.RECAPTURE ||
                        playedKind == PlayedKind.CHECK_ESCAPE || playedKind == PlayedKind.FORK -> Unit
                    // A purely spatial best move (the a5 push in the
                    // reference game) gets plain praise instead of a
                    // forced continuation line.
                    playedKind == PlayedKind.FLANK && userColor != null -> {
                        parts += if (mover == userColor) {
                            "Good job! That's what I would have played too."
                        } else {
                            "Your opponent finds the best move."
                        }
                    }
                    else -> {
                        val continuation = continuationText(beforeAnalysis)
                        if (!continuation.isNullOrBlank()) {
                            parts += "Play continues $continuation."
                        } else {
                            parts += "Stockfish's main line starts exactly here."
                        }
                    }
                }
                parts.joinToString(" ")
            }

            "Excellent", "Good" -> {
                val parts = mutableListOf(playedSentence)
                val cpLoss = labelObj?.cpLoss ?: 0
                when {
                    label == "Good" && bestSan != null && bestSan != san && cpLoss > 0 &&
                        cpLoss < 10_000 && userColor != null ->
                        // Reference shape ("That's not a mistake, but they
                        // did not find the best move here.") with the
                        // concrete alternative and price attached.
                        parts += if (mover == userColor) {
                            "That's not a mistake, but $bestSan was stronger — it only gains about ${pawnsText(cpLoss)} pawns."
                        } else {
                            "That's not a mistake, but they did not find the best move ($bestSan was worth about ${pawnsText(cpLoss)} more)."
                        }
                    bestSan != null && bestSan != san && cpLoss > 0 && cpLoss < 10_000 ->
                        parts += "Stockfish preferred $bestSan, but that costs only about ${pawnsText(cpLoss)} pawns."
                    bestSan != null && bestSan != san ->
                        parts += "Stockfish is equally happy with $bestSan."
                    else ->
                        parts += "The evaluation barely moves."
                }
                if (label == "Good") {
                    opponentReplyText(after, afterAnalysis)?.let { parts += it }
                }
                parts.joinToString(" ")
            }

            "Inaccuracy", "Mistake", "Miss", "Blunder" -> {
                val parts = mutableListOf<String>()
                // Tactical fork sentences, as in the reference review
                // ("You permitted the opponent to win material through an
                // eventual fork. You had an opportunity to win a pawn
                // through an eventual fork."): the opponent's best reply
                // forks, and/or the engine move that was missed forks.
                val forkSentences = if (label == "Mistake" || label == "Miss" || label == "Blunder") {
                    val missedFork = bestMove?.let { move -> forkInfo(before, move) }
                    val opponentBest = resolveBestMove(after, afterAnalysis).first
                    val permittedFork = opponentBest?.let { move -> forkInfo(after, move) }
                    val sentences = mutableListOf<String>()
                    if (permittedFork != null) {
                        sentences += when {
                            userColor == null ->
                                "${sideName(mover)} permitted ${sideName(opponent).lowercase()} " +
                                    "to win ${permittedFork.wonText} through an eventual fork."
                            mover == userColor ->
                                "You permitted the opponent to win ${permittedFork.wonText} " +
                                    "through an eventual fork."
                            else ->
                                "Your opponent permitted you to win ${permittedFork.wonText} " +
                                    "through an eventual fork."
                        }
                    }
                    if (missedFork != null) {
                        sentences += when {
                            userColor == null ->
                                "${sideName(mover)} had an opportunity to win ${missedFork.wonText} " +
                                    "through an eventual fork."
                            mover == userColor ->
                                "You had an opportunity to win ${missedFork.wonText} " +
                                    "through an eventual fork."
                            else ->
                                "Your opponent had an opportunity to win ${missedFork.wonText} " +
                                    "through an eventual fork."
                        }
                    }
                    sentences
                } else {
                    emptyList()
                }
                if (forkSentences.isNotEmpty()) {
                    parts += forkSentences
                    parts.joinToString(" ")
                } else {
                val missedMate = hasMateFor(beforeAnalysis, mover) &&
                    !hasMateFor(afterAnalysis, mover) &&
                    !hasMateFor(afterAnalysis, opponent)
                val bestPrefix = if (userColor != null && mover != userColor) {
                    "Their best option was"
                } else {
                    "Better was"
                }
                val bestText = when {
                    label == "Miss" && missedMate ->
                        "Stockfish had mate with ${bestSan ?: "the engine move"}, and $san lets it slip."
                    label == "Miss" && bestMove != null && bestSan != null ->
                        "The chance was $bestSan: it ${moveVerbPhrase(before, bestMove, bestSan)}."
                    label == "Miss" && bestSan != null ->
                        "The chance was $bestSan."
                    label == "Miss" ->
                        "A forcing tactic was available, but $san does not use it."
                    bestMove != null && bestSan != null && bestSan != san ->
                        "$bestPrefix $bestSan: it ${moveVerbPhrase(before, bestMove, bestSan)}."
                    bestSan != null && bestSan != san ->
                        "$bestPrefix $bestSan."
                    else -> null
                }
                if (bestText != null) parts += bestText else parts += playedSentence

                val hanging = if (label == "Mistake" || label == "Miss" || label == "Blunder") {
                    hangingCaptureText(after, move)
                } else {
                    null
                }
                val punishment = hanging ?: if (label != "Miss") {
                    opponentReplyText(after, afterAnalysis)
                } else {
                    null
                }
                // Reference shape for a material-losing mistake ("You are
                // losing material this way."): when no single hanging
                // capture explains the loss and the engine price is real,
                // say so plainly instead of narrating a reply.
                val losingMaterial = (label == "Mistake" || label == "Blunder") &&
                    hanging == null && (labelObj?.cpLoss ?: 0) >= 90 && userColor != null
                if (losingMaterial) {
                    parts += if (mover == userColor) {
                        "You are losing material this way."
                    } else {
                        "Your opponent is losing material this way."
                    }
                } else {
                    if (punishment != null) parts += punishment
                    parts += costText(labelObj, beforeAnalysis, afterAnalysis, mover)
                }
                parts.joinToString(" ")
                }
            }

            else -> {
                val parts = mutableListOf<String>()
                if (bestMove != null && bestSan != null) {
                    parts += "Not judged yet. Stockfish's candidate is $bestSan: it ${moveVerbPhrase(before, bestMove, bestSan)}."
                } else if (bestSan != null) {
                    parts += "Not judged yet. Stockfish's candidate is $bestSan."
                } else {
                    parts += "Not analysed yet. Open Explain and tap Analyze game."
                }
                parts.joinToString(" ")
            }
        }
        val note = positionNoteSentence(after, mover, ply)
        return if (note.isNotBlank()) "$baseText $note" else baseText
    }

    /**
     * One extra sentence of position-level guidance (development, king
     * safety, material handling) appended to the per-move explanation.
     * Derived purely from the board — it never invents engine claims.
     */
    private fun positionNoteSentence(after: Position, mover: Color, ply: Int): String {
        if (after.status() == GameStatus.CHECKMATE) return ""
        val opponent = mover.opposite()

        fun materialOf(color: Color): Int = after.board.filterNotNull()
            .filter { it.color == color }
            .sumOf { pieceValue(it.type) }

        fun kingSquareOf(color: Color): Int? = after.board.withIndex().indexOfFirst { (_, piece) ->
            piece != null && piece.type == PieceType.KING && piece.color == color
        }.takeIf { it >= 0 }

        fun developedCount(color: Color): Int {
            val homeRank = if (color == Color.WHITE) 0 else 7
            val homeSquares = listOf(1, 6, 2, 5).map { squareAt(it, homeRank) }.toSet()
            return after.board.withIndex().count { (square, piece) ->
                piece != null && piece.color == color &&
                    (piece.type == PieceType.KNIGHT || piece.type == PieceType.BISHOP) &&
                    square !in homeSquares
            }
        }

        val moverKing = kingSquareOf(mover)
        val opponentKing = kingSquareOf(opponent)
        val moverCastled = moverKing != null && (fileOf(moverKing) == 6 || fileOf(moverKing) == 2)
        val opponentKingCentral = opponentKing != null && fileOf(opponentKing) == 4
        val moverKingCentral = moverKing != null && fileOf(moverKing) == 4
        val moverDev = developedCount(mover)
        val opponentDev = developedCount(opponent)
        val materialLead = materialOf(mover) - materialOf(opponent)
        val queensLeft = after.board.any { it?.type == PieceType.QUEEN }

        return when {
            materialLead >= 300 && !queensLeft ->
                "With the material edge and queens off the board, trading pieces into a clean endgame is the simplest way to convert."
            ply in 13..32 && moverCastled && opponentKingCentral ->
                "${sideName(mover)} is castled while ${sideName(opponent).lowercase()} still has the king in the center — forcing play against that king comes first."
            ply >= 17 && moverKingCentral && opponentDev > moverDev ->
                "The king is still in the center with development behind — making it safe comes before any central ambitions."
            ply <= 24 && moverDev - opponentDev >= 2 ->
                "${sideName(mover)} is well ahead in development, so opening the position while the lead lasts is natural."
            else -> ""
        }
    }

    private fun sideName(color: Color): String = if (color == Color.WHITE) "White" else "Black"

    private fun pieceName(type: PieceType): String = when (type) {
        PieceType.PAWN -> "pawn"
        PieceType.KNIGHT -> "knight"
        PieceType.BISHOP -> "bishop"
        PieceType.ROOK -> "rook"
        PieceType.QUEEN -> "queen"
        PieceType.KING -> "king"
    }

    private fun pieceValue(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 100
        PieceType.KNIGHT -> 300
        PieceType.BISHOP -> 315
        PieceType.ROOK -> 500
        PieceType.QUEEN -> 900
        PieceType.KING -> 10_000
    }

    private fun capturedPiece(position: Position, move: Move): Piece? {
        val moving = position.pieceAt(move.from) ?: return null
        val target = position.pieceAt(move.to)
        if (target != null && target.color != position.turn) return target
        if (
            moving.type == PieceType.PAWN &&
            move.to == position.enPassantSquare &&
            fileOf(move.from) != fileOf(move.to)
        ) {
            return position.pieceAt(squareAt(fileOf(move.to), rankOf(move.from)))
        }
        return null
    }

    private fun isCastle(position: Position, move: Move): Boolean {
        val moving = position.pieceAt(move.from) ?: return false
        return moving.type == PieceType.KING && abs(fileOf(move.to) - fileOf(move.from)) == 2
    }

    /**
     * Verb phrase describing what a move does, without the SAN subject:
     * "takes the bishop on c7, and gives check". Falls back to a plain
     * from-to description when nothing more specific is true.
     */
    private fun moveVerbPhrase(position: Position, move: Move, san: String): String {
        val moving = position.pieceAt(move.from) ?: return "is the move to consider"
        val captured = capturedPiece(position, move)
        val parts = mutableListOf<String>()

        if (isCastle(position, move)) {
            val side = if (fileOf(move.to) == 6) "short" else "long"
            parts += "castles $side and tucks the king away"
        } else {
            if (captured != null) {
                parts += "takes the ${pieceName(captured.type)} on ${squareName(move.to)}"
            }
            if (move.promotion != null) {
                parts += "promotes to a ${pieceName(move.promotion)}"
            }
            val homeRank = if (moving.color == Color.WHITE) 0 else 7
            if (
                captured == null &&
                (moving.type == PieceType.KNIGHT || moving.type == PieceType.BISHOP) &&
                rankOf(move.from) == homeRank
            ) {
                // Reference phrasing for development that steers at the
                // centre: "develops a knight and attacks the center".
                val attacksCentre = when (moving.type) {
                    PieceType.KNIGHT -> squareAt(fileOf(move.to), rankOf(move.to)) in knightCentreAttackers
                    PieceType.BISHOP -> fileOf(move.to) in 2..5 && rankOf(move.to) in 2..4
                    else -> false
                }
                parts += if (attacksCentre) {
                    "develops a ${pieceName(moving.type)} and attacks the center"
                } else {
                    "develops the ${pieceName(moving.type)}"
                }
            }
            val centreSquares = setOf(
                squareAt(3, 3), squareAt(4, 3), squareAt(3, 4), squareAt(4, 4)
            )
            if (captured == null && move.to in centreSquares) {
                parts += "claims a central square"
            }
            if (moving.type == PieceType.KING && position.isInCheck(moving.color)) {
                // Reference wording for the king stepping out of check:
                // "You step your king away from the checking queen."
                parts += "steps the king away from the checking ${checkingPieceName(position, moving.color)}"
            } else if (
                moving.type == PieceType.KING &&
                (fileOf(move.to) == 2 || fileOf(move.to) == 6)
            ) {
                parts += "steers the king toward safety"
            }
            val movesTowardHome = if (moving.color == Color.WHITE) {
                rankOf(move.to) < rankOf(move.from)
            } else {
                rankOf(move.to) > rankOf(move.from)
            }
            if (
                captured == null &&
                movesTowardHome &&
                moving.type != PieceType.PAWN &&
                moving.type != PieceType.KING &&
                parts.none { it.startsWith("develops") }
            ) {
                parts += "retreats the ${pieceName(moving.type)}"
            }
        }

        if (san.contains('#')) {
            parts += "delivers checkmate"
        } else if (san.contains('+')) {
            parts += "gives check"
        }
        if (parts.isEmpty()) {
            parts += "moves the ${pieceName(moving.type)} from ${squareName(move.from)} to ${squareName(move.to)}"
        }
        return parts.joinToString(", and ")
    }

    private fun moveSentence(position: Position, move: Move, san: String): String =
        "$san ${moveVerbPhrase(position, move, san)}."

    private enum class PlayedKind {
        RESTRICT, SETUP, DEVELOP, EQUAL, RECAPTURE, CENTRE, FLANK, CHECK_ESCAPE, FORK, GENERIC
    }

    /** Squares from which a knight attacks at least one central square. */
    private val knightCentreAttackers: Set<Int> = setOf(
        squareAt(1, 1), squareAt(2, 1), squareAt(4, 1), squareAt(5, 1),
        squareAt(1, 2), squareAt(2, 2), squareAt(4, 2), squareAt(5, 2), squareAt(6, 2),
        squareAt(1, 5), squareAt(2, 5), squareAt(4, 5), squareAt(5, 5), squareAt(6, 5),
        squareAt(1, 6), squareAt(2, 6), squareAt(4, 6), squareAt(5, 6)
    )

    /**
     * POV-aware version of [moveSentence] built from the reference coach
     * patterns: bringing a piece into play, restricting a knight with a
     * pawn, an opening setup taking shape, equal exchanges, recaptures,
     * claiming the centre and gaining wing space. Falls back to the
     * plain verb phrase when none of those patterns fit.
     */
    private fun playedPovSentence(
        game: LoadedGame,
        ply: Int,
        before: Position,
        move: Move,
        san: String,
        userColor: Color?
    ): Pair<String, PlayedKind> {
        val moving = before.pieceAt(move.from) ?: return moveSentence(before, move, san) to PlayedKind.GENERIC
        val captured = capturedPiece(before, move)
        val mover = before.turn
        val userIsMover = userColor != null && mover == userColor
        val userKnown = userColor != null

        fun subject(you: String, opponent: String, neutral: String): String = when {
            !userKnown -> neutral
            userIsMover -> you
            else -> opponent
        }

        // Restrict: a quiet pawn step in the opening that cramps an
        // enemy minor piece on the same/adjacent file (the c3 pattern).
        if (moving.type == PieceType.PAWN && captured == null && ply <= 14) {
            val forward = if (mover == Color.WHITE) {
                rankOf(move.to) == rankOf(move.from) + 1
            } else {
                rankOf(move.to) == rankOf(move.from) - 1
            }
            if (forward && fileOf(move.from) == fileOf(move.to)) {
                val target = before.board.withIndex().firstNotNullOfOrNull { (square, piece) ->
                    if (
                        piece != null && piece.color != mover &&
                        (piece.type == PieceType.KNIGHT || piece.type == PieceType.BISHOP) &&
                        abs(fileOf(square) - fileOf(move.to)) <= 1 &&
                        abs(rankOf(square) - rankOf(move.to)) in 2..3
                    ) {
                        piece
                    } else {
                        null
                    }
                }
                if (target != null) {
                    val targetName = if (userKnown && !userIsMover) {
                        "your ${pieceName(target.type)}"
                    } else {
                        "the enemy ${pieceName(target.type)}"
                    }
                    return subject(
                        you = "You use a pawn to restrict $targetName.",
                        opponent = "Your opponent uses a pawn to restrict $targetName.",
                        neutral = "${sideName(mover)} uses a pawn to restrict the ${pieceName(target.type)}."
                    ) to PlayedKind.RESTRICT
                }
            }
        }

        // Setup: a minor piece settling on the edge in the opening
        // (the Ba6 pattern) rather than a thrust into the centre.
        val destFile = fileOf(move.to)
        if (
            captured == null && ply <= 14 &&
            (moving.type == PieceType.BISHOP || moving.type == PieceType.KNIGHT) &&
            (destFile <= 1 || destFile >= 6)
        ) {
            return subject(
                you = "Your opening setup is taking shape nicely.",
                opponent = "Your opponent's opening setup is taking shape nicely.",
                neutral = "${sideName(mover)}'s opening setup is taking shape nicely."
            ) to PlayedKind.SETUP
        }

        // Develop: a minor piece leaving its home rank quietly
        // (the reference "bringing your knight into play" pattern).
        val homeRank = if (mover == Color.WHITE) 0 else 7
        if (
            captured == null &&
            (moving.type == PieceType.KNIGHT || moving.type == PieceType.BISHOP) &&
            rankOf(move.from) == homeRank
        ) {
            val piece = pieceName(moving.type)
            return subject(
                you = "You are bringing your $piece into play, eyeing the central squares.",
                opponent = "Your opponent brings a $piece into play, eyeing the central squares.",
                neutral = "${sideName(mover)} brings the $piece into play, eyeing the central squares."
            ) to PlayedKind.DEVELOP
        }

        // Recapture: taking back on the very square the opponent has
        // just captured on (captures the piece that just moved there).
        if (captured != null && ply >= 3) {
            val prevIndex = ply - 2
            val prevMove = game.moves.getOrNull(prevIndex)
            val prevBefore = game.positions.getOrNull(prevIndex)
            if (prevMove != null && prevBefore != null && prevMove.to == move.to) {
                val prevCaptured = capturedPiece(prevBefore, prevMove)
                if (prevCaptured != null) {
                    val piece = pieceName(captured.type)
                    return subject(
                        you = "You recaptured the $piece.",
                        opponent = "Your opponent recaptured the $piece.",
                        neutral = "${sideName(mover)} recaptured the $piece."
                    ) to PlayedKind.RECAPTURE
                }
            }
        }

        // Equal exchange: a capture trading pieces of the same value.
        if (captured != null && pieceValue(captured.type) == pieceValue(moving.type)) {
            return subject(
                you = "You exchange pieces of equal value.",
                opponent = "Your opponent exchanges pieces of equal value.",
                neutral = "${sideName(mover)} exchanges pieces of equal value."
            ) to PlayedKind.EQUAL
        }

        // Check escape: the king was in check and steps away from the
        // checking piece (the reference "Kg7 is best" pattern).
        if (moving.type == PieceType.KING && before.isInCheck(mover)) {
            val checking = checkingPieceName(before, mover)
            return subject(
                you = "You step your king away from the checking $checking.",
                opponent = "Your opponent steps the king away from the checking $checking.",
                neutral = "${sideName(mover)} steps the king away from the checking $checking."
            ) to PlayedKind.CHECK_ESCAPE
        }

        // Fork: the moved piece now attacks two valuable enemy pieces
        // (or the king plus a piece), e.g. Nc7+ forking Ke8 and Ra8.
        val fork = forkInfo(before, move)
        if (fork != null) {
            val targetsText = fork.targetNames.joinForkNames()
            return subject(
                you = "You fork $targetsText with your ${pieceName(moving.type)}.",
                opponent = "Your opponent forks $targetsText with a ${pieceName(moving.type)}.",
                neutral = "${sideName(mover)} forks $targetsText with the ${pieceName(moving.type)}."
            ) to PlayedKind.FORK
        }

        // Pawn claims the centre, or gains space on the wing.
        if (moving.type == PieceType.PAWN && captured == null) {
            val destRank = rankOf(move.to)
            if (destFile in 2..5 && destRank in 3..4) {
                return subject(
                    you = "You claim the center with your pawn.",
                    opponent = "Your opponent claims the center with a pawn.",
                    neutral = "${sideName(mover)} claims the center with a pawn."
                ) to PlayedKind.CENTRE
            }
            if (destFile <= 1 || destFile >= 6) {
                return subject(
                    you = "You gain a little space on the wing.",
                    opponent = "Your opponent gains a little space on the wing.",
                    neutral = "${sideName(mover)} gains a little space on the wing."
                ) to PlayedKind.FLANK
            }
        }

        return moveSentence(before, move, san) to PlayedKind.GENERIC
    }

    private fun resolveBestMove(position: Position, analysis: PositionAnalysis?): Pair<Move?, String?> {
        val san = analysis?.bestSan?.takeIf { it.isNotBlank() }
        val uci = analysis?.bestMove?.takeIf { it.isNotBlank() } ?: return null to san
        val move = position.findLegalByUci(uci) ?: return null to san
        val resolvedSan = san ?: runCatching { position.toSan(move) }.getOrNull()
        return move to resolvedSan
    }

    private fun continuationText(analysis: PositionAnalysis?): String? =
        analysis?.pvSan?.drop(1)?.take(3)
            ?.takeIf { it.isNotEmpty() }
            ?.joinToString(" ")

    private fun evalText(analysis: PositionAnalysis?): String = when {
        analysis == null -> ""
        analysis.mateWhite != null && analysis.mateWhite != 0 ->
            if (analysis.mateWhite > 0) "M${analysis.mateWhite}" else "-M${-analysis.mateWhite}"
        analysis.evalWhiteCp != null ->
            String.format(Locale.US, "%+.2f", analysis.evalWhiteCp / 100.0)
        else -> ""
    }

    private fun pawnsText(cpLoss: Int): String =
        String.format(Locale.US, "%.1f", cpLoss.coerceAtMost(10_000) / 100.0)

    private fun hasMateFor(analysis: PositionAnalysis?, color: Color): Boolean {
        val mate = analysis?.mateWhite ?: return false
        return mate != 0 && ((mate > 0) == (color == Color.WHITE))
    }

    private fun expectedWhite(cpWhite: Int?): Double {
        if (cpWhite == null) return 0.5
        val cp = cpWhite.coerceIn(-1800, 1800).toDouble()
        return 1.0 / (1.0 + Math.pow(10.0, -cp / 400.0))
    }

    private fun moverExpected(cpWhite: Int?, mover: Color): Double {
        val white = expectedWhite(cpWhite)
        return if (mover == Color.WHITE) white else 1.0 - white
    }

    private fun greatGapPoints(analysis: PositionAnalysis?, mover: Color): Int? {
        val secondCp = analysis?.secondEvalWhiteCp ?: return null
        if (analysis.mateWhite != null || analysis.secondMateWhite != null) return null
        val gap = (moverExpected(analysis.evalWhiteCp, mover) - moverExpected(secondCp, mover)) * 100.0
        return if (gap >= 0) gap.roundToInt() else 0
    }

    /** "the king" / "the rook and the king" / "the queen, the rook and the pawn". */
    private fun List<String>.joinForkNames(): String = when (size) {
        0 -> ""
        1 -> this[0]
        2 -> "${this[0]} and ${this[1]}"
        else -> dropLast(1).joinToString(", ") + " and ${this[lastIndex]}"
    }

    private data class ForkInfo(val targetNames: List<String>, val wonText: String)

    /**
     * If [move] in [position] leaves the moved piece forking enemy
     * pieces — attacking two of them at once (a royal fork counts the
     * king as one target; a pawn forks both of its two attacked
     * squares) — returns the forked target names (most valuable first)
     * and what the fork wins ("material" when even the cheapest forked
     * piece is a minor piece or better, otherwise "a pawn").
     */
    private fun forkInfo(position: Position, move: Move): ForkInfo? {
        val moving = position.pieceAt(move.from) ?: return null
        if (moving.type == PieceType.KING) return null
        val after = runCatching { position.apply(move) }.getOrNull() ?: return null
        val targets = pieceAttackSquares(after, move.to)
            .mapNotNull { square ->
                after.pieceAt(square)
                    ?.takeIf { it.color != moving.color }
                    ?.let { square to it }
            }
        if (targets.size < 2) return null
        val nonKing = targets.filter { it.second.type != PieceType.KING }
        if (nonKing.isEmpty()) return null
        val hasKing = targets.any { it.second.type == PieceType.KING }
        val valuableCount = nonKing.count { pieceValue(it.second.type) >= 300 }
        val isFork = when {
            moving.type == PieceType.PAWN -> true
            hasKing -> true
            valuableCount >= 2 -> true
            else -> false
        }
        if (!isFork) return null
        val minNonKingValue = nonKing.minOf { pieceValue(it.second.type) }
        val wonText = if (minNonKingValue >= 300) "material" else "a pawn"
        val names = targets
            .sortedByDescending { pieceValue(it.second.type) }
            .map { (_, piece) ->
                if (piece.type == PieceType.KING) "the king" else "the ${pieceName(piece.type)}"
            }
        return ForkInfo(names, wonText)
    }

    /** Name of the enemy piece giving check to [color]'s king, e.g. "queen". */
    private fun checkingPieceName(position: Position, color: Color): String {
        val kingSquare = position.board.indexOfFirst { piece ->
            piece?.type == PieceType.KING && piece.color == color
        }
        if (kingSquare < 0) return "piece"
        return position.board.withIndex().firstNotNullOfOrNull { (square, piece) ->
            if (
                piece != null && piece.color != color &&
                pieceAttackSquares(position, square).contains(kingSquare)
            ) {
                pieceName(piece.type)
            } else {
                null
            }
        } ?: "piece"
    }

    private fun captureOfferExists(after: Position, playedMove: Move): Boolean {
        val moved = after.pieceAt(playedMove.to) ?: return false
        if (pieceValue(moved.type) < 300) return false
        return after.legalMoves().any { reply ->
            reply.to == playedMove.to && capturedPiece(after, reply) != null
        }
    }

    private fun hangingCaptureText(after: Position, playedMove: Move): String? {
        if (after.status() != GameStatus.ONGOING) return null
        val moved = after.pieceAt(playedMove.to) ?: return null
        if (pieceValue(moved.type) < 300) return null
        val replies = after.legalMoves().filter { reply ->
            reply.to == playedMove.to && capturedPiece(after, reply) != null
        }
        if (replies.isEmpty()) return null
        val reply = replies.minByOrNull { candidate ->
            pieceValue(after.pieceAt(candidate.from)?.type ?: PieceType.PAWN)
        } ?: return null
        val capturing = after.pieceAt(reply.from)
        val replySan = runCatching { after.toSan(reply) }.getOrNull().orEmpty()
        return if (replySan.isNotBlank()) {
            "It allows ${sideName(after.turn)} to play $replySan and take the ${pieceName(moved.type)} on ${squareName(playedMove.to)}."
        } else {
            val withText = capturing?.let { " with the ${pieceName(it.type)}" } ?: ""
            "It leaves the ${pieceName(moved.type)} en prise on ${squareName(playedMove.to)}$withText."
        }
    }

    private fun opponentReplyText(after: Position, analysis: PositionAnalysis?): String? {
        if (after.status() != GameStatus.ONGOING) return null
        val bestSan = analysis?.bestSan?.takeIf { it.isNotBlank() } ?: return null
        return "Now $bestSan is ${sideName(after.turn)}'s strongest reply."
    }

    private fun costText(
        label: MoveLabel?,
        before: PositionAnalysis?,
        after: PositionAnalysis?,
        mover: Color
    ): String {
        val opponent = mover.opposite()
        return when {
            hasMateFor(after, opponent) ->
                "The evaluation swings to a forced mate for ${sideName(opponent)}."
            hasMateFor(before, mover) && !hasMateFor(after, mover) ->
                "The forced mate is gone."
            label == null -> "The evaluation drops."
            label.cpLoss >= 10_000 -> "That is a mate swing."
            label.cpLoss > 0 -> "It costs about ${pawnsText(label.cpLoss)} pawns."
            else -> "The evaluation barely changes."
        }
    }
}
