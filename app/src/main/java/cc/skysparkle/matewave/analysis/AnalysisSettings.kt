package cc.skysparkle.matewave.analysis

import android.content.Context

/** The switch in Appearance: Stockfish marks the moves of a game as it is played. On by default. */
object AnalysisSettings {
    private const val PREFS = "board_appearance"
    private const val KEY = "stockfish_analysis"

    fun enabled(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)

    fun setEnabled(context: Context, value: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY, value).apply()
    }
}
