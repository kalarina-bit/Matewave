package cc.skysparkle.matewave

import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.ChessEngine
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.lessons.LessonGoal
import cc.skysparkle.matewave.lessons.Lessons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonsTest {

    @Test
    fun lessonIdsAreUnique() {
        assertEquals(Lessons.all.size, Lessons.all.map { it.id }.toSet().size)
    }

    @Test
    fun everyStepStartsWithWhiteToMoveAndNoCheck() {
        for (lesson in Lessons.all) for (step in lesson.steps) {
            val board = Board.fromFen(step.fen)
            assertEquals("${lesson.id}: ${step.fen}", PieceColor.WHITE, board.sideToMove)
            assertTrue("${lesson.id}: no legal moves in ${step.fen}", ChessEngine.legalMoves(board).isNotEmpty())
            assertFalse("${lesson.id}: black already in check in ${step.fen}", ChessEngine.isInCheck(board, PieceColor.BLACK))
        }
    }

    @Test
    fun everyGoalCanBeReachedWithALegalMove() {
        for (lesson in Lessons.all) for (step in lesson.steps) {
            val goal = step.goal ?: continue
            val board = Board.fromFen(step.fen)
            val moves = ChessEngine.legalMoves(board)
            val solvable = when (goal) {
                is LessonGoal.Reach -> moves.any { it.to in goal.squares }
                is LessonGoal.Castle -> moves.any { it.isCastleKingSide || it.isCastleQueenSide }
                LessonGoal.Check -> moves.any { move ->
                    val after = ChessEngine.applyMove(board, move)
                    ChessEngine.isInCheck(after, after.sideToMove)
                }
                LessonGoal.Checkmate -> moves.any { move ->
                    val after = ChessEngine.applyMove(board, move)
                    ChessEngine.isInCheck(after, after.sideToMove) && ChessEngine.legalMoves(after).isEmpty()
                }
                LessonGoal.Stalemate -> moves.any { move ->
                    val after = ChessEngine.applyMove(board, move)
                    !ChessEngine.isInCheck(after, after.sideToMove) && ChessEngine.legalMoves(after).isEmpty()
                }
            }
            assertTrue("${lesson.id}: goal cannot be reached in ${step.fen}", solvable)
        }
    }

    @Test
    fun challengesAreNotSolvedByEveryMove() {
        // A challenge that any move completes would teach nothing.
        for (lesson in Lessons.all) for (step in lesson.steps) {
            val goal = step.goal as? LessonGoal.Reach ?: continue
            val board = Board.fromFen(step.fen)
            assertTrue("${lesson.id}: every move solves ${step.fen}", ChessEngine.legalMoves(board).any { it.to !in goal.squares })
        }
    }

    @Test
    fun castlingStepOffersCastling() {
        val step = Lessons.byId("special")!!.steps.first()
        val castle = step.goal as LessonGoal.Castle
        val moves = ChessEngine.legalMoves(Board.fromFen(step.fen))
        assertTrue(moves.any { it.isCastleKingSide && it.to == castle.kingTarget })
    }

    @Test
    fun promotionStepOffersAQueen() {
        val step = Lessons.byId("special")!!.steps.last()
        val moves = ChessEngine.legalMoves(Board.fromFen(step.fen))
        assertTrue(moves.any { it.promotion == cc.skysparkle.matewave.engine.PieceType.QUEEN })
    }
}
