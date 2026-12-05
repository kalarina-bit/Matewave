package cc.skysparkle.matewave.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.engine.PieceType

/**
 * Piece pictures, white and black, in PieceType order: pawn, knight, bishop, rook, queen, king.
 * [stepsToUnlock] is how many finished steps of the learning path open the set; 0 means always open.
 */
enum class PieceSet(val titleRes: Int, val stepsToUnlock: Int, private val white: IntArray, private val black: IntArray) {
    CLASSIC(
        R.string.piece_set_classic,
        0,
        intArrayOf(
            R.drawable.piece_classic_white_pawn, R.drawable.piece_classic_white_knight, R.drawable.piece_classic_white_bishop,
            R.drawable.piece_classic_white_rook, R.drawable.piece_classic_white_queen, R.drawable.piece_classic_white_king
        ),
        intArrayOf(
            R.drawable.piece_classic_black_pawn, R.drawable.piece_classic_black_knight, R.drawable.piece_classic_black_bishop,
            R.drawable.piece_classic_black_rook, R.drawable.piece_classic_black_queen, R.drawable.piece_classic_black_king
        )
    ),
    CLEAN(
        R.string.piece_set_clean,
        0,
        intArrayOf(
            R.drawable.piece_clean_white_pawn, R.drawable.piece_clean_white_knight, R.drawable.piece_clean_white_bishop,
            R.drawable.piece_clean_white_rook, R.drawable.piece_clean_white_queen, R.drawable.piece_clean_white_king
        ),
        intArrayOf(
            R.drawable.piece_clean_black_pawn, R.drawable.piece_clean_black_knight, R.drawable.piece_clean_black_bishop,
            R.drawable.piece_clean_black_rook, R.drawable.piece_clean_black_queen, R.drawable.piece_clean_black_king
        )
    ),
    MINIMAL(
        R.string.piece_set_minimal,
        0,
        intArrayOf(
            R.drawable.piece_minimal_white_pawn, R.drawable.piece_minimal_white_knight, R.drawable.piece_minimal_white_bishop,
            R.drawable.piece_minimal_white_rook, R.drawable.piece_minimal_white_queen, R.drawable.piece_minimal_white_king
        ),
        intArrayOf(
            R.drawable.piece_minimal_black_pawn, R.drawable.piece_minimal_black_knight, R.drawable.piece_minimal_black_bishop,
            R.drawable.piece_minimal_black_rook, R.drawable.piece_minimal_black_queen, R.drawable.piece_minimal_black_king
        )
    ),
    AMBER(
        R.string.piece_set_amber,
        2,
        intArrayOf(
            R.drawable.piece_amber_white_pawn, R.drawable.piece_amber_white_knight, R.drawable.piece_amber_white_bishop,
            R.drawable.piece_amber_white_rook, R.drawable.piece_amber_white_queen, R.drawable.piece_amber_white_king
        ),
        intArrayOf(
            R.drawable.piece_amber_black_pawn, R.drawable.piece_amber_black_knight, R.drawable.piece_amber_black_bishop,
            R.drawable.piece_amber_black_rook, R.drawable.piece_amber_black_queen, R.drawable.piece_amber_black_king
        )
    ),
    PIXEL(
        R.string.piece_set_pixel,
        5,
        intArrayOf(
            R.drawable.piece_pixel_white_pawn, R.drawable.piece_pixel_white_knight, R.drawable.piece_pixel_white_bishop,
            R.drawable.piece_pixel_white_rook, R.drawable.piece_pixel_white_queen, R.drawable.piece_pixel_white_king
        ),
        intArrayOf(
            R.drawable.piece_pixel_black_pawn, R.drawable.piece_pixel_black_knight, R.drawable.piece_pixel_black_bishop,
            R.drawable.piece_pixel_black_rook, R.drawable.piece_pixel_black_queen, R.drawable.piece_pixel_black_king
        )
    ),
    PASTEL(
        R.string.piece_set_pastel,
        9,
        intArrayOf(
            R.drawable.piece_pastel_white_pawn, R.drawable.piece_pastel_white_knight, R.drawable.piece_pastel_white_bishop,
            R.drawable.piece_pastel_white_rook, R.drawable.piece_pastel_white_queen, R.drawable.piece_pastel_white_king
        ),
        intArrayOf(
            R.drawable.piece_pastel_black_pawn, R.drawable.piece_pastel_black_knight, R.drawable.piece_pastel_black_bishop,
            R.drawable.piece_pastel_black_rook, R.drawable.piece_pastel_black_queen, R.drawable.piece_pastel_black_king
        )
    ),
    INK(
        R.string.piece_set_ink,
        14,
        intArrayOf(
            R.drawable.piece_ink_white_pawn, R.drawable.piece_ink_white_knight, R.drawable.piece_ink_white_bishop,
            R.drawable.piece_ink_white_rook, R.drawable.piece_ink_white_queen, R.drawable.piece_ink_white_king
        ),
        intArrayOf(
            R.drawable.piece_ink_black_pawn, R.drawable.piece_ink_black_knight, R.drawable.piece_ink_black_bishop,
            R.drawable.piece_ink_black_rook, R.drawable.piece_ink_black_queen, R.drawable.piece_ink_black_king
        )
    ),
    GILDED(
        R.string.piece_set_gilded,
        20,
        intArrayOf(
            R.drawable.piece_gilded_white_pawn, R.drawable.piece_gilded_white_knight, R.drawable.piece_gilded_white_bishop,
            R.drawable.piece_gilded_white_rook, R.drawable.piece_gilded_white_queen, R.drawable.piece_gilded_white_king
        ),
        intArrayOf(
            R.drawable.piece_gilded_black_pawn, R.drawable.piece_gilded_black_knight, R.drawable.piece_gilded_black_bishop,
            R.drawable.piece_gilded_black_rook, R.drawable.piece_gilded_black_queen, R.drawable.piece_gilded_black_king
        )
    ),
    WAVE(
        R.string.piece_set_wave,
        27,
        intArrayOf(
            R.drawable.piece_wave_white_pawn, R.drawable.piece_wave_white_knight, R.drawable.piece_wave_white_bishop,
            R.drawable.piece_wave_white_rook, R.drawable.piece_wave_white_queen, R.drawable.piece_wave_white_king
        ),
        intArrayOf(
            R.drawable.piece_wave_black_pawn, R.drawable.piece_wave_black_knight, R.drawable.piece_wave_black_bishop,
            R.drawable.piece_wave_black_rook, R.drawable.piece_wave_black_queen, R.drawable.piece_wave_black_king
        )
    ),
    DECO(
        R.string.piece_set_deco,
        35,
        intArrayOf(
            R.drawable.piece_deco_white_pawn, R.drawable.piece_deco_white_knight, R.drawable.piece_deco_white_bishop,
            R.drawable.piece_deco_white_rook, R.drawable.piece_deco_white_queen, R.drawable.piece_deco_white_king
        ),
        intArrayOf(
            R.drawable.piece_deco_black_pawn, R.drawable.piece_deco_black_knight, R.drawable.piece_deco_black_bishop,
            R.drawable.piece_deco_black_rook, R.drawable.piece_deco_black_queen, R.drawable.piece_deco_black_king
        )
    );

