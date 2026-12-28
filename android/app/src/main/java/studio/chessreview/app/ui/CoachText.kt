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

        return when (labelObj?.label) {
            "Book" -> {
                val history = game.sans.take(ply)
                val identification = OpeningBook.identify(history)
                val last = OpeningBook.isLastBookMove(history)
                when {
                    last && identification != null -> "Book ends with $san — ${identification.name}"
                    last -> "$san is the last book move"
                    identification != null -> "${identification.name}: $san"
                    else -> "$san is book theory"
                }
            }
            "Brilliant" -> if (san.contains('#')) "$san is checkmate!!" else "$san!! Bold, and engine-approved"
            "Great" -> {
                val gap = greatGapPoints(beforeAnalysis, mover)
                if (gap != null && gap >= 8) "Only $san preserves the result" else "$san stands out"
            }
            "Best" -> if (after.status() == GameStatus.CHECKMATE) {
                "$san ends the game"
            } else {
                "$san is the engine's choice"
            }
            "Excellent" -> "$san keeps ${sideName(mover)} on track"
            "Good" -> "Solid enough: $san"
            "Inaccuracy" -> "A small detour: $san"
            "Mistake" -> "That lets ${sideName(opponent)} in: $san"
            "Miss" -> {
                val bestSan = beforeAnalysis?.bestSan?.takeIf { it.isNotBlank() }
                if (bestSan != null) "There was $bestSan" else "$san misses the chance"
            }
            "Blunder" -> when {
                hasMateFor(afterAnalysis, opponent) -> "$san walks into mate"
                (labelObj?.cpLoss ?: 0) >= 10_000 -> "That throws it away: $san"
                else -> "A costly slip: $san"
            }
            else -> "$san played"
        }
    }

    fun body(
        game: LoadedGame,
        analyses: Map<Int, PositionAnalysis>,
        moveLabels: Map<Int, MoveLabel>,
        ply: Int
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
        val playedSentence = moveSentence(before, move, san)

        return when (label) {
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

            "Best" -> {
                val parts = mutableListOf(playedSentence)
                if (after.status() == GameStatus.CHECKMATE) {
                    parts += "That is checkmate."
                } else {
                    val continuation = continuationText(beforeAnalysis)
                    if (!continuation.isNullOrBlank()) {
                        parts += "Play continues $continuation."
                    } else {
                        parts += "Stockfish's main line starts exactly here."
                    }
                }
                parts.joinToString(" ")
            }

            "Excellent", "Good" -> {
                val parts = mutableListOf(playedSentence)
                val cpLoss = labelObj?.cpLoss ?: 0
                when {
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
                val missedMate = hasMateFor(beforeAnalysis, mover) &&
                    !hasMateFor(afterAnalysis, mover) &&
                    !hasMateFor(afterAnalysis, opponent)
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
                        "Better was $bestSan: it ${moveVerbPhrase(before, bestMove, bestSan)}."
                    bestSan != null && bestSan != san ->
                        "Better was $bestSan."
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
                if (punishment != null) parts += punishment
                parts += costText(labelObj, beforeAnalysis, afterAnalysis, mover)
                parts.joinToString(" ")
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
                parts += "develops the ${pieceName(moving.type)}"
            }
            val centreSquares = setOf(
                squareAt(3, 3), squareAt(4, 3), squareAt(3, 4), squareAt(4, 4)
            )
            if (captured == null && move.to in centreSquares) {
                parts += "claims a central square"
            }
            if (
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
