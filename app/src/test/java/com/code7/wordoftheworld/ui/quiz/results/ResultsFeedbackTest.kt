package com.code7.wordoftheworld.ui.quiz.results

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent.PERFECT
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent.SCORE_SHOWN
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent.STAMP
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent.TICK
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.feedback.RecordingTouchFeedback
import com.code7.wordoftheworld.ui.quiz.turnAnimationsOff
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The sound of the celebration follows its clock: ticks with the ring, the headline, the stamp. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class ResultsFeedbackTest {
    @get:Rule
    val compose = createComposeRule()

    private val feedback = RecordingTouchFeedback()

    private fun show(state: QuizResultsState) {
        compose.mainClock.autoAdvance = false
        compose.setContent { Screen(state) }
    }

    @androidx.compose.runtime.Composable
    private fun Screen(state: QuizResultsState) {
        CompositionLocalProvider(LocalTouchFeedback provides feedback) {
            WordOfTheWorldTheme(dynamicColor = false) {
                QuizResultsScreen(state, onShareStamp = {}, onOpenPassport = {}, onDone = {})
            }
        }
    }

    private fun advanceTo(ms: Long) {
        compose.mainClock.advanceTimeBy(ms - clock)
        clock = ms
    }

    private var clock = 0L

    @Test
    fun `a perfect round with a stamp ticks four times, pops the headline and then stamps`() {
        show(resultsState())

        advanceTo(400)
        assertEquals(emptyList<FeedbackEvent>(), feedback.played)
        advanceTo(1_900)
        assertTrue("ticks follow the ring: ${feedback.played}", feedback.played.isNotEmpty())
        assertEquals(List(feedback.played.size) { TICK }, feedback.played)
        // The headline pops at 2000 ms; the arc closes at 2100 ms, where the last tick is.
        advanceTo(2_050)
        assertEquals(listOf(TICK, TICK, TICK, PERFECT), feedback.played)
        advanceTo(3_450)
        assertEquals(listOf(TICK, TICK, TICK, PERFECT, TICK), feedback.played)
        advanceTo(3_600)
        assertEquals(listOf(TICK, TICK, TICK, PERFECT, TICK, STAMP), feedback.played)
        advanceTo(ResultsTimeline.END_MS.toLong() + 500)
        assertEquals(listOf(TICK, TICK, TICK, PERFECT, TICK, STAMP), feedback.played)
    }

    @Test
    fun `three of four without a stamp ticks three times and shows the score`() {
        show(resultsState(correct = 3, stamped = false))

        advanceTo(ResultsTimeline.END_MS.toLong() + 500)

        assertEquals(listOf(TICK, TICK, SCORE_SHOWN, TICK), feedback.played)
    }

    @Test
    fun `none correct has no ticks`() {
        show(resultsState(correct = 0, stamped = false))

        advanceTo(ResultsTimeline.END_MS.toLong() + 500)

        assertEquals(listOf(SCORE_SHOWN), feedback.played)
    }

    @Test
    fun `leaving the screen early stops the rest`() {
        val visible = mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent { if (visible.value) Screen(resultsState()) }
        advanceTo(1_000)
        val before = feedback.played.toList()
        assertTrue(before.all { it == TICK })

        visible.value = false
        advanceTo(ResultsTimeline.END_MS.toLong() + 500)

        assertEquals(before, feedback.played)
    }

    @Test
    fun `animations off play the headline only`() {
        turnAnimationsOff()
        show(resultsState())

        advanceTo(ResultsTimeline.END_MS.toLong() + 500)

        assertEquals(listOf(PERFECT), feedback.played)
    }

    @Test
    fun `rotation after the celebration is silent`() {
        val restoration = StateRestorationTester(compose)
        compose.mainClock.autoAdvance = false
        restoration.setContent { Screen(resultsState()) }
        advanceTo(ResultsTimeline.END_MS.toLong() + 500)
        val all = feedback.played.toList()
        assertEquals(listOf(TICK, TICK, TICK, PERFECT, TICK, STAMP), all)

        restoration.emulateSavedInstanceStateRestore()
        compose.mainClock.advanceTimeBy(ResultsTimeline.END_MS.toLong() + 500)

        assertEquals(all, feedback.played)
    }
}
