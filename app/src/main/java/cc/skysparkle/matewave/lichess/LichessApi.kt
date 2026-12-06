package cc.skysparkle.matewave.lichess

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

data class LichessPlayer(val name: String, val title: String?, val rating: Int?)

sealed interface TvEvent {
    /** A new game is shown on the channel. */
    data class Featured(
        val gameId: String,
        val blackAtBottom: Boolean,
        val white: LichessPlayer,
        val black: LichessPlayer,
        val whiteSeconds: Int?,
        val blackSeconds: Int?,
        val fen: String
    ) : TvEvent

    /** A move was played in the shown game. */
    data class Position(
        val fen: String,
        val lastMoveUci: String?,
        val whiteSeconds: Int?,
        val blackSeconds: Int?
    ) : TvEvent
}

/** One round of a tournament broadcast, as listed on the home screen. */
data class BroadcastSummary(
    val tourName: String,
    val tourSlug: String,
    val roundId: String,
    val roundName: String,
    val roundSlug: String,
    val ongoing: Boolean,
    val finished: Boolean,
    val startsAt: Long?
)

data class BroadcastGame(
    val id: String,
    val white: LichessPlayer,
    val black: LichessPlayer,
    val whiteClockMillis: Long?,
    val blackClockMillis: Long?,
    val fen: String,
    val lastMoveUci: String?,
    /** Seconds the side to move has been thinking, when the game is live. */
    val thinkSeconds: Int?,
    /** "*" while the game goes on, otherwise the result such as "1-0" or "½-½". */
    val status: String
)

/** The moves so far and the opening of a game shown on TV, from the game export. */
data class GameMoves(val sans: List<String>, val openingName: String?)

/**
 * The few public Lichess endpoints the app uses: TV channels, game export and tournament broadcasts.
 * None needs an account; everything is read only.
 */
object LichessApi {
    const val BEST_CHANNEL = "best"
    val TV_CHANNELS = listOf(BEST_CHANNEL, "bullet", "blitz", "rapid", "classical", "chess960")

    private const val BASE = "https://lichess.org"
    private const val USER_AGENT = "Matewave (Android chess app; https://github.com/kalarina-bit/Matewave)"

    private fun connect(path: String, accept: String, readTimeoutMs: Int): HttpsURLConnection {
        val conn = URL(BASE + path).openConnection() as HttpsURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = readTimeoutMs
        conn.setRequestProperty("Accept", accept)
        conn.setRequestProperty("User-Agent", USER_AGENT)
        return conn
    }

