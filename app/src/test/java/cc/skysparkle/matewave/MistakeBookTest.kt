package cc.skysparkle.matewave

import cc.skysparkle.matewave.analysis.MoveMark
import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.ChessEngine
import cc.skysparkle.matewave.engine.Move
import cc.skysparkle.matewave.engine.Notation
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.training.Mistake
import cc.skysparkle.matewave.training.MistakeBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MistakeBookTest {
    /** 1. e4 e5 2. Bc4 Nc6 3. Qh5 Nf6 4. Qxf7#: Black misses the threat on move three. */
    private val sans = listOf("e4", "e5", "Bc4", "Nc6", "Qh5", "Nf6", "Qxf7")
    private val boards = ArrayList<Board>().apply {
        add(Board.startPosition())
        for (san in sans) add(ChessEngine.applyMove(last(), Notation.fromSan(last(), san)!!))
    }
    private val moves: List<Move> = sans.indices.map { Notation.fromSan(boards[it], sans[it])!! }
    private val best: List<String?> = listOf("e2e4", "e7e5", "g1f3", "g8f6", "g1f3", "g7g6", "h5f7", null)
    private val marks: List<MoveMark?> = listOf(
        MoveMark.BOOK, MoveMark.BOOK, MoveMark.GOOD, MoveMark.GOOD, MoveMark.MISTAKE, MoveMark.BLUNDER, MoveMark.BEST
    )

    @Test
    fun onlyTheMissesOfThePlayersSideAreCollected() {
        val black = MistakeBook.find(PieceColor.BLACK, boards, moves, best, marks, now = 5)
        assertEquals(listOf(Mistake(boards[5].toFen(), "g8f6", "g7g6", 5)), black)
        assertEquals(listOf("d1h5"), MistakeBook.find(PieceColor.WHITE, boards, moves, best, marks, now = 5).map { it.played })
    }

    @Test
    fun theBestMoveIsNeverAMistakeAndAnUnknownOneIsSkipped() {
        val allBlunders = moves.map { MoveMark.BLUNDER }
        assertTrue(MistakeBook.find(PieceColor.WHITE, boards, moves, moves.map { it.toUci() }, allBlunders, 0).isEmpty())
        assertTrue(MistakeBook.find(PieceColor.WHITE, boards, moves, moves.map { null }, allBlunders, 0).isEmpty())
        assertTrue(MistakeBook.find(PieceColor.WHITE, boards, moves, moves.map { "a1a8" }, allBlunders, 0).isEmpty())
    }

    @Test
    fun theSamePositionIsKeptOnceAndTheBookHasALimit() {
        val fen = boards[5].toFen()
        val old = Mistake(fen, "g8f6", "g7g6", 1)
        // The move counters differ, the position does not
        val again = Mistake(fen.split(' ').take(4).joinToString(" ") + " 9 40", "a7a6", "g7g6", 2)
        assertEquals(listOf(old), MistakeBook.merge(listOf(old), listOf(again)))

        val many = (0 until MistakeBook.LIMIT + 20).map { Mistake("p$it w - -", "a2a3", "a2a4", it.toLong()) }
        val merged = MistakeBook.merge(listOf(old), many)
        assertEquals(MistakeBook.LIMIT, merged.size)
        assertEquals(many.first(), merged.first())
    }

    @Test
    fun theBookSurvivesSavingAndSkipsDamagedEntries() {
        val list = MistakeBook.find(PieceColor.BLACK, boards, moves, best, marks, now = 7)
        assertEquals(list, MistakeBook.read(MistakeBook.write(list)))
        assertEquals(list, MistakeBook.read(MistakeBook.write(list + Mistake("not a position", "a", "b", 0))))
        assertTrue(MistakeBook.read("").isEmpty())
        assertTrue(MistakeBook.read("{broken").isEmpty())
    }
}
