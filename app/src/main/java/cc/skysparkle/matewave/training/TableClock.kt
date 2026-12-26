package cc.skysparkle.matewave.training

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.skysparkle.matewave.audio.SoundManager
import cc.skysparkle.matewave.clock.ClockState
import cc.skysparkle.matewave.clock.GameClock
import cc.skysparkle.matewave.clock.TimeControl
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.settings.Haptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class TableClockState(
    val timeControl: TimeControl = TimeControl.RAPID_10_0,
    val clock: ClockState = ClockState(0, 0, null),
    /** Whose time runs, also while the clock is paused; null before the first move. */
    val turn: PieceColor? = null,
    val paused: Boolean = false,
    val whiteMoves: Int = 0,
    val blackMoves: Int = 0
) {
    val started: Boolean get() = turn != null
    val over: Boolean get() = clock.flagged != null
}

/** A chess clock for a game on a real board: each player taps their own side after a move. */
class TableClockViewModel : ViewModel() {
    private val _state = MutableStateFlow(TableClockState())
    val state: StateFlow<TableClockState> = _state

    private var clock: GameClock? = null
    private var watcher: Job? = null

    init {
        set(TimeControl.RAPID_10_0)
    }

    fun set(timeControl: TimeControl) {
        clock?.stop()
        watcher?.cancel()
        val fresh = GameClock(timeControl, viewModelScope)
        clock = fresh
        _state.value = TableClockState(timeControl, fresh.state.value)
        watcher = viewModelScope.launch {
            fresh.state.collect { now ->
                if (now.flagged != null && _state.value.clock.flagged == null) Haptics.alert()
                _state.value = _state.value.copy(clock = now)
            }
        }
    }

    fun restart() = set(_state.value.timeControl)

    /** [side] has moved and presses the clock. The first press starts the other side's time. */
    fun press(side: PieceColor) {
        val s = _state.value
        val clock = clock ?: return
        if (s.over || s.paused || (s.turn != null && s.turn != side)) return
        val other = if (side == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE
        SoundManager.playMove()
        Haptics.move()
        if (s.turn == null) {
            // Black starts White's clock before the first move; White pressing first has moved already.
            clock.start(other)
        } else {
            clock.onMoveMade(side)
        }
        _state.value = _state.value.copy(
            turn = other,
            whiteMoves = s.whiteMoves + if (side == PieceColor.WHITE) 1 else 0,
            blackMoves = s.blackMoves + if (side == PieceColor.BLACK && s.turn != null) 1 else 0
        )
    }

    fun togglePause() {
        val s = _state.value
        val turn = s.turn ?: return
        if (s.over) return
        if (s.paused) clock?.start(turn) else clock?.stop()
        _state.value = _state.value.copy(paused = !s.paused)
    }

    override fun onCleared() {
        clock?.stop()
    }
}
