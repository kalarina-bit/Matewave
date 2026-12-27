package cc.skysparkle.matewave.training

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cc.skysparkle.matewave.analysis.MoveClassifier
import cc.skysparkle.matewave.analysis.Stockfish
import cc.skysparkle.matewave.audio.SoundManager
import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.ChessEngine
import cc.skysparkle.matewave.engine.Move
import cc.skysparkle.matewave.engine.Notation
import cc.skysparkle.matewave.engine.PieceType
import cc.skysparkle.matewave.settings.Haptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class MistakeStage { THINK, CHECKING, WRONG, SOLVED, SHOWN }

data class MistakesState(
    val mistake: Mistake? = null,
    /** The position as it stood in the game. */
    val start: Board? = null,
    /** The position on the board now, with the tried move played. */
    val board: Board? = null,
    val lastMove: Move? = null,
    val input: BoardInput = BoardInput(),
    val stage: MistakeStage = MistakeStage.THINK,
    val left: Int = 0,
    val fixed: Int = 0,
    val playedSan: String = "",
    val bestSan: String = ""
)

/** Goes through the player's own mistakes one by one until each is solved without help. */
class MistakesViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(MistakesState())
    val state: StateFlow<MistakesState> = _state

    private var helped = false
    private var job: Job? = null

    init {
        MistakeBook.load(app)
        next()
    }

    fun next() {
        job?.cancel()
        helped = false
        val app = getApplication<Application>()
        val list = MistakeBook.entries.value
        val mistake = list.firstOrNull()
        val board = mistake?.let { Board.fromFen(it.fen) }
        _state.value = MistakesState(
            mistake = mistake, start = board, board = board, left = list.size, fixed = MistakeBook.fixed(app),
            playedSan = if (board != null) sanOf(board, mistake.played) else "",
            bestSan = if (board != null) sanOf(board, mistake.best) else ""
        )
    }

    fun tap(square: Int) {
        val s = _state.value
        val board = s.board ?: return
        if (s.stage != MistakeStage.THINK) return
        val (input, move) = s.input.tap(board, square)
        _state.value = s.copy(input = input)
        if (move != null) attempt(move) else if (input.selected != null) Haptics.select()
    }

    fun promote(type: PieceType) = _state.value.input.promote(type)?.let(::attempt) ?: Unit

    fun cancelPromotion() {
        _state.value = _state.value.copy(input = BoardInput())
    }

    /** Shows Stockfish's move; the position then comes back later. */
    fun showAnswer() {
        val s = _state.value
        val mistake = s.mistake ?: return
        job?.cancel()
        helped = true
        MistakeBook.postpone(getApplication(), mistake)
        _state.value = s.copy(board = s.start, lastMove = null, input = BoardInput(), stage = MistakeStage.SHOWN)
    }

    private fun attempt(move: Move) {
        val s = _state.value
        val mistake = s.mistake ?: return
        val start = s.start ?: return
        val after = ChessEngine.applyMove(start, move)
        if (start.pieceAt(move.to) != null) SoundManager.playCapture() else SoundManager.playMove()
        _state.value = s.copy(board = after, lastMove = move, input = BoardInput(), stage = MistakeStage.CHECKING)
        job = viewModelScope.launch {
            if (move.toUci() == mistake.best || isAsGood(start, after)) {
                Haptics.move()
                if (!helped) MistakeBook.solved(getApplication(), mistake)
                _state.value = _state.value.copy(
                    stage = MistakeStage.SOLVED,
                    left = MistakeBook.entries.value.size,
                    fixed = MistakeBook.fixed(getApplication())
                )
            } else {
                // From the second try on it is no longer solved from the head: it comes back later.
                if (!helped) MistakeBook.postpone(getApplication(), mistake)
                helped = true
                Haptics.alert()
                _state.value = _state.value.copy(stage = MistakeStage.WRONG)
                delay(900)
                _state.value = _state.value.copy(board = start, lastMove = null, stage = MistakeStage.THINK)
            }
        }
    }

    /** There can be a second good move: Stockfish accepts one that gives away next to nothing. */
    private suspend fun isAsGood(start: Board, after: Board): Boolean {
        if (ChessEngine.legalMoves(after).isEmpty()) return ChessEngine.isInCheck(after, after.sideToMove)
        val best = Stockfish.evaluate(start.toFen(), depth = 16, maxMillis = 900)?.best ?: return false
        val reply = Stockfish.evaluate(after.toFen(), depth = 16, maxMillis = 900)?.best ?: return false
        return MoveClassifier.winPercent(best) - (100.0 - MoveClassifier.winPercent(reply)) < CLOSE_ENOUGH
    }

    private fun sanOf(board: Board, uci: String): String =
        Notation.fromUci(board, uci)?.let { Notation.toSan(board, it) } ?: uci

    private companion object {
        /** Winning chance, in percent, a different move may give away and still count. */
        const val CLOSE_ENOUGH = 3.0
    }
}
