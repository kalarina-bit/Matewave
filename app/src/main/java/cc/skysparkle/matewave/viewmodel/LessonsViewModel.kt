package cc.skysparkle.matewave.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.ChessEngine
import cc.skysparkle.matewave.engine.Move
import cc.skysparkle.matewave.engine.PieceType
import cc.skysparkle.matewave.lessons.Lesson
import cc.skysparkle.matewave.lessons.LessonGoal
import cc.skysparkle.matewave.lessons.LessonProgress
import cc.skysparkle.matewave.lessons.LessonStep
import cc.skysparkle.matewave.lessons.Lessons
import cc.skysparkle.matewave.ui.components.TeacherPose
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

/** A line on the board; [wrong] arrows are drawn in red. */
data class LessonArrow(val from: Int, val to: Int, val wrong: Boolean)

data class LessonState(
    val lesson: Lesson? = null,
    val stepIndex: Int = 0,
    val board: Board = Board.startPosition(),
    val selectedSquare: Int? = null,
    val legalTargets: List<Move> = emptyList(),
    val lastMove: Move? = null,
    val phase: LessonPhase = LessonPhase.PLAYING,
    /** Destination of the last wrong move, tinted red for a moment. */
    val wrongSquare: Int? = null,
    /** What the teacher says now; it changes after every move. */
    val bubbleRes: Int = 0,
    val pose: TeacherPose = TeacherPose.HELLO,
    val arrows: List<LessonArrow> = emptyList(),
    /** Stars already collected in a collecting challenge, and the moves used so far. */
    val collected: Set<Int> = emptySet(),
    val movesUsed: Int = 0,
    /** Where "Correct +1" shows up; [plusOneTick] changes with every new pop-up. */
    val plusOneSquare: Int? = null,
    val plusOneTick: Int = 0,
    /** Wrong tries on this step; after a few, the right move is shown with an arrow. */
    val mistakes: Int = 0
) {
    val step: LessonStep? get() = lesson?.steps?.getOrNull(stepIndex)

    /** Challenges are the steps with a goal; explanations do not count. */
    val challengeTotal: Int get() = lesson?.steps?.count { it.goal != null } ?: 0
    val challengeNumber: Int get() = lesson?.steps?.take(stepIndex + 1)?.count { it.goal != null } ?: 0

    /** Challenges finished so far: the earlier ones, plus this one once it is solved. */
    val challengesDone: Int
        get() {
            val l = lesson ?: return 0
            if (phase == LessonPhase.LESSON_DONE) return challengeTotal
            val before = l.steps.take(stepIndex).count { it.goal != null }
            return before + if (phase == LessonPhase.STEP_DONE && step?.goal != null) 1 else 0
        }

    /** Squares to mark with a star (or a ring when occupied) while the learner still has to reach them. */
    val goalSquares: Set<Int>
        get() {
            if (phase == LessonPhase.STEP_DONE || phase == LessonPhase.LESSON_DONE) return emptySet()
            return when (val goal = step?.goal) {
                is LessonGoal.Reach -> if (goal.marked) goal.squares else emptySet()
                is LessonGoal.Castle -> setOf(goal.kingTarget)
                is LessonGoal.Collect -> goal.stars - collected
                else -> emptySet()
            }
        }
}

class LessonsViewModel : ViewModel() {

    private val _state = MutableStateFlow(LessonState())
    val state: StateFlow<LessonState> = _state

    private var resetJob: Job? = null
    private var reactions = 0
    private var ticks = 0

    /** Opens a lesson at its first step. Does nothing if that lesson is already open. */
    fun start(lessonId: String) {
        val lesson = Lessons.byId(lessonId) ?: return
        if (_state.value.lesson?.id == lessonId && _state.value.phase != LessonPhase.LESSON_DONE) return
        showStep(lesson, 0)
    }

    private fun introPose(lesson: Lesson, index: Int): TeacherPose = when {
        index == 0 -> TeacherPose.HELLO
        lesson.steps[index].goal == null -> TeacherPose.EXPLAIN
        else -> TeacherPose.POINTING
    }

