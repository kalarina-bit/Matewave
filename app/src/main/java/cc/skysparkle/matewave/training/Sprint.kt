package cc.skysparkle.matewave.training

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cc.skysparkle.matewave.audio.SoundManager
import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.ChessEngine
import cc.skysparkle.matewave.engine.Move
import cc.skysparkle.matewave.engine.Notation
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.engine.PieceType
import cc.skysparkle.matewave.puzzles.Puzzle
import cc.skysparkle.matewave.puzzles.PuzzleRepository
import cc.skysparkle.matewave.settings.Haptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The rules of the puzzle sprint: three minutes, three misses, puzzles that keep getting harder. */
object SprintRules {
    const val MILLIS = 180_000L
    const val LIVES = 3
    private const val FIRST_RATING = 600
    private const val STEP = 55
    private const val MAX_RATING = 2600

    /** The rating to look for after [solved] solved puzzles. */
    fun targetRating(solved: Int): Int = (FIRST_RATING + solved * STEP).coerceAtMost(MAX_RATING)

    /** A short puzzle near [rating] that has not come up yet in this run. */
    fun pick(all: List<Puzzle>, rating: Int, seen: Set<Int>, random: kotlin.random.Random = kotlin.random.Random): Puzzle? {
        val fresh = all.filter { it.id !in seen && it.solutionUci.size <= 5 }
        for (window in intArrayOf(60, 150, 300)) {
            val near = fresh.filter { kotlin.math.abs(it.rating - rating) <= window }
            if (near.isNotEmpty()) return near.random(random)
        }
        return fresh.minByOrNull { kotlin.math.abs(it.rating - rating) }
    }

    fun best(context: Context): Int = prefs(context).getInt("best", 0)

    /** Saves a new record; true if [score] is one. */
    fun record(context: Context, score: Int): Boolean {
        if (score <= best(context)) return false
        prefs(context).edit().putInt("best", score).apply()
        return true
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("sprint", Context.MODE_PRIVATE)
}

enum class SprintPhase { READY, RUNNING, OVER }

data class SprintState(
    val phase: SprintPhase = SprintPhase.READY,
    val board: Board = Board.startPosition(),
    val side: PieceColor = PieceColor.WHITE,
    val rating: Int = 0,
    val lastMove: Move? = null,
    val input: BoardInput = BoardInput(),
    /** The board is playing the reply or showing a miss. */
    val busy: Boolean = false,
    val wrongSquare: Int? = null,
    val solved: Int = 0,
    val missed: Int = 0,
    val millisLeft: Long = SprintRules.MILLIS,
    val best: Int = 0,
    val newRecord: Boolean = false
)

class SprintViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(SprintState(best = SprintRules.best(app)))
    val state: StateFlow<SprintState> = _state

    private var puzzles: List<Puzzle> = emptyList()
    private val seen = HashSet<Int>()
    private var puzzle: Puzzle? = null
    private var step = 0
    private var endsAt = 0L
    private var clock: Job? = null
    private var moves: Job? = null

    fun start() {
        clock?.cancel()
        moves?.cancel()
        clock = viewModelScope.launch {
            if (puzzles.isEmpty()) puzzles = withContext(Dispatchers.IO) { PuzzleRepository.load(getApplication()) }
            seen.clear()
            _state.value = SprintState(phase = SprintPhase.RUNNING, best = SprintRules.best(getApplication()))
            nextPuzzle()
            endsAt = SystemClock.elapsedRealtime() + SprintRules.MILLIS
            while (_state.value.phase == SprintPhase.RUNNING) {
                val left = (endsAt - SystemClock.elapsedRealtime()).coerceAtLeast(0)
                _state.value = _state.value.copy(millisLeft = left)
                if (left == 0L) finish()
                delay(200)
            }
        }
    }

    fun tap(square: Int) {
        val s = _state.value
        if (s.phase != SprintPhase.RUNNING || s.busy) return
        val (input, move) = s.input.tap(s.board, square)
        _state.value = s.copy(input = input)
        if (move != null) attempt(move) else if (input.selected != null) Haptics.select()
    }

    fun promote(type: PieceType) = _state.value.input.promote(type)?.let(::attempt) ?: Unit

    fun cancelPromotion() {
        _state.value = _state.value.copy(input = BoardInput())
    }

    /** Leaving the screen ends the run without counting it as a loss of anything. */
    fun stop() {
        clock?.cancel()
        moves?.cancel()
        if (_state.value.phase == SprintPhase.RUNNING) finish()
    }

    private fun nextPuzzle() {
        val s = _state.value
        val next = SprintRules.pick(puzzles, SprintRules.targetRating(s.solved), seen) ?: return finish()
        seen.add(next.id)
        puzzle = next
        step = 0
        val board = Board.fromFen(next.fen)
        _state.value = s.copy(
            board = board, side = board.sideToMove, rating = next.rating, lastMove = null,
            input = BoardInput(), busy = false, wrongSquare = null
        )
    }

    private fun attempt(move: Move) {
        val s = _state.value
        val solution = puzzle?.solutionUci ?: return
        val after = ChessEngine.applyMove(s.board, move)
        sound(s.board, move)
        // Another mate in one is as good as the one in the database.
        val mate = ChessEngine.legalMoves(after).isEmpty() && ChessEngine.isInCheck(after, after.sideToMove)
        val right = move.toUci() == solution.getOrNull(step) || mate
        _state.value = s.copy(board = after, lastMove = move, input = BoardInput(), busy = true, wrongSquare = if (right) null else move.to)
        moves = viewModelScope.launch {
            if (!right) {
                Haptics.alert()
                delay(600)
                _state.value = _state.value.copy(missed = _state.value.missed + 1)
                if (_state.value.missed >= SprintRules.LIVES) finish() else nextPuzzle()
                return@launch
            }
            Haptics.move()
            step++
            val reply = solution.getOrNull(step)?.takeIf { !mate }?.let { Notation.fromUci(after, it) }
            if (reply == null) {
                delay(250)
                _state.value = _state.value.copy(solved = _state.value.solved + 1)
                nextPuzzle()
            } else {
                delay(300)
                sound(after, reply)
                step++
                _state.value = _state.value.copy(board = ChessEngine.applyMove(after, reply), lastMove = reply, busy = false)
            }
        }
    }

    private fun sound(board: Board, move: Move) {
        if (board.pieceAt(move.to) != null || move.isEnPassant) SoundManager.playCapture() else SoundManager.playMove()
    }

    private fun finish() {
        val s = _state.value
        if (s.phase != SprintPhase.RUNNING) return
        moves?.cancel()
        val record = SprintRules.record(getApplication(), s.solved)
        _state.value = s.copy(
            phase = SprintPhase.OVER, input = BoardInput(), busy = false,
            best = SprintRules.best(getApplication()), newRecord = record
        )
    }
}
