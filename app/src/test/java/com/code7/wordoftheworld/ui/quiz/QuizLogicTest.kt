package com.code7.wordoftheworld.ui.quiz

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuizLogicTest {
    private val empty = listOf(BoardSlots.EMPTY_SLOT, BoardSlots.EMPTY_SLOT, BoardSlots.EMPTY_SLOT)

    @Test
    fun `tap fills the first empty slot and tapping again takes the tile back`() {
        val one = tapTile(empty, 2)
        val two = tapTile(one, 0)

        assertEquals(listOf(2, 0, BoardSlots.EMPTY_SLOT), two)
        assertEquals(listOf(BoardSlots.EMPTY_SLOT, 0, BoardSlots.EMPTY_SLOT), tapTile(two, 2))
    }

    @Test
    fun `dragging onto a taken slot swaps placed tiles`() {
        assertEquals(listOf(1, 0, BoardSlots.EMPTY_SLOT), moveTile(listOf(0, 1, BoardSlots.EMPTY_SLOT), 0, 1))
    }

    @Test
    fun `dragging a pool tile onto a taken slot returns the old tile`() {
        assertEquals(
            listOf(2, BoardSlots.EMPTY_SLOT, BoardSlots.EMPTY_SLOT),
            moveTile(listOf(0, BoardSlots.EMPTY_SLOT, BoardSlots.EMPTY_SLOT), 2, 0),
        )
    }

    @Test
    fun `dragging onto its own slot keeps it and outside every slot returns it`() {
        val placed = listOf(BoardSlots.EMPTY_SLOT, 1, BoardSlots.EMPTY_SLOT)

        assertEquals(placed, moveTile(placed, 1, 1))
        assertEquals(empty, moveTile(placed, 1, null))
    }

    @Test
    fun `swipe decides only past the threshold`() {
        assertEquals(true, swipeDecision(40f, 100f))
        assertEquals(false, swipeDecision(-40f, 100f))
        assertNull(swipeDecision(10f, 100f))
        assertNull(swipeDecision(10f, 0f))
    }

    @Test
    fun `zooming keeps the origin in place and spreads other points`() {
        val origin = Offset(10f, 10f)

        assertEquals(origin, zoomed(origin, origin, 2f))
        assertEquals(Offset(30f, 10f), zoomed(Offset(20f, 10f), origin, 2f))
    }
}
