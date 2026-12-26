package cc.skysparkle.matewave

import cc.skysparkle.matewave.clock.TimeControl
import cc.skysparkle.matewave.data.GameSource
import cc.skysparkle.matewave.data.HistoryEntry
import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.Move
import cc.skysparkle.matewave.engine.PieceType
import cc.skysparkle.matewave.puzzles.Puzzle
import cc.skysparkle.matewave.stats.Insights
import cc.skysparkle.matewave.stats.Tally
import cc.skysparkle.matewave.training.BoardInput
import cc.skysparkle.matewave.training.SprintRules
import cc.skysparkle.matewave.ui.screens.clockText
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingTest {
    private fun sq(name: String) = Move.squareFromName(name)

    @Test
    fun aMoveIsPickedWithTwoTaps() {
        val board = Board.startPosition()
        val (picked, none) = BoardInput().tap(board, sq("g1"))
        assertNull(none)
        assertEquals(setOf(sq("f3"), sq("h3")), picked.targets.map { it.to }.toSet())
        val (cleared, move) = picked.tap(board, sq("f3"))
        assertEquals("g1f3", move?.toUci())
        assertEquals(BoardInput(), cleared)
        // A tap on another own piece picks that one, on an empty square nothing
        assertEquals(sq("e2"), picked.tap(board, sq("e2")).first.selected)
        assertNull(picked.tap(board, sq("e5")).first.selected)
        assertNull(BoardInput().tap(board, sq("e7")).first.selected)
    }

    @Test
    fun aPawnOnTheLastRankAsksForAPiece() {
        val board = Board.fromFen("8/P6k/8/8/8/8/8/K7 w - - 0 1")
        val (asked, move) = BoardInput().tap(board, sq("a7")).first.tap(board, sq("a8"))
        assertNull(move)
        assertNotNull(asked.promotion)
        assertEquals("a7a8n", asked.promote(PieceType.KNIGHT)?.toUci())
    }

    @Test
    fun sprintPuzzlesGetHarderAndDoNotRepeat() {
        assertTrue((1..60).all { SprintRules.targetRating(it) >= SprintRules.targetRating(it - 1) })
        assertTrue(SprintRules.targetRating(500) <= 2600)
        val puzzles = (0 until 40).map { Puzzle(it, "tactic", "", listOf("a1a2"), 500 + it * 50) }
        val seen = HashSet<Int>()
        repeat(40) {
            val next = SprintRules.pick(puzzles, 900, seen)!!
            assertTrue(seen.add(next.id))
        }
        assertNull(SprintRules.pick(puzzles, 900, seen))
        // Long combinations do not fit a three-minute run
        assertNull(SprintRules.pick(listOf(Puzzle(1, "tactic", "", List(7) { "a1a2" }, 900)), 900, emptySet()))
        repeat(20) { assertTrue(SprintRules.pick(puzzles, 900, emptySet())!!.rating in 840..960) }
    }

    private fun game(day: Int, color: String?, result: String, opening: String? = null, accuracy: Double? = null, plies: Int = 40) =
        HistoryEntry(
            id = "g$day", source = GameSource.AI, playedAt = day.toLong(), whiteName = "a", blackName = "b", result = result,
            ending = "mate", myColor = color, sans = List(plies) { "e4" }, opening = opening, accuracy = accuracy
        )

    @Test
    fun insightsCountResultsByColourAndOpening() {
        val insights = Insights.of(
            listOf(
                game(3, "black", "0-1", "Sicilian Defense: Najdorf", accuracy = 90.0),
                game(1, "white", "1-0", "Sicilian Defense", accuracy = 70.0),
                game(2, "white", "1/2-1/2", "Italian Game", plies = 21),
                game(4, "black", "0-1"),
                game(5, "white", "0-1", "Italian Game: Two Knights"),
                // Both sides on one phone: nobody's result
                game(6, null, "1-0", "Italian Game")
            )
        )
        assertEquals(Tally(3, 1, 1), insights.total)
        assertEquals(70, insights.total.score)
        assertEquals(Tally(1, 1, 1), insights.white)
        assertEquals(Tally(2, 0, 0), insights.black)
        assertEquals(listOf("Italian Game" to Tally(0, 1, 1), "Sicilian Defense" to Tally(2, 0, 0)), insights.openings)
        assertEquals(2, insights.bestStreak)
        assertEquals(listOf(70.0, 90.0), insights.accuracy)
        assertEquals(18, insights.averageMoves)
        assertEquals(0, Insights.of(emptyList()).total.score)
    }

    @Test
    fun theAccuracyIsSavedWithTheGame() {
        val saved = HistoryEntry.fromJson(JSONObject(game(1, "white", "1-0", accuracy = 88.5).toJson().toString()))
        assertEquals(88.5, saved!!.accuracy!!, 0.0)
        assertNull(HistoryEntry.fromJson(JSONObject(game(1, "white", "1-0").toJson().toString()))!!.accuracy)
    }

    @Test
    fun theClockShowsZeroOnlyWhenTheTimeIsOver() {
        assertEquals("10:00", clockText(600_000, TimeControl.RAPID_10_0))
        assertEquals("0:01", clockText(1, TimeControl.RAPID_10_0))
        assertEquals("0:00", clockText(0, TimeControl.RAPID_10_0))
        assertEquals("∞", clockText(5, TimeControl.NO_LIMIT))
        assertFalse(clockText(59_000, TimeControl.BLITZ_3_0).startsWith("1:"))
    }
}
