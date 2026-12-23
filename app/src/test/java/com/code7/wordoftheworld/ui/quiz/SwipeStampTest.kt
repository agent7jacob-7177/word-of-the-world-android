package com.code7.wordoftheworld.ui.quiz

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Task 2022: after a correct "fiction" (left) answer a green TRUE stamp showed briefly before FALSE. */
class SwipeStampTest {
    @Test
    fun `the settle spring crosses the middle, so the lean of the other side is positive for a while`() {
        // The card is let go at the swipe threshold or beyond and settles at 5% of its width, on the left.
        val width = 344f
        val rest = -width * SwipeSpec.SETTLED_OFFSET
        val spring =
            spring<Float>(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow).vectorize(Float.VectorConverter)
        val start = AnimationVector1D(-width * 0.95f)
        val end = AnimationVector1D(rest)
        val zero = AnimationVector1D(0f)
        val offsets =
            (0..120).map { frame ->
                spring.getValueFromNanos(frame * FRAME_NS, start, end, zero).value
            }

        assertTrue("the premise: the spring overshoots to the right", offsets.any { it > 0f })
        for (offset in offsets) {
            val lean = (offset / (width * SwipeSpec.SETTLED_OFFSET)).coerceIn(-1f, 1f)
            assertEquals("TRUE at $offset", 0f, stampStrength(isTrue = true, lean = lean, saidTrue = false), 0f)
            val chosen = stampStrength(isTrue = false, lean = lean, saidTrue = false)
            assertEquals("FALSE at $offset", if (offset <= 0f) -lean else 1f, chosen, 0f)
        }
    }

    @Test
    fun `a true answer shows only the TRUE stamp`() {
        assertEquals(1f, stampStrength(true, 1f, saidTrue = true), 0f)
        assertEquals(1f, stampStrength(true, -0.3f, saidTrue = true), 0f)
        assertEquals(0f, stampStrength(false, 1f, saidTrue = true), 0f)
        assertEquals(0f, stampStrength(false, -1f, saidTrue = true), 0f)
    }

    @Test
    fun `while dragging the stamp follows the lean of its side`() {
        assertEquals(0.5f, stampStrength(true, 0.5f, saidTrue = null), 0f)
        assertEquals(0f, stampStrength(true, -0.5f, saidTrue = null), 0f)
        assertEquals(0.5f, stampStrength(false, -0.5f, saidTrue = null), 0f)
        assertEquals(0f, stampStrength(false, 0.5f, saidTrue = null), 0f)
    }

    private companion object {
        const val FRAME_NS = 16_000_000L
    }
}
