package cc.skysparkle.matewave.lichess

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.Move
import cc.skysparkle.matewave.engine.Notation
import cc.skysparkle.matewave.engine.PieceColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The game shown on a Lichess TV channel, rebuilt after every move. */
data class TvGame(
    val gameId: String,
    val white: LichessPlayer,
    val black: LichessPlayer,
    val board: Board,
    val lastMove: Move?,
    val whiteSeconds: Int?,
    val blackSeconds: Int?,
    /** All moves of the game: loaded once from the game export, then added after every move. */
    val sans: List<String>,
    val blackAtBottom: Boolean,
    val openingName: String? = null
)

data class TvState(
    val channel: String = LichessApi.BEST_CHANNEL,
    val game: TvGame? = null,
    val offline: Boolean = false
)

data class BroadcastListState(
    val items: List<BroadcastSummary> = emptyList(),
    val loaded: Boolean = false,
    val offline: Boolean = false
)

data class RoundState(
    val summary: BroadcastSummary? = null,
    val games: List<BroadcastGame> = emptyList(),
    val selectedId: String? = null,
    val loaded: Boolean = false,
    val offline: Boolean = false
) {
    val selected: BroadcastGame? get() = games.firstOrNull { it.id == selectedId } ?: games.firstOrNull()
}

/** The round opened from the home screen, handed to the broadcast screen. */
object LiveSelection {
    var broadcast: BroadcastSummary? = null
}

/**
 * Live games from Lichess. Streams run only while the app is on screen and the feature is on;
 * dropped connections are retried with a growing pause.
 */
class LiveViewModel : ViewModel() {

    private val _tv = MutableStateFlow(TvState())
    val tv: StateFlow<TvState> = _tv

    private val _broadcasts = MutableStateFlow(BroadcastListState())
    val broadcasts: StateFlow<BroadcastListState> = _broadcasts

    private val _round = MutableStateFlow(RoundState())
    val round: StateFlow<RoundState> = _round

    private var tvJob: Job? = null
    private var roundJob: Job? = null

