package com.code7.wordoftheworld.ui.explore

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SheetDragTest {
    private val threshold = 56f

    @Test
    fun zeroDragDoesNotClose() {
        assertFalse(shouldCloseSheet(0f, threshold))
    }

    @Test
    fun dragJustBelowThresholdDoesNotClose() {
        assertFalse(shouldCloseSheet(55.9f, threshold))
    }

    @Test
    fun dragAtThresholdCloses() {
        assertTrue(shouldCloseSheet(56f, threshold))
    }

    @Test
    fun dragPastThresholdCloses() {
        assertTrue(shouldCloseSheet(300f, threshold))
    }

    @Test
    fun upwardDragNeverCloses() {
        assertFalse(shouldCloseSheet(-300f, threshold))
    }
}
