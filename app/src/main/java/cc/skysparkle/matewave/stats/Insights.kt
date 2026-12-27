package cc.skysparkle.matewave.stats

import cc.skysparkle.matewave.data.HistoryEntry

/** Wins, draws and losses of a group of games. */
data class Tally(val wins: Int = 0, val draws: Int = 0, val losses: Int = 0) {
    val games: Int get() = wins + draws + losses
    /** Points scored out of the points possible, in percent. */
    val score: Int get() = if (games == 0) 0 else Math.round((wins + draws * 0.5f) * 100f / games)

    operator fun plus(result: Double): Tally = when {
        result >= 1.0 -> copy(wins = wins + 1)
        result <= 0.0 -> copy(losses = losses + 1)
        else -> copy(draws = draws + 1)
    }
}

/** What the finished games say about the player. Games played by both sides here do not count. */
data class Insights(
    val total: Tally,
    val white: Tally,
    val black: Tally,
    /** The openings played most, with the score in each. */
    val openings: List<Pair<String, Tally>>,
    val bestStreak: Int,
    val averageMoves: Int,
    /** Accuracy of the reviewed games in percent, oldest first. */
    val accuracy: List<Double>
) {
    companion object {
        private const val OPENINGS = 6
        private const val ACCURACY_GAMES = 20

        fun of(entries: List<HistoryEntry>): Insights {
            val games = entries.filter { it.myScore != null }.sortedBy { it.playedAt }
            fun tally(list: List<HistoryEntry>) = list.fold(Tally()) { t, e -> t + (e.myScore ?: 0.5) }
            var streak = 0
            var best = 0
            for (e in games) {
                streak = if (e.myScore == 1.0) streak + 1 else 0
                best = maxOf(best, streak)
            }
            return Insights(
                total = tally(games),
                white = tally(games.filter { it.myColor == "white" }),
                black = tally(games.filter { it.myColor == "black" }),
                // "Sicilian Defense: Najdorf" counts for the Sicilian Defense
                openings = games.filter { it.opening != null }
                    .groupBy { it.opening.orEmpty().substringBefore(':').trim() }
                    .map { (name, list) -> name to tally(list) }
                    .sortedWith(compareByDescending<Pair<String, Tally>> { it.second.games }.thenBy { it.first })
                    .take(OPENINGS),
                bestStreak = best,
                averageMoves = if (games.isEmpty()) 0 else Math.round(games.sumOf { (it.sans.size + 1) / 2 }.toFloat() / games.size),
                accuracy = games.mapNotNull { it.accuracy }.takeLast(ACCURACY_GAMES)
            )
        }
    }
}