    private fun showStep(lesson: Lesson, index: Int) {
        resetJob?.cancel()
        _state.value = LessonState(
            lesson = lesson,
            stepIndex = index,
            board = Board.fromFen(lesson.steps[index].fen),
            bubbleRes = lesson.steps[index].textRes,
            pose = introPose(lesson, index),
            plusOneTick = ticks
        )
    }

    /** Puts the pieces of the current step back, e.g. after a wrong or an exploratory move. */
    private fun resetStep(pose: TeacherPose) {
        val s = _state.value
        val step = s.step ?: return
        _state.value = s.copy(
            board = Board.fromFen(step.fen),
            selectedSquare = null,
            legalTargets = emptyList(),
            lastMove = null,
            phase = LessonPhase.PLAYING,
            wrongSquare = null,
            bubbleRes = step.textRes,
            pose = pose,
            arrows = solutionArrows(step, s.mistakes),
            collected = emptySet(),
            movesUsed = 0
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
            _state.value = s.copy(
                phase = LessonPhase.LESSON_DONE,
                selectedSquare = null,
                legalTargets = emptyList(),
                arrows = emptyList(),
                bubbleRes = R.string.lesson_complete_title,
                pose = TeacherPose.DONE
            )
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

    private fun react(options: IntArray): Int = options[reactions++ % options.size]

    private fun play(move: Move) {
        val s = _state.value
        val step = s.step ?: return
        val goal = step.goal
        val after = ChessEngine.applyMove(s.board, move)
        val cleared = s.copy(selectedSquare = null, legalTargets = emptyList())

        when {
            // Explanation: show the move, then put the pieces back so the learner can try again.
            goal == null -> {
                _state.value = cleared.copy(
                    board = after, lastMove = move, phase = LessonPhase.BUSY,
                    bubbleRes = react(EXPLORE), pose = TeacherPose.THINKING
                )
                scheduleReset(900, TeacherPose.EXPLAIN)
            }
            goal is LessonGoal.Collect -> playCollect(cleared, goal, move, after)
            goal is LessonGoal.CheckIn && !reached(goal, move, after) -> playCheckIn(cleared, step, goal, move, after)
            reached(goal, move, after) -> {
                _state.value = cleared.copy(
                    board = after, lastMove = move, phase = LessonPhase.STEP_DONE,
                    arrows = emptyList(),
                    bubbleRes = step.doneRes ?: react(CORRECT), pose = TeacherPose.CORRECT,
                    plusOneSquare = move.to, plusOneTick = ++ticks
                )
            }
            else -> wrong(cleared, step, move)
        }
    }

    private fun playCollect(s: LessonState, goal: LessonGoal.Collect, move: Move, after: Board) {
        // The opponent never moves in a collecting challenge: it is always the learner's turn.
        val board = after.copy(sideToMove = s.board.sideToMove)
        val gotStar = move.to in goal.stars && move.to !in s.collected
        val collected = if (gotStar) s.collected + move.to else s.collected
        val used = s.movesUsed + 1
        when {
            collected.size == goal.stars.size -> {
                _state.value = s.copy(
                    board = board, lastMove = move, collected = collected, movesUsed = used,
                    phase = LessonPhase.STEP_DONE, bubbleRes = react(CORRECT), pose = TeacherPose.CORRECT,
                    plusOneSquare = move.to, plusOneTick = ++ticks
                )
            }
            used >= goal.maxMoves -> {
                _state.value = s.copy(
                    selectedSquare = null, legalTargets = emptyList(), phase = LessonPhase.WRONG,
                    wrongSquare = null, bubbleRes = R.string.lesson_react_too_many, pose = TeacherPose.MISTAKE,
                    board = board, lastMove = move, collected = collected, movesUsed = used
                )
                scheduleReset(1800, TeacherPose.RETRY)
            }
            else -> {
                _state.value = s.copy(
                    board = board, lastMove = move, collected = collected, movesUsed = used,
                    bubbleRes = if (gotStar) R.string.lesson_react_keep_going else R.string.lesson_react_no_star,
                    pose = if (gotStar) TeacherPose.CORRECT else TeacherPose.THINKING,
                    plusOneSquare = if (gotStar) move.to else s.plusOneSquare,
                    plusOneTick = if (gotStar) ++ticks else s.plusOneTick
                )
            }
        }
    }

    /** A move towards a check: the learner moves again, until the moves run out. */
    private fun playCheckIn(s: LessonState, step: LessonStep, goal: LessonGoal.CheckIn, move: Move, after: Board) {
        val used = s.movesUsed + 1
        if (used >= goal.maxMoves) {
            wrong(s, step, move)
            return
        }
        // The opponent stays still: it is the learner's turn again.
        _state.value = s.copy(
            board = after.copy(sideToMove = s.board.sideToMove),
            lastMove = move,
            movesUsed = used,
            bubbleRes = R.string.lesson_react_now_check,
            pose = TeacherPose.THINKING
        )
    }

    private fun wrong(s: LessonState, step: LessonStep, move: Move) {
        val hint = step.hints.firstOrNull { it.to == move.to }
        val mistakes = s.mistakes + 1
        val arrows = buildList {
            if (hint != null) {
                add(LessonArrow(move.from, move.to, wrong = true))
                if (hint.extraFrom != null && hint.extraTo != null) add(LessonArrow(hint.extraFrom, hint.extraTo, wrong = true))
            }
            addAll(solutionArrows(step, mistakes))
        }
        _state.value = s.copy(
            phase = LessonPhase.WRONG,
            wrongSquare = move.to,
            mistakes = mistakes,
            arrows = arrows,
            bubbleRes = hint?.textRes ?: R.string.lesson_react_wrong,
            pose = TeacherPose.MISTAKE
        )
        scheduleReset(if (hint != null) 3200 else 1100, TeacherPose.RETRY)
    }

    private fun scheduleReset(millis: Long, pose: TeacherPose) {
        resetJob?.cancel()
        resetJob = viewModelScope.launch {
            delay(millis)
            resetStep(pose)
        }
    }

    private fun reached(goal: LessonGoal, move: Move, after: Board): Boolean = when (goal) {
        is LessonGoal.Reach -> move.to in goal.squares
        is LessonGoal.Castle -> (move.isCastleKingSide || move.isCastleQueenSide) && move.to == goal.kingTarget
        is LessonGoal.Collect -> false
        is LessonGoal.BestMove -> move.toUci().take(4) == goal.uci.take(4)
        is LessonGoal.CheckIn -> ChessEngine.isInCheck(after, after.sideToMove)
        LessonGoal.Check -> ChessEngine.isInCheck(after, after.sideToMove)
        LessonGoal.Checkmate ->
            ChessEngine.isInCheck(after, after.sideToMove) && ChessEngine.legalMoves(after).isEmpty()
        LessonGoal.Stalemate ->
            !ChessEngine.isInCheck(after, after.sideToMove) && ChessEngine.legalMoves(after).isEmpty()
    }

    /** The green arrow to the right move, once the learner has missed it [ARROW_AFTER_MISTAKES] times. */
    private fun solutionArrows(step: LessonStep, mistakes: Int): List<LessonArrow> {
        if (mistakes < ARROW_AFTER_MISTAKES) return emptyList()
        val uci = step.solution ?: (step.goal as? LessonGoal.BestMove)?.uci ?: return emptyList()
        if (uci.length < 4) return emptyList()
        return listOf(
            LessonArrow(Move.squareFromName(uci.substring(0, 2)), Move.squareFromName(uci.substring(2, 4)), wrong = false)
        )
    }

    private companion object {
        const val ARROW_AFTER_MISTAKES = 3
        val CORRECT = intArrayOf(R.string.lesson_react_ok_1, R.string.lesson_react_ok_2, R.string.lesson_react_ok_3)
        val EXPLORE = intArrayOf(R.string.lesson_react_explore_1, R.string.lesson_react_explore_2)
    }
}
