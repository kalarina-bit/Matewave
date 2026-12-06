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

    /** Play exactly this move, given in UCI (a puzzle: the key move of a combination). */
    data class BestMove(val uci: String) : LessonGoal

    /** Give check within [maxMoves] moves; the opponent does not move in between. */
    data class CheckIn(val maxMoves: Int) : LessonGoal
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
    val hints: List<WrongHint> = emptyList(),
    /** The right move in UCI; after several wrong tries it is shown with an arrow. */
    val solution: String? = null,
    /** Said by the teacher once the step is solved: why the move works. */
    @StringRes val doneRes: Int? = null
)

data class Lesson(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    val steps: List<LessonStep>,
    /** Show the square names on the board whatever the appearance setting says. */
    val forceCoordinates: Boolean = false,
    val section: LearnSection = LearnSection.PLAY,
    /** Practice with real puzzles rather than a lesson that teaches a rule. */
    val practice: Boolean = false
)

/**
 * The built-in lessons and practice sets. Lesson positions and all texts are original; practice
 * positions come from the bundled Lichess puzzle database (CC0).
 */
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
            id = "setup",
            titleRes = R.string.lesson_setup_title,
            summaryRes = R.string.lesson_setup_summary,
            forceCoordinates = true,
            steps = listOf(
                LessonStep(START, R.string.lesson_setup_1),
                LessonStep("rnbqkbnr/pppppppp/8/8/8/R7/8/1NBQKBNR w Kkq - 0 1", R.string.lesson_setup_2, reach("a1")),
                LessonStep("rnbqkbnr/pppppppp/8/8/8/2N5/8/R1BQKBNR w KQkq - 0 1", R.string.lesson_setup_3, reach("b1")),
                LessonStep("rnbqkbnr/pppppppp/8/8/8/3Q4/8/RNB1KBNR w KQkq - 0 1", R.string.lesson_setup_4, reach("d1"))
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
            id = "capture",
            titleRes = R.string.lesson_capture_title,
            summaryRes = R.string.lesson_capture_summary,
            steps = listOf(
                LessonStep("k7/8/8/3p3p/8/8/8/K2R4 w - - 0 1", R.string.lesson_capture_1),
                LessonStep("k7/8/8/3p3p/8/8/8/K2R4 w - - 0 1", R.string.lesson_capture_2, collect(2, "d5", "h5")),
                LessonStep("k7/8/8/6p1/8/4p3/8/K1B5 w - - 0 1", R.string.lesson_capture_3, collect(2, "e3", "g5")),
                LessonStep("k7/8/8/8/3p4/5p2/8/K5N1 w - - 0 1", R.string.lesson_capture_4, collect(2, "f3", "d4"))
            )
        ),
        Lesson(
            id = "protection",
            titleRes = R.string.lesson_protection_title,
            summaryRes = R.string.lesson_protection_summary,
            steps = listOf(
                LessonStep("k7/8/8/8/8/8/K7/4B2r w - - 0 1", R.string.lesson_protection_1),
                LessonStep(
                    "k7/8/8/8/8/8/K7/4B2r w - - 0 1", R.string.lesson_protection_2,
                    LessonGoal.Reach(setOf(sq("a5"), sq("b4"), sq("c3"), sq("d2"), sq("f2"), sq("g3")), marked = false),
                    hints = listOf(WrongHint(sq("h4"), R.string.lesson_hint_protection_unsafe))
                ),
                LessonStep(
                    "k7/1b6/8/8/4N3/8/8/K2R4 w - - 0 1", R.string.lesson_protection_3,
                    LessonGoal.Reach(setOf(sq("e1"), sq("d4")), marked = false),
                    solution = "d1e1"
                )
            )
        ),
        Lesson(
            id = "combat",
            titleRes = R.string.lesson_combat_title,
            summaryRes = R.string.lesson_combat_summary,
            steps = listOf(
                LessonStep("k7/8/4p3/3n4/8/8/8/K2R3b w - - 0 1", R.string.lesson_combat_1),
                LessonStep(
                    "k7/8/4p3/3n4/8/8/8/K2R3b w - - 0 1", R.string.lesson_combat_2, reach("h1"),
                    hints = listOf(WrongHint(sq("d5"), R.string.lesson_hint_combat_protected)), solution = "d1h1"
                ),
                LessonStep(
                    "k7/8/8/8/p7/1b6/P7/K2Q4 w - - 0 1", R.string.lesson_combat_3, LessonGoal.BestMove("a2b3"),
                    hints = listOf(WrongHint(sq("b3"), R.string.lesson_hint_combat_queen))
                )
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
            id = "escape",
            titleRes = R.string.lesson_escape_title,
            summaryRes = R.string.lesson_escape_summary,
            steps = listOf(
                LessonStep("4k3/4r3/8/8/8/8/8/4K3 w - - 0 1", R.string.lesson_escape_1),
                LessonStep(
                    "4k3/4r3/8/8/8/8/8/4K3 w - - 0 1", R.string.lesson_escape_2,
                    LessonGoal.Reach(setOf(sq("d1"), sq("d2"), sq("f1"), sq("f2")), marked = false)
                ),
                LessonStep("r3k3/8/8/8/8/8/1P6/KN6 w - - 0 1", R.string.lesson_escape_3, reach("a3"), solution = "b1a3"),
                LessonStep("4k3/8/8/8/8/5n2/3PPP2/3QKB2 w - - 0 1", R.string.lesson_escape_4, reach("f3"), solution = "e2f3")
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
            id = "practice_mate",
            titleRes = R.string.practice_mate_title,
            summaryRes = R.string.practice_mate_summary,
            section = LearnSection.PLAY,
            practice = true,
            steps = listOf(
                LessonStep(
                    "2rq1rk1/1p1nbp1p/p1b1p1p1/2Pp4/1P1Q4/P3P3/1BB1NPPP/R4RK1 w - - 2 16", R.string.practice_mate_prompt, LessonGoal.Checkmate,
                    solution = "d4g7", doneRes = R.string.practice_mate_1
                ),
                LessonStep(
                    "r4rk1/3q1ppp/2n1bb2/1pp3N1/8/PP2P3/2QP1PPP/R3KB1R w KQ - 0 14", R.string.practice_mate_prompt, LessonGoal.Checkmate,
                    solution = "c2h7", doneRes = R.string.practice_mate_2
                ),
                LessonStep(
                    "4r1k1/p2r2p1/1pn3P1/2pp1P2/8/2P3B1/P1P5/2KRR3 w - - 0 30", R.string.practice_mate_prompt, LessonGoal.Checkmate,
                    solution = "e1e8", doneRes = R.string.practice_mate_3
                )
            )
        ),
        Lesson(
            id = "special",
            titleRes = R.string.lesson_special_title,
            summaryRes = R.string.lesson_special_summary,
            steps = listOf(
                LessonStep("k7/4P3/8/8/8/8/8/K7 w - - 0 1", R.string.lesson_special_3, reach("e8")),
                LessonStep("1k6/6P1/8/8/8/8/8/K7 w - - 0 1", R.string.lesson_special_4, LessonGoal.Check)
            )
        ),
        Lesson(
            id = "castling",
            titleRes = R.string.lesson_castling_title,
            summaryRes = R.string.lesson_castling_summary,
            steps = listOf(
                LessonStep("4k3/8/8/8/8/8/8/R3K2R w KQ - 0 1", R.string.lesson_special_1, LessonGoal.Castle(sq("g1"))),
                LessonStep("4k3/8/8/8/8/8/8/R3K2R w KQ - 0 1", R.string.lesson_castling_2, LessonGoal.Castle(sq("c1"))),
                LessonStep("4k3/8/8/8/2b5/8/8/R3K2R w KQ - 0 1", R.string.lesson_castling_3, LessonGoal.Castle(sq("c1")))
            )
        ),
        Lesson(
            id = "enpassant",
            titleRes = R.string.lesson_enpassant_title,
            summaryRes = R.string.lesson_enpassant_summary,
            steps = listOf(
                LessonStep("k7/8/8/3pP3/8/8/8/K7 w - d6 0 1", R.string.lesson_special_2, reach("d6")),
                LessonStep(
                    "k7/8/8/5pP1/8/8/8/K7 w - f6 0 1", R.string.lesson_enpassant_2, reach("f6"),
                    hints = listOf(WrongHint(sq("g6"), R.string.lesson_hint_enpassant))
                )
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
        ),
        Lesson(
            id = "value",
            titleRes = R.string.lesson_value_title,
            summaryRes = R.string.lesson_value_summary,
            section = LearnSection.BEGINNER,
            steps = listOf(
                LessonStep(START, R.string.lesson_value_1),
                LessonStep(
                    "k7/8/8/2r1p3/8/3N4/8/K7 w - - 0 1", R.string.lesson_value_2, reach("c5"),
                    hints = listOf(WrongHint(sq("e5"), R.string.lesson_hint_value)), solution = "d3c5"
                ),
                LessonStep(
                    "k7/8/1q3n2/8/3B4/8/8/K7 w - - 0 1", R.string.lesson_value_3, reach("b6"),
                    hints = listOf(WrongHint(sq("f6"), R.string.lesson_hint_value)), solution = "d4b6"
                )
            )
        ),
        Lesson(
            id = "checktwo",
            titleRes = R.string.lesson_checktwo_title,
            summaryRes = R.string.lesson_checktwo_summary,
            section = LearnSection.BEGINNER,
            steps = listOf(
                LessonStep("8/8/4k3/8/8/8/8/K5N1 w - - 0 1", R.string.lesson_checktwo_1),
                LessonStep("8/8/4k3/8/8/8/8/K5N1 w - - 0 1", R.string.lesson_checktwo_2, LessonGoal.CheckIn(2)),
                LessonStep("4kb2/4p3/8/8/8/8/8/K6R w - - 0 1", R.string.lesson_checktwo_3, LessonGoal.CheckIn(2))
            )
        ),
        Lesson(
            id = "practice_fork",
            titleRes = R.string.practice_fork_title,
            summaryRes = R.string.practice_fork_summary,
            section = LearnSection.BEGINNER,
            practice = true,
            steps = listOf(
                LessonStep(
                    "8/1p1k4/1p6/p5P1/2P3r1/5N2/5KP1/8 w - - 2 39", R.string.practice_fork_prompt, LessonGoal.BestMove("f3e5"),
                    solution = "f3e5", doneRes = R.string.practice_fork_1
                ),
                LessonStep(
                    "8/8/4k3/1b1N2p1/1P6/4K1p1/8/8 w - - 2 51", R.string.practice_fork_prompt, LessonGoal.BestMove("d5c7"),
                    solution = "d5c7", doneRes = R.string.practice_fork_2
                ),
                LessonStep(
                    "4kb1r/2p1pppp/8/1p1n4/1q6/4B3/3N1PPP/Q3K2R w Kk - 0 20", R.string.practice_fork_prompt, LessonGoal.BestMove("a1a8"),
                    solution = "a1a8", doneRes = R.string.practice_fork_3
                )
            )
        ),
        Lesson(
            id = "practice_skewer",
            titleRes = R.string.practice_skewer_title,
            summaryRes = R.string.practice_skewer_summary,
            section = LearnSection.BEGINNER,
            practice = true,
            steps = listOf(
                LessonStep(
                    "3R4/2p5/4k3/p7/1p3P2/3K4/P7/4r3 w - - 0 45", R.string.practice_skewer_prompt, LessonGoal.BestMove("d8e8"),
                    solution = "d8e8", doneRes = R.string.practice_skewer_1
                ),
                LessonStep(
                    "7R/8/5p2/r4k2/8/8/5KP1/8 w - - 0 57", R.string.practice_skewer_prompt, LessonGoal.BestMove("h8h5"),
                    solution = "h8h5", doneRes = R.string.practice_skewer_2
                ),
                LessonStep(
                    "2b5/p4p1p/1p2k1p1/3pP3/1P1K4/P6P/4B1P1/8 w - - 0 30", R.string.practice_skewer_prompt, LessonGoal.BestMove("e2g4"),
                    solution = "e2g4", doneRes = R.string.practice_skewer_3
                )
            )
        ),
        Lesson(
            id = "practice_pin",
            titleRes = R.string.practice_pin_title,
            summaryRes = R.string.practice_pin_summary,
            section = LearnSection.INTERMEDIATE,
            practice = true,
            steps = listOf(
                LessonStep(
                    "8/6p1/7p/7P/1PR3P1/1K2qk2/8/8 w - - 6 49", R.string.practice_pin_prompt, LessonGoal.BestMove("c4c3"),
                    solution = "c4c3", doneRes = R.string.practice_pin_1
                ),
                LessonStep(
                    "r4rk1/pp5p/2p5/6qB/2P1R3/2N2p2/PP3PPP/5RK1 w - - 1 25", R.string.practice_pin_prompt, LessonGoal.BestMove("e4g4"),
                    solution = "e4g4", doneRes = R.string.practice_pin_2
                ),
                LessonStep(
                    "8/6pp/2q1k3/2pN4/2K5/1R3PP1/5P1P/8 w - - 10 52", R.string.practice_pin_prompt, LessonGoal.BestMove("b3b6"),
                    solution = "b3b6", doneRes = R.string.practice_pin_3
                )
            )
        ),
        Lesson(
            id = "practice_discovered",
            titleRes = R.string.practice_discovered_title,
            summaryRes = R.string.practice_discovered_summary,
            section = LearnSection.INTERMEDIATE,
            practice = true,
            steps = listOf(
                LessonStep(
                    "r1b2rk1/ppp2ppp/8/8/3q1n2/3B4/PPP2PPP/R2QR1K1 w - - 0 14", R.string.practice_discovered_prompt, LessonGoal.BestMove("d3h7"),
                    solution = "d3h7", doneRes = R.string.practice_discovered_1
                ),
                LessonStep(
                    "1r2r1k1/p2b1ppp/2pq1n2/8/2p5/1P1B2N1/P2Q1PPP/R3R1K1 w - - 0 17", R.string.practice_discovered_prompt, LessonGoal.BestMove("d3h7"),
                    solution = "d3h7", doneRes = R.string.practice_discovered_2
                ),
                LessonStep(
                    "r4rk1/pppb1pp1/2n1p2p/8/3P2PP/2QB1q2/PPP2P2/2KR3R w - - 0 14", R.string.practice_discovered_prompt, LessonGoal.BestMove("d3h7"),
                    solution = "d3h7", doneRes = R.string.practice_discovered_3
                )
            )
        ),
        Lesson(
            id = "practice_hidden_mate",
            titleRes = R.string.practice_hidden_mate_title,
            summaryRes = R.string.practice_hidden_mate_summary,
            section = LearnSection.ADVANCED,
            practice = true,
            steps = listOf(
                LessonStep(
                    "6k1/5p1p/p6p/3r1NP1/1p6/nP3P2/P1r5/K3R3 w - - 0 35", R.string.practice_hidden_mate_prompt, LessonGoal.Checkmate,
                    solution = "e1e8", doneRes = R.string.practice_hidden_mate_1
                ),
                LessonStep(
                    "5rk1/1p3R1p/n3N2p/4n3/p7/P1P5/6PP/6K1 w - - 0 31", R.string.practice_hidden_mate_prompt, LessonGoal.Checkmate,
                    solution = "f7f8", doneRes = R.string.practice_hidden_mate_2
                ),
                LessonStep(
                    "3qkb1r/2rpnppp/1p2p3/1Nn5/4P3/5N2/PPP2PPP/R2QR1K1 w k - 0 15", R.string.practice_hidden_mate_prompt, LessonGoal.Checkmate,
                    solution = "b5d6", doneRes = R.string.practice_hidden_mate_3
                )
            )
        ),
        Lesson(
            id = "practice_deflection",
            titleRes = R.string.practice_deflection_title,
            summaryRes = R.string.practice_deflection_summary,
            section = LearnSection.ADVANCED,
            practice = true,
            steps = listOf(
                LessonStep(
                    "2r2br1/5k2/p1p4p/3nPp2/1p1N4/8/PPP1RP1P/2K3R1 w - - 0 29", R.string.practice_deflection_prompt, LessonGoal.BestMove("e5e6"),
                    solution = "e5e6", doneRes = R.string.practice_deflection_1
                ),
                LessonStep(
                    "5r2/R4Pk1/5n2/2n2K1P/8/1P2P3/P5P1/8 w - - 3 43", R.string.practice_deflection_prompt, LessonGoal.BestMove("h5h6"),
                    solution = "h5h6", doneRes = R.string.practice_deflection_2
                ),
                LessonStep(
                    "8/8/4pppR/8/5k2/6rP/5K2/8 w - - 0 52", R.string.practice_deflection_prompt, LessonGoal.BestMove("h6h4"),
                    solution = "h6h4", doneRes = R.string.practice_deflection_3
                )
            )
        )
    )

    fun byId(id: String): Lesson? = all.firstOrNull { it.id == id }
}