    fun res(type: PieceType, color: PieceColor): Int =
        (if (color == PieceColor.WHITE) white else black)[type.ordinal]
}

/** The chosen piece set; every board and piece picture follows it at once. */
object PieceSetState {
    private const val PREFS = "board_appearance"
    private const val KEY = "piece_set"

    var current by mutableStateOf(PieceSet.CLASSIC)
        private set

    /** Reads the saved set; call once before the first frame. */
    fun load(context: Context) {
        PieceSetRewards.load(context)
        val saved = prefs(context).getString(KEY, null)
        current = PieceSet.entries.firstOrNull { it.name == saved && PieceSetRewards.isUnlocked(it) } ?: PieceSet.CLASSIC
    }

    fun select(context: Context, set: PieceSet) {
        if (!PieceSetRewards.isUnlocked(set)) return
        prefs(context).edit().putString(KEY, set.name).apply()
        current = set
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

/**
 * Piece sets earned on the learning path. The best step count ever reached is kept, so a set
 * once opened stays open.
 */
object PieceSetRewards {
    private const val PREFS = "piece_set_rewards"
    private const val KEY_STEPS = "steps_done"

    var stepsDone by mutableIntStateOf(0)
        private set

    fun load(context: Context) {
        stepsDone = prefs(context).getInt(KEY_STEPS, 0)
    }

    fun isUnlocked(set: PieceSet): Boolean = stepsDone >= set.stepsToUnlock

    /** The set opened next and how many steps it needs, or null once all are open. */
    fun nextLocked(): PieceSet? = PieceSet.entries.filter { !isUnlocked(it) }.minByOrNull { it.stepsToUnlock }

    /** Records the finished steps and returns the sets this opened, in order. */
    fun update(context: Context, steps: Int): List<PieceSet> {
        if (steps <= stepsDone) return emptyList()
        val before = stepsDone
        stepsDone = steps
        prefs(context).edit().putInt(KEY_STEPS, steps).apply()
        return PieceSet.entries.filter { it.stepsToUnlock in (before + 1)..steps }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
