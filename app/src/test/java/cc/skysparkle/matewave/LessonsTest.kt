package cc.skysparkle.matewave

import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.ChessEngine
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.lessons.LearnPath
import cc.skysparkle.matewave.lessons.LearnSection
import cc.skysparkle.matewave.lessons.LessonGoal
import cc.skysparkle.matewave.lessons.LessonNode
import cc.skysparkle.matewave.lessons.Lessons
import cc.skysparkle.matewave.lessons.NodeState
import java.io.File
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
                is LessonGoal.Collect -> canCollect(board, goal.stars, emptySet(), goal.maxMoves)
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
                is LessonGoal.BestMove -> moves.any { it.toUci() == goal.uci }
                is LessonGoal.CheckIn -> canCheck(board, goal.maxMoves)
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
            // Out of a check every legal move is an answer; finding one is the task
            if (ChessEngine.isInCheck(board, board.sideToMove)) continue
            assertTrue("${lesson.id}: every move solves ${step.fen}", ChessEngine.legalMoves(board).any { it.to !in goal.squares })
        }
    }

    @Test
    fun castlingStepOffersCastling() {
        val steps = Lessons.byId("castling")!!.steps
        assertTrue(steps.isNotEmpty())
        for (step in steps) {
            val castle = step.goal as LessonGoal.Castle
            val moves = ChessEngine.legalMoves(Board.fromFen(step.fen))
            assertTrue(moves.any { (it.isCastleKingSide || it.isCastleQueenSide) && it.to == castle.kingTarget })
        }
    }

    @Test
    fun promotionStepOffersAQueen() {
        val step = Lessons.byId("special")!!.steps.last()
        val moves = ChessEngine.legalMoves(Board.fromFen(step.fen))
        assertTrue(moves.any { it.promotion == cc.skysparkle.matewave.engine.PieceType.QUEEN })
    }

    /** Whether White can give check within [moves] moves while Black stands still. */
    private fun canCheck(board: Board, moves: Int): Boolean = ChessEngine.legalMoves(board).any { move ->
        val after = ChessEngine.applyMove(board, move)
        ChessEngine.isInCheck(after, after.sideToMove) ||
            (moves > 1 && canCheck(after.copy(sideToMove = PieceColor.WHITE, enPassantTarget = null), moves - 1))
    }

    /** Can all [stars] be collected in at most [movesLeft] moves? The opponent never moves. */
    private fun canCollect(board: Board, stars: Set<Int>, got: Set<Int>, movesLeft: Int): Boolean {
        if (got.size == stars.size) return true
        if (movesLeft == 0) return false
        return ChessEngine.legalMoves(board).any { move ->
            val after = ChessEngine.applyMove(board, move).copy(sideToMove = board.sideToMove)
            val nowGot = if (move.to in stars) got + move.to else got
            canCollect(after, stars, nowGot, movesLeft - 1)
        }
    }

    @Test
    fun collectingChallengesCannotBeDoneInZeroOrTooFewMoves() {
        for (lesson in Lessons.all) for (step in lesson.steps) {
            val goal = step.goal as? LessonGoal.Collect ?: continue
            val board = Board.fromFen(step.fen)
            assertFalse("${lesson.id}: collecting is too easy", canCollect(board, goal.stars, emptySet(), goal.stars.size - 1))
        }
    }

    @Test
    fun everyHintDescribesAMoveThatDoesNotSolveTheStep() {
        for (lesson in Lessons.all) for (step in lesson.steps) {
            val goal = step.goal
            for (hint in step.hints) {
                assertTrue("${lesson.id}: hint needs a goal", goal != null)
                val board = Board.fromFen(step.fen)
                val candidates = ChessEngine.legalMoves(board).filter { it.to == hint.to }
                assertTrue("${lesson.id}: no legal move to ${hint.to} in ${step.fen}", candidates.isNotEmpty())
                if (goal is LessonGoal.Reach) assertFalse(hint.to in goal.squares)
            }
        }
    }

    @Test
    fun lessonsOfTheFirstSectionFormThePath() {
        val nodes = LearnPath.build(emptySet(), emptyList(), LearnSection.PLAY)
        assertEquals(Lessons.all.size, nodes.size)
        assertEquals(NodeState.CURRENT, nodes.first().state)
        assertEquals(Lessons.all.first().id, LearnPath.nextLesson(nodes)?.id)
        val done = LearnPath.build(Lessons.all.map { it.id }.toSet(), emptyList(), LearnSection.PLAY)
        assertTrue(done.all { it.state == NodeState.DONE })
        assertEquals(null, LearnPath.nextLesson(done))
    }

    @Test
    fun skippedSectionsCountAsDone() {
        val (skipped, open) = LearnPath.build(emptySet(), emptyList(), LearnSection.BEGINNER)
            .filterIsInstance<LessonNode>().partition { it.section < LearnSection.BEGINNER }
        assertTrue(skipped.isNotEmpty() && skipped.all { it.state == NodeState.DONE })
        assertTrue(open.none { it.state == NodeState.DONE })
    }

    @Test
    fun startSectionFollowsTheChosenLevel() {
        assertEquals(LearnSection.PLAY, LearnPath.startSection(1200, levelChosen = false))
        assertEquals(LearnSection.PLAY, LearnPath.startSection(800, true))
        assertEquals(LearnSection.BEGINNER, LearnPath.startSection(1200, true))
        assertEquals(LearnSection.INTERMEDIATE, LearnPath.startSection(1800, true))
        assertEquals(LearnSection.ADVANCED, LearnPath.startSection(2200, true))
    }

    @Test
    fun everyOpeningHasAnExplicitSection() {
        val ecos = File("src/main/assets/openings/courses.tsv").readLines()
            .filter { it.isNotBlank() }.map { it.split('\t')[1] }
        assertTrue(ecos.isNotEmpty())
        val counts = ecos.groupingBy { LearnPath.sectionOf(it) }.eachCount()
        assertEquals(ecos.size, counts.values.sum())
        assertEquals(setOf(LearnSection.BEGINNER, LearnSection.INTERMEDIATE, LearnSection.ADVANCED), counts.keys)
        assertTrue(counts.values.all { it == ecos.size / 3 })
    }
}
