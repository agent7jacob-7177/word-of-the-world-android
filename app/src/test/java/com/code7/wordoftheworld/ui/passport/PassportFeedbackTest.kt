package com.code7.wordoftheworld.ui.passport

import android.provider.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.feedback.RecordingTouchFeedback
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Touch feedback of Passport (docs/TOUCH_FEEDBACK.md). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class PassportFeedbackTest {
    @get:Rule
    val compose = createComposeRule()

    private val feedback = RecordingTouchFeedback()
    private val felt = mutableListOf<String>()

    @After
    fun resetAnimations() = animatorScale(1f)

    private fun animatorScale(scale: Float) {
        Settings.Global.putFloat(
            ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            scale,
        )
    }

    @Composable
    private fun Content(stampFelt: String?) {
        CompositionLocalProvider(LocalTouchFeedback provides feedback) {
            WordOfTheWorldTheme {
                PassportContent(
                    readyState(),
                    onOpenWord = {},
                    favorites = { Text("favourites list") },
                    stampFelt = stampFelt,
                    onStampFelt = { felt += it },
                )
            }
        }
    }

    private fun show(stampFelt: String? = NEWEST) = compose.setContent { Content(stampFelt) }

    @Test
    fun aTabTapSelectsOnceAndTheTapOnTheSamePageIsSilent() {
        show()
        compose.mainClock.advanceTimeBy(SETTLE_MS)

        compose.onNodeWithText("Favorites").performClick()
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        assertEquals(listOf(FeedbackEvent.SELECT), feedback.played)

        compose.onNodeWithText("Favorites").performClick()
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        assertEquals(listOf(FeedbackEvent.SELECT), feedback.played)

        compose.onNodeWithText("Stamps").performClick()
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        assertEquals(listOf(FeedbackEvent.SELECT, FeedbackEvent.SELECT), feedback.played)
    }

    @Test
    fun aSwipeSelectsOnce() {
        show()
        compose.mainClock.advanceTimeBy(SETTLE_MS)

        compose.onNodeWithContentDescription(KOMOREBI).performTouchInput { swipeLeft() }
        compose.mainClock.advanceTimeBy(SETTLE_MS)

        assertEquals(listOf(FeedbackEvent.SELECT), feedback.played)
    }

    @Test
    fun theRestoredPageIsSilent() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Content(NEWEST) }
        compose.onNodeWithText("Favorites").performClick()
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        feedback.played.clear()

        restoration.emulateSavedInstanceStateRestore()
        compose.mainClock.advanceTimeBy(SETTLE_MS)

        compose.onNodeWithText("Favorites").performClick()
        assertEquals(emptyList<FeedbackEvent>(), feedback.played)
    }

    @Test
    fun aStampTapPlaysTheStamp() {
        show()
        compose.mainClock.advanceTimeBy(SETTLE_MS)

        compose.onNodeWithContentDescription(KOMOREBI).performClick()

        assertEquals(listOf(FeedbackEvent.STAMP), feedback.played)
    }

    @Test
    fun aNewStampPlaysWhenItPopsAndIsStored() {
        compose.mainClock.autoAdvance = false
        show(stampFelt = "sisu")
        compose.mainClock.advanceTimeBy(POP_BEFORE_MS)
        assertEquals(emptyList<FeedbackEvent>(), feedback.played)

        compose.mainClock.advanceTimeBy(SETTLE_MS)

        assertEquals(listOf(FeedbackEvent.STAMP), feedback.played)
        assertEquals(listOf(NEWEST), felt)
    }

    @Test
    fun aFirstEverStampPlays() {
        show(stampFelt = null)
        compose.mainClock.advanceTimeBy(SETTLE_MS)

        assertEquals(listOf(FeedbackEvent.STAMP), feedback.played)
        assertEquals(listOf(NEWEST), felt)
    }

    @Test
    fun aStampAlreadyFeltIsSilentEvenAfterARestore() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Content(NEWEST) }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        restoration.emulateSavedInstanceStateRestore()
        compose.mainClock.advanceTimeBy(SETTLE_MS)

        assertEquals(emptyList<FeedbackEvent>(), feedback.played)
        assertEquals(emptyList<String>(), felt)
    }

    @Test
    fun withReducedMotionTheStampPlaysWhenThePageOpens() {
        animatorScale(0f)
        compose.mainClock.autoAdvance = false
        show(stampFelt = "sisu")
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()

        assertEquals(listOf(FeedbackEvent.STAMP), feedback.played)
        assertEquals(listOf(NEWEST), felt)
        compose.onNode(hasContentDescription(KOMOREBI)).assertExists()
    }

    private companion object {
        const val KOMOREBI = "komorebi, Japan, stamped 8 Jan 2027"
        const val NEWEST = "komorebi"
        const val SETTLE_MS = 3_000L
        const val POP_BEFORE_MS = 300L
    }
}
