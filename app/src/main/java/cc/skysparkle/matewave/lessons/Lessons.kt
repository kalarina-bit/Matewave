package cc.skysparkle.matewave.lessons

import androidx.annotation.StringRes
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.engine.Move

/** What the learner has to do to finish a step. */
sealed interface LessonGoal {
    /** Move a piece to one of these squares. The squares are ringed on the board unless [marked] is false. */
    data class Reach(val squares: Set<Int>, val marked: Boolean = true) : LessonGoal

    /** Castle. The ring shows where the king ends up. */
    data class Castle(val kingTarget: Int) : LessonGoal

    /** Play a move that gives check. */
    data object Check : LessonGoal

    /** Play a move that checkmates. */
    data object Checkmate : LessonGoal

    /** Play a move that leaves the opponent in stalemate. */
    data object Stalemate : LessonGoal

    /**
     * Collect every star by moving the same side again and again (the opponent never moves).
     * Fails after [maxMoves] moves, so the learner has to look for the short way.
     */
    data class Collect(val stars: Set<Int>, val maxMoves: Int) : LessonGoal
}

/**
 * Shown when the learner plays a typical wrong move to [to]: the teacher explains it and
 * an arrow marks the move. [extraFrom] and [extraTo] add a second arrow, e.g. the reply.
 */
data class WrongHint(
    val to: Int,
    @StringRes val textRes: Int,
    val extraFrom: Int? = null,
    val extraTo: Int? = null
)

/** The four parts of the learning path. */
enum class LearnSection { PLAY, BEGINNER, INTERMEDIATE, ADVANCED }

/**
 * One position with a short text. A step without a [goal] is an explanation: the learner can
 * tap pieces and try moves, and continues whenever they like.
 */
data class LessonStep(
    val fen: String,
    @StringRes val textRes: Int,
    val goal: LessonGoal? = null,
    val hints: List<WrongHint> = emptyList()
)

data class Lesson(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    val steps: List<LessonStep>,
    /** Show the square names on the board whatever the appearance setting says. */
    val forceCoordinates: Boolean = false,
    val section: LearnSection = LearnSection.PLAY
)

/** The built-in lessons for beginners. All positions and texts are original. */
object Lessons {
    private fun sq(name: String): Int = Move.squareFromName(name)

    private fun reach(vararg squares: String): LessonGoal = LessonGoal.Reach(squares.map { sq(it) }.toSet())

    private fun collect(maxMoves: Int, vararg stars: String): LessonGoal =
        LessonGoal.Collect(stars.map { sq(it) }.toSet(), maxMoves)

    private const val START = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
    private const val QUEEN_STALEMATE = "7k/8/5K2/8/8/8/8/6Q1 w - - 0 1"

