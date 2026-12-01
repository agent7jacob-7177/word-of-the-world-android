package com.code7.wordoftheworld.ui.intro

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class WelcomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsTitleAndButton_andClickCallsOnStart() {
        var starts = 0
        compose.setContent {
            WordOfTheWorldTheme {
                WelcomeScreen(onStart = { starts++ })
            }
        }

        compose.mainClock.advanceTimeBy(IntroTimeline.END_MS.toLong())
        compose.onNodeWithText("Word of the World").assertIsDisplayed()
        compose.onNodeWithText("Start exploring").assertIsDisplayed().performClick()

        compose.runOnIdle { assertEquals(1, starts) }
    }

    @Test
    fun timelineProgressIsClampedToItsStep() {
        assertEquals(0f, IntroTimeline.progress(0f, 400, 500), 0f)
        assertEquals(0.5f, IntroTimeline.progress(650f, 400, 500), 0f)
        assertEquals(1f, IntroTimeline.progress(IntroTimeline.END_MS.toFloat(), 400, 500), 0f)
    }
}
