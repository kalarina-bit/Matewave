package cc.skysparkle.matewave.training

import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.ChessEngine
import cc.skysparkle.matewave.engine.Move
import cc.skysparkle.matewave.engine.PieceType

/** Picking a move on a training board: a tapped piece, where it can go, and a promotion to choose. */
data class BoardInput(
    val selected: Int? = null,
    val targets: List<Move> = emptyList(),
    /** The pawn move waiting for a piece to promote to. */
    val promotion: Move? = null
) {
    /** The input after a tap on [square], and the move it completed, if any. */
    fun tap(board: Board, square: Int): Pair<BoardInput, Move?> {
        val options = targets.filter { it.to == square }
        return when {
            options.size > 1 -> copy(promotion = options.first()) to null
            options.size == 1 -> BoardInput() to options.first()
            square != selected && board.pieceAt(square)?.color == board.sideToMove ->
                BoardInput(square, ChessEngine.legalMovesFrom(board, square)) to null
            else -> BoardInput() to null
        }
    }

    fun promote(type: PieceType): Move? = promotion?.let { p -> targets.firstOrNull { it.to == p.to && it.promotion == type } }
}
