package cc.skysparkle.matewave.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.ChessEngine
import cc.skysparkle.matewave.engine.Move
import cc.skysparkle.matewave.engine.PieceType
import cc.skysparkle.matewave.lessons.Lesson
import cc.skysparkle.matewave.lessons.LessonGoal
import cc.skysparkle.matewave.lessons.LessonProgress
import cc.skysparkle.matewave.lessons.LessonStep
import cc.skysparkle.matewave.lessons.Lessons
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * PLAYING: waiting for the learner. BUSY: a move is shown before the position resets.
 * WRONG: the move did not reach the goal. STEP_DONE: goal reached. LESSON_DONE: last step done.
 */
enum class LessonPhase { PLAYING, BUSY, WRONG, STEP_DONE, LESSON_DONE }

data class LessonState(
    val lesson: Lesson? = null,
    val stepIndex: Int = 0,
    val board: Board = Board.startPosition(),
    val selectedSquare: Int? = null,
    val legalTargets: List<Move> = emptyList(),
    val lastMove: Move? = null,
    val phase: LessonPhase = LessonPhase.PLAYING,
    /** Destination of the last wrong move, tinted red for a moment. */
    val wrongSquare: Int? = null
) {
    val step: LessonStep? get() = lesson?.steps?.getOrNull(stepIndex)

    /** Squares to mark on the board while the learner still has to reach one of them. */
    val goalSquares: Set<Int>
        get() {
            if (phase == LessonPhase.STEP_DONE || phase == LessonPhase.LESSON_DONE) return emptySet()
            return when (val goal = step?.goal) {
                is LessonGoal.Reach -> if (goal.marked) goal.squares else emptySet()
                is LessonGoal.Castle -> setOf(goal.kingTarget)
                else -> emptySet()
            }
        }
}

class LessonsViewModel : ViewModel() {

    private val _state = MutableStateFlow(LessonState())
    val state: StateFlow<LessonState> = _state

    private var resetJob: Job? = null

    /** Opens a lesson at its first step. Does nothing if that lesson is already open. */
    fun start(lessonId: String) {
        val lesson = Lessons.byId(lessonId) ?: return
        if (_state.value.lesson?.id == lessonId && _state.value.phase != LessonPhase.LESSON_DONE) return
        showStep(lesson, 0)
    }

    private fun showStep(lesson: Lesson, index: Int) {
        resetJob?.cancel()
        _state.value = LessonState(
            lesson = lesson,
            stepIndex = index,
            board = Board.fromFen(lesson.steps[index].fen)
        )
    }

    /** Puts the pieces of the current step back, e.g. after a wrong or an exploratory move. */
    private fun resetStep() {
        val s = _state.value
        val step = s.step ?: return
        _state.value = s.copy(
            board = Board.fromFen(step.fen),
            selectedSquare = null,
            legalTargets = emptyList(),
            lastMove = null,
            phase = LessonPhase.PLAYING,
            wrongSquare = null
        )
    }

    fun restartLesson() {
        val lesson = _state.value.lesson ?: return
        showStep(lesson, 0)
    }

    /** Moves on after a finished step or an explanation; the last step finishes the lesson. */
    fun next(context: Context) {
        val s = _state.value
        val lesson = s.lesson ?: return
        if (s.phase == LessonPhase.LESSON_DONE) return
        val nextIndex = s.stepIndex + 1
        if (nextIndex >= lesson.steps.size) {
            resetJob?.cancel()
            LessonProgress.markCompleted(context, lesson.id)
            _state.value = s.copy(phase = LessonPhase.LESSON_DONE, selectedSquare = null, legalTargets = emptyList())
        } else {
            showStep(lesson, nextIndex)
        }
    }

    fun onSquareClicked(square: Int) {
        val s = _state.value
        if (s.phase != LessonPhase.PLAYING) return

        // A pawn reaching the last row always becomes a queen here.
        val move = s.legalTargets.firstOrNull { it.to == square && (it.promotion == null || it.promotion == PieceType.QUEEN) }
        if (s.selectedSquare != null && move != null) {
            play(move)
            return
        }

        val piece = s.board.pieceAt(square)
        if (piece != null && piece.color == s.board.sideToMove && square != s.selectedSquare) {
            _state.value = s.copy(selectedSquare = square, legalTargets = ChessEngine.legalMovesFrom(s.board, square))
        } else {
            _state.value = s.copy(selectedSquare = null, legalTargets = emptyList())
        }
    }

    private fun play(move: Move) {
        val s = _state.value
        val goal = s.step?.goal
        val after = ChessEngine.applyMove(s.board, move)

        when {
            // Explanation: show the move, then put the pieces back so the learner can try again.
            goal == null -> {
                _state.value = s.copy(board = after, selectedSquare = null, legalTargets = emptyList(), lastMove = move, phase = LessonPhase.BUSY)
                scheduleReset(700)
            }
            reached(goal, move, after) -> {
                _state.value = s.copy(board = after, selectedSquare = null, legalTargets = emptyList(), lastMove = move, phase = LessonPhase.STEP_DONE)
            }
            else -> {
                _state.value = s.copy(selectedSquare = null, legalTargets = emptyList(), phase = LessonPhase.WRONG, wrongSquare = move.to)
                scheduleReset(900)
            }
        }
    }

    private fun scheduleReset(millis: Long) {
        resetJob?.cancel()
        resetJob = viewModelScope.launch {
            delay(millis)
            resetStep()
        }
    }

    private fun reached(goal: LessonGoal, move: Move, after: Board): Boolean = when (goal) {
        is LessonGoal.Reach -> move.to in goal.squares
        is LessonGoal.Castle -> move.isCastleKingSide || move.isCastleQueenSide
        LessonGoal.Check -> ChessEngine.isInCheck(after, after.sideToMove)
        LessonGoal.Checkmate ->
            ChessEngine.isInCheck(after, after.sideToMove) && ChessEngine.legalMoves(after).isEmpty()
        LessonGoal.Stalemate ->
            !ChessEngine.isInCheck(after, after.sideToMove) && ChessEngine.legalMoves(after).isEmpty()
    }
}
