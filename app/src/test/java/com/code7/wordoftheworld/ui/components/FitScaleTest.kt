package com.code7.wordoftheworld.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FitScaleTest {
    @Test
    fun `short forms keep their size`() {
        assertEquals(1f, fitScale("Wald", 10))
        assertEquals(1f, fitScale("sisä- + -u", 10))
    }

    @Test
    fun `a long single word shrinks but stays readable`() {
        val scale = fitScale("Waldeinsamkeit", 10)
        assertTrue(scale < 1f && scale >= 0.6f)
        assertEquals(0.6f, fitScale("a".repeat(40), 10))
    }
}
