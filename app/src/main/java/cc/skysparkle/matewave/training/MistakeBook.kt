package cc.skysparkle.matewave.training

import android.content.Context
import cc.skysparkle.matewave.analysis.MoveMark
import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.Move
import cc.skysparkle.matewave.engine.Notation
import cc.skysparkle.matewave.engine.PieceColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** A position from the player's own game where they missed the best move. */
data class Mistake(
    val fen: String,
    /** The move played in the game and Stockfish's move, in UCI. */
    val played: String,
    val best: String,
    val addedAt: Long
)

/**
 * The player's own mistakes, found by Stockfish during a game or in its review, kept as positions
 * to solve again. A position leaves the book once it is solved without help.
 */
object MistakeBook {
    private const val PREFS = "mistakes"
    private const val KEY = "list"
    private const val KEY_FIXED = "fixed"
    internal const val LIMIT = 200

    private val WORTH_REPEATING = setOf(MoveMark.MISTAKE, MoveMark.BLUNDER, MoveMark.MISS)

    private val _entries = MutableStateFlow<List<Mistake>>(emptyList())
    val entries: StateFlow<List<Mistake>> = _entries

    @Volatile private var loaded = false

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            _entries.value = read(prefs(context).getString(KEY, null).orEmpty())
            loaded = true
        }
    }

    /** How many mistakes were solved so far. */
    fun fixed(context: Context): Int = prefs(context).getInt(KEY_FIXED, 0)

    /** Adds what [side] missed in a game that is over. The same position is kept once. */
    fun collect(
        context: Context,
        side: PieceColor,
        boards: List<Board>,
        moves: List<Move>,
        bestMoves: List<String?>,
        marks: List<MoveMark?>
    ) = save(context) { merge(it, find(side, boards, moves, bestMoves, marks, System.currentTimeMillis())) }

    fun solved(context: Context, mistake: Mistake) {
        save(context) { list -> list.filter { it.fen != mistake.fen } }
        prefs(context).edit().putInt(KEY_FIXED, fixed(context) + 1).apply()
    }

    /** Not solved this time: the position goes to the end of the queue. */
    fun postpone(context: Context, mistake: Mistake) =
        save(context) { list -> list.filter { it.fen != mistake.fen } + mistake }

    private fun save(context: Context, change: (List<Mistake>) -> List<Mistake>) {
        load(context)
        synchronized(this) {
            val list = change(_entries.value)
            if (list == _entries.value) return
            _entries.value = list
            prefs(context).edit().putString(KEY, write(list)).apply()
        }
    }

    internal fun find(
        side: PieceColor,
        boards: List<Board>,
        moves: List<Move>,
        bestMoves: List<String?>,
        marks: List<MoveMark?>,
        now: Long
    ): List<Mistake> = moves.indices.mapNotNull { i ->
        val board = boards.getOrNull(i) ?: return@mapNotNull null
        val best = bestMoves.getOrNull(i) ?: return@mapNotNull null
        val played = moves[i].toUci()
        if (board.sideToMove != side || marks.getOrNull(i) !in WORTH_REPEATING || best == played) return@mapNotNull null
        if (Notation.fromUci(board, best) == null) return@mapNotNull null
        Mistake(board.toFen(), played, best, now)
    }

    /** New ones first; the oldest are dropped beyond [LIMIT]. */
    internal fun merge(old: List<Mistake>, new: List<Mistake>): List<Mistake> {
        val known = old.mapTo(HashSet()) { positionOf(it.fen) }
        return (new.filter { known.add(positionOf(it.fen)) } + old).take(LIMIT)
    }

    /** The position without its move counters: the same mistake in two games is one to learn. */
    private fun positionOf(fen: String): String = fen.split(' ').take(4).joinToString(" ")

    internal fun write(list: List<Mistake>): String = JSONArray().apply {
        for (m in list) put(JSONObject().put("fen", m.fen).put("played", m.played).put("best", m.best).put("at", m.addedAt))
    }.toString()

    internal fun read(text: String): List<Mistake> = runCatching {
        val array = JSONArray(text)
        (0 until array.length()).mapNotNull { i ->
            val o = array.getJSONObject(i)
            val board = runCatching { Board.fromFen(o.getString("fen")) }.getOrNull() ?: return@mapNotNull null
            val best = o.getString("best")
            if (Notation.fromUci(board, best) == null) null
            else Mistake(o.getString("fen"), o.getString("played"), best, o.optLong("at"))
        }
    }.getOrDefault(emptyList())
}
