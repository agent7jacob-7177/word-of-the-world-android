package com.code7.wordoftheworld.ui.quiz

import android.provider.Settings
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.QuizRound
import com.code7.wordoftheworld.domain.quiz.Statement
import com.code7.wordoftheworld.testing.ViewModelClearingRule
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QuizScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val tmp = TemporaryFolder()

    // Inner to tmp, so ViewModels are cleared before their files go away.
    @get:Rule(order = 1)
    val viewModels = ViewModelClearingRule()

    private lateinit var viewModel: QuizViewModel
    private val progress = RecordingProgress()
    private var closed = false

    private fun start(vararg rounds: QuizRound) {
        viewModel =
            viewModels.track(
                QuizViewModel(
                    wordId = FixtureIds.WORD_ID,
                    mode = QuizMode.DAILY,
                    packRepository = fixturePackRepository(tmp.root, Dispatchers.Unconfined),
                    generator = FakeQuizGenerator(rounds.toList()),
                    progress = progress,
                    today = { Today },
                ),
            )
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            WordOfTheWorldTheme(dynamicColor = false) {
                QuizContent(
                    state = state,
                    onAnswer = viewModel::answer,
                    onNext = viewModel::next,
                    onClose = { closed = true },
                    onOpenPassport = {},
                )
            }
        }
        composeTestRule.waitUntil(TIMEOUT_MS) { viewModel.uiState.value is QuizUiState.Playing }
        composeTestRule.waitForIdle()
    }

    private fun node(description: String) = composeTestRule.onNodeWithContentDescription(description)

    private fun tap(description: String) {
        node(description).performClick()
        composeTestRule.waitForIdle()
    }

    private fun answered(): AnswerState? = (viewModel.uiState.value as QuizUiState.Playing).answered

    private fun assertSheet(title: String) {
        composeTestRule.onNodeWithText(title).assertIsDisplayed()
        composeTestRule.onNodeWithText("Continue").assertIsDisplayed()
    }

    @Test
    fun `meaning round shows options and a right answer opens the sheet`() {
        start(MeaningFixture)
        composeTestRule.onNodeWithText("What does it mean?").assertIsDisplayed()
        node("Option A: Dusk sadness").assertIsDisplayed()
        node("Option C: Rain smell").assertIsDisplayed()

        tap("Option B: Light through leaves")

        assertSheet("✓ Spot on!")
        node("Option B: Light through leaves").assert(hasState("Correct answer"))
        node("Option A: Dusk sadness").assertIsNotEnabled()
    }

    @Test
    fun `wrong answer reveals the right one`() {
        start(MeaningFixture)

        tap("Option A: Dusk sadness")

        assertSheet("✗ Not quite")
        composeTestRule.onNodeWithText("The right answer: Light through leaves").assertIsDisplayed()
        node("Option A: Dusk sadness").assert(hasState("Your answer, not correct"))
        node("Option B: Light through leaves").assert(hasState("Correct answer"))
    }

    @Test
    fun `feedback sheet waits before sliding up`() {
        start(MeaningFixture)
        composeTestRule.mainClock.autoAdvance = false

        node("Option B: Light through leaves").performClick()
        composeTestRule.mainClock.advanceTimeBy(QuizMotion.FEEDBACK_DELAY_MS / 2L)
        composeTestRule.onAllNodesWithText("Continue").assertCountEquals(0)

        composeTestRule.mainClock.advanceTimeBy(SHEET_SETTLE_MS)
        assertSheet("✓ Spot on!")
    }

    @Test
    fun `where round shows pins and countries`() {
        start(WhereFixture)
        node("Map pin 1: Brazil").assertExists()
        node("Map pin 4: Turkey").assertExists()
        node("Option 1: Brazil").assertIsDisplayed()

        tap("Option 2: Japan")

        assertSheet("✓ Spot on!")
        assertTrue(answered()!!.correct)
    }

    @Test
    fun `fact button answers true`() {
        start(FactFixture)
        composeTestRule.onNodeWithText("komorebi comes from the Japanese language.").assertIsDisplayed()

        tap("Answer: fact")

        assertEquals(Answer.Fact(true), answered()?.answer)
        assertSheet("✓ Spot on!")
    }

    @Test
    fun `fiction button answers false and explains`() {
        start(FactFixture)

        tap("Answer: fiction")

        assertEquals(Answer.Fact(false), answered()?.answer)
        composeTestRule.onNodeWithText("The right answer: the statement is true.").assertIsDisplayed()
    }

    @Test
    fun `swiping the card right answers true`() {
        start(FactFixture)

        composeTestRule.onNodeWithTag(SwipeSpec.SWIPE_CARD_TAG).performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()

        assertEquals(Answer.Fact(true), answered()?.answer)
    }

    @Test
    fun `swiping the card left answers false`() {
        start(FactFixture)

        composeTestRule.onNodeWithTag(SwipeSpec.SWIPE_CARD_TAG).performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        assertEquals(Answer.Fact(false), answered()?.answer)
    }

    @Test
    fun `a pack fact is shown verbatim with its source`() {
        start(QuizRound.FactOrFiction(Statement.FromFact("A verbatim fact.", "https://en.wikipedia.org/wiki/X"), true))

        composeTestRule.onNodeWithText("A verbatim fact.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Source · en.wikipedia.org").assertIsDisplayed()
    }

    @Test
    fun `family and country statements use string resources`() {
        start(QuizRound.FactOrFiction(Statement.BelongsToFamily("Bantu"), false))

        composeTestRule.onNodeWithText("komorebi belongs to the Bantu language family.").assertIsDisplayed()
    }

    @Test
    fun `build the word completes by tapping tiles`() {
        start(BuildFixture)

        tap(poolTile("tree", "Old Japanese", "800s"))
        tap("tree, Old Japanese, in slot 1. Tap to take back")
        tap(poolTile("tree", "Old Japanese", "800s"))
        tap(poolTile("leak", "Middle Japanese", "1300s"))
        assertEquals(null, answered())
        tap(poolTile("sun", "Japanese", "1700s"))

        assertEquals(Answer.Order(listOf(0, 1, 2)), answered()?.answer)
        assertSheet("✓ Spot on!")
        composeTestRule.onNodeWithText("1. tree — Old Japanese, 800s").assertExists()
    }

    @Test
    fun `build the word in the wrong order shows the right one`() {
        start(BuildFixture)

        tap(poolTile("sun", "Japanese", "1700s"))
        tap(poolTile("leak", "Middle Japanese", "1300s"))
        tap(poolTile("tree", "Old Japanese", "800s"))

        composeTestRule.onNodeWithText("The right answer: tree → leak → sun").assertIsDisplayed()
    }

    @Test
    fun `build the word accepts a dragged tile`() {
        start(BuildFixture)
        val slot = node("Slot 3, empty").fetchSemanticsNode().boundsInRoot
        val tile = node(poolTile("sun", "Japanese", "1700s"))
        val delta: Offset = slot.center - tile.fetchSemanticsNode().boundsInRoot.center

        tile.performTouchInput {
            down(center)
            moveBy(delta / 2f)
            moveBy(delta / 2f)
            up()
        }
        composeTestRule.waitForIdle()

        node("sun, Japanese, in slot 3. Tap to take back").assertExists()
    }

    @Test
    fun `language family round shows options`() {
        start(FamilyFixture)
        node("Option B: Bantu").assertIsDisplayed()

        tap("Option A: Japonic")

        assertSheet("✓ Spot on!")
    }

    @Test
    fun `continue moves through the rounds to the results and records once`() {
        start(MeaningFixture, WhereFixture)

        tap("Option B: Light through leaves")
        composeTestRule.onNodeWithText("Continue").performClick()
        node("Option 2: Japan").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        node("20 XP so far").assertExists()
        composeTestRule.onNodeWithText("Continue").performClick()

        composeTestRule.waitUntil(TIMEOUT_MS) { viewModel.uiState.value is QuizUiState.Finished }
        assertEquals(2, progress.outcomes.single().correct)
    }

    @Test
    fun `close button leaves the quiz`() {
        start(MeaningFixture)

        tap("Close quiz")

        assertTrue(closed)
    }

    @Test
    fun `with animations off the sheet and options appear at once`() {
        Settings.Global.putFloat(
            ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
        start(WhereFixture)
        composeTestRule.mainClock.autoAdvance = false

        node("Option 1: Brazil").performClick()
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeByFrame()

        assertSheet("✗ Not quite")
    }

    private fun poolTile(
        form: String,
        language: String,
        era: String,
    ) = "$form, $language, $era. Tap to place"

    private fun hasState(value: String) =
        SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.StateDescription, value)

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val SHEET_SETTLE_MS = 2_000L
    }
}
