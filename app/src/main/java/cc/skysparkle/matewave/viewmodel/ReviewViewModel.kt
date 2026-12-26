package cc.skysparkle.matewave.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cc.skysparkle.matewave.analysis.GameReview
import cc.skysparkle.matewave.analysis.ReviewAnalyzer
import cc.skysparkle.matewave.analysis.ReviewSource
import cc.skysparkle.matewave.data.GameHistory
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.openings.OpeningBook
import cc.skysparkle.matewave.training.MistakeBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Runs the review of one game at a time: the one just played, or one from the game history. */
class ReviewViewModel(app: Application) : AndroidViewModel(app) {
    private val _review = MutableStateFlow<GameReview?>(null)
    val review: StateFlow<GameReview?> = _review

    private var job: Job? = null
    private var currentKey: String? = null

    /** Starts the review of [source]; the same game asked for again keeps its progress. */
    fun open(source: ReviewSource) {
        if (source.key.isNotEmpty() && source.key == currentKey && _review.value != null) return
        job?.cancel()
        currentKey = source.key
        _review.value = null
        val analyzer = ReviewAnalyzer(source) { OpeningBook.bookDepth(it) }
        val context = getApplication<Application>()
        job = viewModelScope.launch {
            // Positions Lichess has already analysed deeply come from its cloud, when online.
            // The cloud mostly knows openings: after two misses in a row the rest is left to
            // Stockfish, so a long game does not send dozens of requests to Lichess.
            var misses = 0
            val cloud: suspend (cc.skysparkle.matewave.engine.Board) -> cc.skysparkle.matewave.analysis.PositionScore? = { board ->
                if (misses >= 2) {
                    null
                } else {
                    cc.skysparkle.matewave.lichess.LichessCloud.score(context, board).also { if (it == null) misses++ else misses = 0 }
                }
            }
            analyzer.run(cloud) { _review.value = it }
            _review.value?.let { review -> withContext(Dispatchers.IO) { learnFrom(source, review) } }
        }
    }

    /** The player's misses go to the mistakes to work on, and their accuracy to the statistics. */
    private fun learnFrom(source: ReviewSource, review: GameReview) {
        val side = source.mySide ?: return
        val context = getApplication<Application>()
        MistakeBook.collect(context, side, review.boards, review.moves, review.bestMoves, review.marks)
        val accuracy = (if (side == PieceColor.WHITE) review.whiteAccuracy else review.blackAccuracy) ?: return
        if (source.key.startsWith(HISTORY_KEY)) {
            GameHistory.update(context, source.key.removePrefix(HISTORY_KEY)) { it.copy(accuracy = accuracy) }
        }
    }

    companion object {
        /** Key prefix of a game opened from "My games"; the rest is its id there. */
        const val HISTORY_KEY = "history:"
    }
}