    val all: List<Lesson> = listOf(
        Lesson(
            id = "board",
            titleRes = R.string.lesson_board_title,
            summaryRes = R.string.lesson_board_summary,
            forceCoordinates = true,
            steps = listOf(
                LessonStep(START, R.string.lesson_board_1),
                LessonStep(START, R.string.lesson_board_2, LessonGoal.Reach(setOf(sq("e4")), marked = false)),
                LessonStep(START, R.string.lesson_board_3, LessonGoal.Reach(setOf(sq("f3")), marked = false))
            )
        ),
        Lesson(
            id = "king",
            titleRes = R.string.lesson_king_title,
            summaryRes = R.string.lesson_king_summary,
            steps = listOf(
                LessonStep("8/8/8/8/4K3/8/8/k7 w - - 0 1", R.string.lesson_king_1),
                LessonStep("8/8/8/8/4K3/8/8/k7 w - - 0 1", R.string.lesson_king_2, reach("d5")),
                LessonStep("k7/8/8/8/8/4K3/8/8 w - - 0 1", R.string.lesson_king_3, reach("f4"))
            )
        ),
        Lesson(
            id = "queen",
            titleRes = R.string.lesson_queen_title,
            summaryRes = R.string.lesson_queen_summary,
            steps = listOf(
                LessonStep("k7/8/8/8/3Q4/8/8/K7 w - - 0 1", R.string.lesson_queen_1),
                LessonStep("k7/8/8/8/3Q4/8/8/K7 w - - 0 1", R.string.lesson_queen_2, reach("g4")),
                LessonStep("k7/8/8/8/3Q4/8/8/K7 w - - 0 1", R.string.lesson_queen_3, reach("g7")),
                LessonStep("7k/8/8/7p/8/8/8/K2Q4 w - - 0 1", R.string.lesson_queen_4, reach("h5")),
                LessonStep("k7/8/8/8/3Q4/8/8/K7 w - - 0 1", R.string.lesson_queen_5, collect(2, "g4", "g7"))
            )
        ),
        Lesson(
            id = "rook",
            titleRes = R.string.lesson_rook_title,
            summaryRes = R.string.lesson_rook_summary,
            steps = listOf(
                LessonStep("k7/8/8/8/3R4/8/8/K7 w - - 0 1", R.string.lesson_rook_1),
                LessonStep("k7/8/8/8/3R4/8/8/K7 w - - 0 1", R.string.lesson_rook_2, reach("h4")),
                LessonStep("7k/8/8/8/R6p/8/8/K7 w - - 0 1", R.string.lesson_rook_3, reach("h4"))
            )
        ),
        Lesson(
            id = "bishop",
            titleRes = R.string.lesson_bishop_title,
            summaryRes = R.string.lesson_bishop_summary,
            steps = listOf(
                LessonStep("k7/8/8/8/3B4/8/8/K7 w - - 0 1", R.string.lesson_bishop_1),
                LessonStep("k7/8/8/8/3B4/8/8/K7 w - - 0 1", R.string.lesson_bishop_2, reach("h8")),
                LessonStep("7k/8/8/6n1/8/8/8/K1B5 w - - 0 1", R.string.lesson_bishop_3, reach("g5"))
            )
        ),
        Lesson(
            id = "knight",
            titleRes = R.string.lesson_knight_title,
            summaryRes = R.string.lesson_knight_summary,
            steps = listOf(
                LessonStep("k7/8/8/2PPP3/2PNP3/2PPP3/8/K7 w - - 0 1", R.string.lesson_knight_1),
                LessonStep("k7/8/8/2PPP3/2PNP3/2PPP3/8/K7 w - - 0 1", R.string.lesson_knight_2, reach("f3")),
                LessonStep("7k/8/8/8/8/8/5p2/K6N w - - 0 1", R.string.lesson_knight_3, reach("f2")),
                LessonStep("7k/8/8/8/8/8/8/K5N1 w - - 0 1", R.string.lesson_knight_4, collect(2, "f3", "d4"))
            )
        ),
        Lesson(
            id = "pawn",
            titleRes = R.string.lesson_pawn_title,
            summaryRes = R.string.lesson_pawn_summary,
            steps = listOf(
                LessonStep("k7/8/8/8/8/8/4P3/K7 w - - 0 1", R.string.lesson_pawn_1),
                LessonStep("k7/8/8/8/8/8/4P3/K7 w - - 0 1", R.string.lesson_pawn_2, reach("e4")),
                LessonStep("k7/8/8/3pp3/4P3/8/8/K7 w - - 0 1", R.string.lesson_pawn_3, reach("d5"))
            )
        ),
        Lesson(
            id = "check",
            titleRes = R.string.lesson_check_title,
            summaryRes = R.string.lesson_check_summary,
            steps = listOf(
                LessonStep("6k1/8/8/8/8/8/8/R3K3 w - - 0 1", R.string.lesson_check_1),
                LessonStep("6k1/8/8/8/8/8/8/R3K3 w - - 0 1", R.string.lesson_check_2, LessonGoal.Check),
                LessonStep(
                    "4k3/8/8/8/8/8/4r3/4K3 w - - 0 1", R.string.lesson_check_3, reach("e2"),
                    hints = listOf(
                        WrongHint(sq("d1"), R.string.lesson_hint_check_run, sq("e2"), sq("d1")),
                        WrongHint(sq("f1"), R.string.lesson_hint_check_run, sq("e2"), sq("f1"))
                    )
                )
            )
        ),
        Lesson(
            id = "checkmate",
            titleRes = R.string.lesson_mate_title,
            summaryRes = R.string.lesson_mate_summary,
            steps = listOf(
                LessonStep("6k1/5ppp/8/8/8/8/8/R3K3 w - - 0 1", R.string.lesson_mate_1),
                LessonStep("6k1/5ppp/8/8/8/8/8/R3K3 w - - 0 1", R.string.lesson_mate_2, LessonGoal.Checkmate),
                LessonStep(
                    "7k/8/6K1/8/8/8/Q7/8 w - - 0 1", R.string.lesson_mate_3, LessonGoal.Checkmate,
                    hints = listOf(WrongHint(sq("h2"), R.string.lesson_hint_mate_escape, sq("h8"), sq("g8")))
                )
            )
        ),
        Lesson(
            id = "special",
            titleRes = R.string.lesson_special_title,
            summaryRes = R.string.lesson_special_summary,
            steps = listOf(
                LessonStep("4k3/8/8/8/8/8/8/R3K2R w KQ - 0 1", R.string.lesson_special_1, LessonGoal.Castle(sq("g1"))),
                LessonStep("k7/8/8/3pP3/8/8/8/K7 w - d6 0 1", R.string.lesson_special_2, reach("d6")),
                LessonStep("k7/4P3/8/8/8/8/8/K7 w - - 0 1", R.string.lesson_special_3, reach("e8"))
            )
        ),
        Lesson(
            id = "draw",
            titleRes = R.string.lesson_draw_title,
            summaryRes = R.string.lesson_draw_summary,
            steps = listOf(
                LessonStep(QUEEN_STALEMATE, R.string.lesson_draw_1),
                LessonStep(QUEEN_STALEMATE, R.string.lesson_draw_2, LessonGoal.Stalemate),
                LessonStep(
                    QUEEN_STALEMATE, R.string.lesson_draw_3, LessonGoal.Checkmate,
                    hints = listOf(WrongHint(sq("g6"), R.string.lesson_hint_draw_stalemate))
                )
            )
        )
    )

    fun byId(id: String): Lesson? = all.firstOrNull { it.id == id }
}
