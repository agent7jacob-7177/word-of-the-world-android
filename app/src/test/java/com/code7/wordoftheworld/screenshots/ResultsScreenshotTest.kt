package com.code7.wordoftheworld.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.ui.quiz.results.QuizResultsScreen
import com.code7.wordoftheworld.ui.quiz.results.QuizResultsState
import com.code7.wordoftheworld.ui.quiz.results.resultsState
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Goldens for the quiz results (#124): settled, and once in the middle of the celebration. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ResultsScreenshotTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun perfect() = render("results_perfect_light", darkTheme = false)

    @Test
    fun perfectDark() = render("results_perfect_dark", darkTheme = true)

    @Test
    fun replay() = render("results_replay_light", darkTheme = false, state = replayState())

    @Test
    fun replayDark() = render("results_replay_dark", darkTheme = true, state = replayState())

    @Test
    fun celebration() = render("results_celebration", darkTheme = false, timeMs = CELEBRATION_MS)

    private fun replayState() = resultsState(word = fixtureWord("ubuntu-zul"), mode = QuizMode.REPLAY, correct = 3)

    private fun render(
        name: String,
        darkTheme: Boolean,
        state: QuizResultsState = resultsState(),
        timeMs: Long = SETTLE_MS,
    ) {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setScreenshotContent(darkTheme) {
            QuizResultsScreen(state, onShareStamp = {}, onOpenPassport = {}, onDone = {})
        }
        composeTestRule.mainClock.advanceTimeBy(timeMs)
        composeTestRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private companion object {
        const val SETTLE_MS = 8_000L
        const val CELEBRATION_MS = 3_800L
    }
}
