package com.code7.wordoftheworld.ui.intro

import kotlin.test.Test
import kotlin.test.assertEquals

class IntroOrbitTest {
    @Test
    fun chipsStayAsTheyAreWhileTheRingTiltsLessThanAQuarterTurn() {
        listOf(0f, 45f, 72f, 90f, 270f, 300f, 359f, 360f, -45f).forEach { angle ->
            assertEquals(0f, uprightCorrection(angle), "ring at $angle°")
        }
    }

    @Test
    fun chipsFlipWhenTheRingWouldShowThemUpsideDown() {
        listOf(91f, 135f, 180f, 225f, 269f, -180f, 540f).forEach { angle ->
            assertEquals(180f, uprightCorrection(angle), "ring at $angle°")
        }
    }
}