    fun watchTv(channel: String) {
        if (tvJob?.isActive == true && _tv.value.channel == channel) return
        tvJob?.cancel()
        _tv.value = TvState(channel = channel)
        tvJob = viewModelScope.launch {
            var pause = 2_000L
            while (true) {
                LichessLive.awaitVisible()
                try {
                    LichessApi.tvFeed(channel).collect { event ->
                        pause = 2_000L
                        apply(event)
                        // Leaving the app ends the stream; it starts again on return.
                        if (!LichessLive.visible.value) throw PausedException()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (ignored: PausedException) {
                    continue
                } catch (ignored: Exception) {
                    _tv.value = _tv.value.copy(offline = true)
                }
                delay(pause)
                pause = (pause * 2).coerceAtMost(60_000L)
            }
        }
    }

    fun stopTv() {
        tvJob?.cancel()
        tvJob = null
    }

    private fun apply(event: TvEvent) {
        val current = _tv.value
        when (event) {
            is TvEvent.Featured -> {
                val board = boardOf(event.fen, null)
                _tv.value = current.copy(
                    offline = false,
                    game = TvGame(
                        gameId = event.gameId,
                        white = event.white,
                        black = event.black,
                        board = board,
                        lastMove = null,
                        whiteSeconds = event.whiteSeconds,
                        blackSeconds = event.blackSeconds,
                        sans = emptyList(),
                        blackAtBottom = event.blackAtBottom
                    )
                )
                loadMoves(event.gameId)
            }
            is TvEvent.Position -> {
                val game = current.game ?: return
                val board = boardOf(event.fen, event.lastMoveUci)
                // The move in proper notation, when the previous position is known.
                val played = event.lastMoveUci?.let { Notation.fromUci(game.board, it) }
                val san = played?.let { runCatching { Notation.toSan(game.board, it) }.getOrNull() }
                val shownMove = played ?: event.lastMoveUci?.let { runCatching { Move.fromUci(it) }.getOrNull() }
                _tv.value = current.copy(
                    offline = false,
                    game = game.copy(
                        board = board,
                        lastMove = shownMove,
                        whiteSeconds = event.whiteSeconds ?: game.whiteSeconds,
                        blackSeconds = event.blackSeconds ?: game.blackSeconds,
                        sans = if (san != null) (game.sans + san).takeLast(MAX_SANS) else game.sans
                    )
                )
            }
        }
    }

    private var broadcastsLoadedAt = 0L

    /** Fetches the tournament list; a list younger than a few minutes is kept as it is. */
    /** The moves played before the stream joined the game, and its opening. */
    private fun loadMoves(gameId: String) {
        viewModelScope.launch {
            val moves = try {
                LichessApi.gameMoves(gameId)
            } catch (e: CancellationException) {
                throw e
            } catch (ignored: Exception) {
                return@launch
            }
            val game = _tv.value.game ?: return@launch
            if (game.gameId != gameId) return@launch
            // Moves that arrived on the stream meanwhile are already part of the export.
            val sans = if (moves.sans.size >= game.sans.size) moves.sans else game.sans
            _tv.value = _tv.value.copy(game = game.copy(sans = sans.takeLast(MAX_SANS), openingName = moves.openingName))
        }
    }

    fun loadBroadcasts() {
        val now = System.currentTimeMillis()
        if (_broadcasts.value.loaded && !_broadcasts.value.offline && now - broadcastsLoadedAt < BROADCASTS_TTL_MS) return
        viewModelScope.launch {
            LichessLive.awaitVisible()
            try {
                val items = LichessApi.topBroadcasts()
                _broadcasts.value = BroadcastListState(items = items.take(MAX_BROADCASTS), loaded = true)
                broadcastsLoadedAt = System.currentTimeMillis()
            } catch (e: CancellationException) {
                throw e
            } catch (ignored: Exception) {
                _broadcasts.value = _broadcasts.value.copy(loaded = true, offline = true)
            }
        }
    }

    /** Follows a round: its games are fetched again every few seconds while it is open. */
    fun openRound(summary: BroadcastSummary) {
        if (_round.value.summary?.roundId == summary.roundId && roundJob?.isActive == true) return
        roundJob?.cancel()
        _round.value = RoundState(summary = summary)
        roundJob = viewModelScope.launch {
            while (true) {
                LichessLive.awaitVisible()
                try {
                    val games = LichessApi.roundGames(summary)
                    _round.value = _round.value.copy(games = games, loaded = true, offline = false)
                } catch (e: CancellationException) {
                    throw e
                } catch (ignored: Exception) {
                    _round.value = _round.value.copy(loaded = true, offline = true)
                }
                delay(if (summary.ongoing) ROUND_REFRESH_MS else ROUND_REFRESH_IDLE_MS)
            }
        }
    }

    fun selectGame(id: String) {
        _round.value = _round.value.copy(selectedId = id)
    }

    override fun onCleared() {
        tvJob?.cancel()
        roundJob?.cancel()
    }

    private class PausedException : Exception()

    companion object {
        private const val MAX_SANS = 400
        private const val MAX_BROADCASTS = 8
        private const val ROUND_REFRESH_MS = 8_000L
        private const val ROUND_REFRESH_IDLE_MS = 60_000L
        private const val BROADCASTS_TTL_MS = 5 * 60_000L

        /**
         * A board from a Lichess FEN. Streams may send only the piece placement, so the side to
         * move is worked out from the last move when it is missing.
         */
        fun boardOf(fen: String, lastMoveUci: String?): Board {
            val parts = fen.trim().split(" ")
            if (parts.size >= 2) return Board.fromFen(fen)
            val moved = lastMoveUci?.takeIf { it.length >= 4 }?.let {
                val placed = Board.fromFen("${parts[0]} w - - 0 1")
                placed.pieceAt(Move.squareFromName(it.substring(2, 4)))?.color
            }
            val side = if (moved == PieceColor.WHITE) "b" else "w"
            return Board.fromFen("${parts[0]} $side - - 0 1")
        }
    }
}

/** Whether the app is on screen and the live games are wanted; set by the activity and settings. */
object LichessLive {
    val visible = MutableStateFlow(false)

    suspend fun awaitVisible() {
        visible.first { it }
    }
}

/** The switch in Appearance: live games from Lichess on the home screen. On by default. */
object LichessSettings {
    private const val PREFS = "lichess_live"
    private const val KEY = "enabled"

    fun enabled(context: android.content.Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).getBoolean(KEY, true)

    fun setEnabled(context: android.content.Context, value: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putBoolean(KEY, value).apply()
        LichessLive.visible.value = value
    }
}