    private suspend fun getJson(path: String): String = withContext(Dispatchers.IO) {
        val conn = connect(path, "application/json", 15_000)
        try {
            if (conn.responseCode != 200) throw IOException("HTTP ${conn.responseCode}")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * The games of a TV channel, as an endless stream: a [TvEvent.Featured] whenever a new game
     * starts, then a [TvEvent.Position] after every move. Ends with an exception when the
     * connection drops; the caller reconnects.
     */
    fun tvFeed(channel: String): Flow<TvEvent> = flow {
        val path = if (channel == BEST_CHANNEL) "/api/tv/feed" else "/api/tv/$channel/feed"
        val conn = connect(path, "application/x-ndjson", 30_000)
        // A blocked read only ends when the connection is closed, so close it on cancel.
        val handle = currentCoroutineContext()[Job]?.invokeOnCompletion { conn.disconnect() }
        try {
            if (conn.responseCode != 200) throw IOException("HTTP ${conn.responseCode}")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) continue
                    parseTvEvent(line)?.let { emit(it) }
                }
            }
        } finally {
            handle?.dispose()
            conn.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    /** All moves played so far in a game, so a TV game joined midway shows its whole move list. */
    suspend fun gameMoves(gameId: String): GameMoves {
        val root = JSONObject(getJson("/game/export/${enc(gameId)}?moves=true&clocks=false&evals=false&opening=true"))
        val moves = root.str("moves")?.split(" ")?.filter { it.isNotBlank() }.orEmpty()
        return GameMoves(moves, root.optJSONObject("opening")?.str("name"))
    }

    /** Ongoing rounds first, then the next ones to start. */
    suspend fun topBroadcasts(): List<BroadcastSummary> {
        val root = JSONObject(getJson("/api/broadcast/top"))
        val active = parseSummaries(root.optJSONArray("active"))
        val upcoming = parseSummaries(root.optJSONArray("upcoming"))
        return (active + upcoming).distinctBy { it.roundId }
    }

    suspend fun roundGames(summary: BroadcastSummary): List<BroadcastGame> {
        val path = "/api/broadcast/${enc(summary.tourSlug)}/${enc(summary.roundSlug)}/${enc(summary.roundId)}"
        val root = JSONObject(getJson(path))
        val games = root.optJSONArray("games") ?: return emptyList()
        return (0 until games.length()).mapNotNull { i -> games.optJSONObject(i)?.let(::parseGame) }
    }

    private fun enc(s: String): String = URLEncoder.encode(s.ifEmpty { "-" }, "UTF-8")

    private fun parseTvEvent(line: String): TvEvent? {
        val obj = runCatching { JSONObject(line) }.getOrNull() ?: return null
        val d = obj.optJSONObject("d") ?: return null
        return when (obj.str("t")) {
            "featured" -> {
                val players = d.optJSONArray("players") ?: return null
                var white: Pair<LichessPlayer, Int?>? = null
                var black: Pair<LichessPlayer, Int?>? = null
                for (i in 0 until players.length()) {
                    val p = players.optJSONObject(i) ?: continue
                    val user = p.optJSONObject("user")
                    val player = LichessPlayer(
                        name = user?.str("name") ?: "?",
                        title = user?.str("title"),
                        rating = p.intOrNull("rating")
                    )
                    if (p.str("color") == "black") black = player to p.intOrNull("seconds")
                    else white = player to p.intOrNull("seconds")
                }
                TvEvent.Featured(
                    gameId = d.str("id") ?: return null,
                    blackAtBottom = d.str("orientation") == "black",
                    white = white?.first ?: LichessPlayer("?", null, null),
                    black = black?.first ?: LichessPlayer("?", null, null),
                    whiteSeconds = white?.second,
                    blackSeconds = black?.second,
                    fen = d.str("fen") ?: return null
                )
            }
            "fen" -> TvEvent.Position(
                fen = d.str("fen") ?: return null,
                lastMoveUci = d.str("lm"),
                whiteSeconds = d.intOrNull("wc"),
                blackSeconds = d.intOrNull("bc")
            )
            else -> null
        }
    }

    private fun parseSummaries(arr: JSONArray?): List<BroadcastSummary> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val entry = arr.optJSONObject(i) ?: return@mapNotNull null
            val tour = entry.optJSONObject("tour") ?: return@mapNotNull null
            val round = entry.optJSONObject("round") ?: entry.optJSONObject("roundToLink") ?: return@mapNotNull null
            BroadcastSummary(
                tourName = tour.str("name") ?: return@mapNotNull null,
                tourSlug = tour.str("slug") ?: "-",
                roundId = round.str("id") ?: return@mapNotNull null,
                roundName = round.str("name").orEmpty(),
                roundSlug = round.str("slug") ?: "-",
                ongoing = round.optBoolean("ongoing", false),
                finished = round.optBoolean("finished", false),
                startsAt = if (round.has("startsAt") && !round.isNull("startsAt")) round.optLong("startsAt") else null
            )
        }
    }

    private fun parseGame(g: JSONObject): BroadcastGame? {
        val players = g.optJSONArray("players")
        fun player(i: Int): Pair<LichessPlayer, Long?> {
            val p = players?.optJSONObject(i) ?: return LichessPlayer("?", null, null) to null
            return LichessPlayer(p.str("name") ?: "?", p.str("title"), p.intOrNull("rating")) to
                (if (p.has("clock") && !p.isNull("clock")) p.optLong("clock") else null)
        }
        val (white, whiteClock) = player(0)
        val (black, blackClock) = player(1)
        return BroadcastGame(
            id = g.str("id") ?: return null,
            white = white,
            black = black,
            whiteClockMillis = whiteClock,
            blackClockMillis = blackClock,
            fen = g.str("fen") ?: return null,
            lastMoveUci = g.str("lastMove"),
            thinkSeconds = g.intOrNull("thinkTime"),
            status = g.str("status") ?: "*"
        )
    }

    private fun JSONObject.str(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun JSONObject.intOrNull(key: String): Int? =
        if (!has(key) || isNull(key)) null else optInt(key)
}
