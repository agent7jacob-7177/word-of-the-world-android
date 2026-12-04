package com.code7.wordoftheworld.ui.quiz

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.QuizRound
import com.code7.wordoftheworld.testing.ViewModelClearingRule
import com.code7.wordoftheworld.ui.map.MapRepository
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * With animations off every end state is there at once: the clock never moves more than one frame past the
 * frame that shows the change, and the picture must be the one that is there [LONG_MS] later. The steps are
 * semantics actions, not touches, so no ripple is in the picture.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QuizReduceMotionTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val tmp = TemporaryFolder()

    // Inner to tmp, so ViewModels are cleared before their files go away.
    @get:Rule(order = 1)
    val viewModels = ViewModelClearingRule()

    @Before
    fun loadMap() {
        runBlocking { MapRepository().load(ApplicationProvider.getApplicationContext<Context>().assets) }
    }

    @Test
    fun `the first round is complete after one frame`() {
        assertSettled(snapFrames = 0) { start(MeaningFixture) }
    }

    @Test
    fun `a right answer and its sheet`() = answer(MeaningFixture, "✓ Spot on!", "Option B: Light through leaves")

    @Test
    fun `a wrong answer and its sheet`() = answer(MeaningFixture, "✗ Not quite", "Option A: Dusk sadness")

    @Test
    fun `the map zooms at once`() = answer(WhereFixture, "✓ Spot on!", "Option 2: Japan")

    @Test
    fun `the card leans at once`() = answer(FactFixture, "✗ Not quite", "Answer: fiction")

    @Test
    fun `the tiles and the timeline are in place at once`() =
        answer(
            BuildFixture,
            "✓ Spot on!",
            "tree, Old Japanese, 800s. Tap to place",
            "leak, Middle Japanese, 1300s. Tap to place",
            "sun, Japanese, 1700s. Tap to place",
        )

    @Test
    fun `a language family and its sheet`() = answer(FamilyFixture, "✓ Spot on!", "Option A: Japonic")

    @Test
    fun `the next round replaces the last one at once`() {
        start(MeaningFixture, WhereFixture)
        settle()
        click("Option B: Light through leaves")
        settle()

        assertSettled(snapFrames = 1) { clickText("Continue") }

        compose.onNodeWithText("Where would you hear komorebi?").assertIsDisplayed()
        compose.onNodeWithText("What does it mean?").assertDoesNotExist()
    }

    @Test
    fun `the results show the full ring and the stamp on the first frame`() {
        start(MeaningFixture)
        settle()
        click("Option B: Light through leaves")
        settle()

        assertSettled(snapFrames = 0) { clickText("Continue") }

        compose.onNodeWithContentDescription("Score: 1 out of 1").assertIsDisplayed()
        compose
            .onNodeWithContentDescription("New passport stamp: Japan, komorebi", substring = true)
            .assertIsDisplayed()
    }

    /** Guards the method: the same comparison must fail when animations are on. */
    @Test
    fun `with animations on the same frames are not the end state`() {
        start(MeaningFixture, reduceMotion = false)
        settle()
        click("Option B: Light through leaves")
        frame()
        frame()
        val shown = picture()
        settle()

        assertFalse(shown.sameAs(picture()))
    }

    private fun answer(
        round: QuizRound,
        verdict: String,
        vararg taps: String,
    ) {
        start(round)
        settle()
        taps.dropLast(1).forEach {
            click(it)
            settle()
        }

        assertSettled(snapFrames = 1) { click(taps.last()) }

        compose.onNodeWithText(verdict).assertIsDisplayed()
        compose.onNodeWithText("Continue").assertIsDisplayed()
    }

    private fun start(
        vararg rounds: QuizRound,
        reduceMotion: Boolean = true,
    ) {
        if (reduceMotion) turnAnimationsOff()
        compose.mainClock.autoAdvance = false
        val viewModel =
            viewModels.track(
                QuizViewModel(
                    wordId = FixtureIds.WORD_ID,
                    mode = QuizMode.DAILY,
                    packRepository = fixturePackRepository(tmp.root, Dispatchers.Unconfined),
                    generator = FakeQuizGenerator(rounds.toList()),
                    progress = RecordingProgress(),
                    today = { Today },
                ),
            )
        compose.waitUntil(TIMEOUT_MS) { viewModel.uiState.value is QuizUiState.Playing }
        compose.setContent {
            val state by viewModel.uiState.collectAsState()
            WordOfTheWorldTheme(dynamicColor = false) {
                QuizContent(state, viewModel::answer, viewModel::next, onClose = {}, onOpenPassport = {})
            }
        }
    }

    /**
     * Does [step], shows it ([frame]), and gives the clock [snapFrames] more frames: 0 when the first picture
     * must be final, 1 when a `snap()` that starts after the new state is composed still has to run.
     */
    private fun assertSettled(
        snapFrames: Int,
        step: () -> Unit,
    ) {
        step()
        frame()
        repeat(snapFrames) { frame() }
        val shown = picture()
        settle()
        val last = picture()

        assertTrue("Still moving: ${difference(shown, last)}", shown.sameAs(last))
    }

    private fun difference(
        first: Bitmap,
        last: Bitmap,
    ): String {
        var count = 0
        var top = Int.MAX_VALUE
        var bottom = -1
        for (y in 0 until first.height) {
            for (x in 0 until first.width) {
                if (first.getPixel(x, y) != last.getPixel(x, y)) {
                    count++
                    top = minOf(top, y)
                    bottom = maxOf(bottom, y)
                }
            }
        }
        return "$count pixels, rows $top..$bottom"
    }

    /** Idles first, so that state written by the last step has reached the recomposer when the clock moves. */
    private fun frame() {
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
    }

    private fun settle() {
        frame()
        compose.mainClock.advanceTimeBy(LONG_MS)
        compose.waitForIdle()
    }

    private fun picture(): Bitmap = compose.onRoot().captureToImage().asAndroidBitmap()

    private fun click(description: String) =
        compose.onNodeWithContentDescription(description).performSemanticsAction(SemanticsActions.OnClick)

    private fun clickText(text: String) = compose.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val LONG_MS = 8_000L
    }
}
