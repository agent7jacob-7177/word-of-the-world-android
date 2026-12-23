package com.code7.wordoftheworld.ui.quiz

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.QuizRound
import com.code7.wordoftheworld.testing.ViewModelClearingRule
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent.RIGHT
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent.TILE_PICKED
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent.TILE_PLACED
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent.WRONG
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.feedback.RecordingTouchFeedback
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The exact events of the rounds (docs/TOUCH_FEEDBACK.md): one grade per round, tiles, and the silent cases. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QuizFeedbackTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val tmp = TemporaryFolder()

    @get:Rule(order = 1)
    val viewModels = ViewModelClearingRule()

    private val feedback = RecordingTouchFeedback()

    private fun played(): List<FeedbackEvent> = feedback.played.toList()

    private fun tap(description: String) {
        compose.onNodeWithContentDescription(description).performClick()
        compose.waitForIdle()
    }

    private fun startViewModel(vararg rounds: QuizRound): QuizViewModel {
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
        compose.setContent {
            val state by viewModel.uiState.collectAsState()
            CompositionLocalProvider(LocalTouchFeedback provides feedback) {
                WordOfTheWorldTheme(dynamicColor = false) {
                    QuizContent(state, viewModel::answer, viewModel::next, onClose = {}, onOpenPassport = {})
                }
            }
        }
        compose.waitUntil(5_000) { viewModel.uiState.value is QuizUiState.Playing }
        compose.waitForIdle()
        return viewModel
    }

    @Test
    fun `a right and a wrong answer play one grade each, also two rights in a row`() {
        val state = mutableStateOf(playing(MeaningFixture))
        compose.setContent {
            CompositionLocalProvider(LocalTouchFeedback provides feedback) {
                WordOfTheWorldTheme(dynamicColor = false) {
                    QuizContent(state.value, {}, {}, {}, {})
                }
            }
        }
        compose.waitForIdle()
        assertEquals(emptyList<FeedbackEvent>(), played())

        state.value = playing(MeaningFixture, Answer.Option(1))
        compose.waitForIdle()
        assertEquals(listOf(RIGHT), played())

        state.value = playing(WhereFixture)
        compose.waitForIdle()
        state.value = playing(WhereFixture, Answer.Option(1))
        compose.waitForIdle()
        assertEquals(listOf(RIGHT, RIGHT), played())

        state.value = playing(FactFixture)
        compose.waitForIdle()
        state.value = playing(FactFixture, Answer.Fact(false))
        compose.waitForIdle()
        assertEquals(listOf(RIGHT, RIGHT, WRONG), played())
    }

    @Test
    fun `rotation and restoring an answered round are silent`() {
        val restoration = StateRestorationTester(compose)
        val state = mutableStateOf(playing(MeaningFixture))
        restoration.setContent {
            CompositionLocalProvider(LocalTouchFeedback provides feedback) {
                WordOfTheWorldTheme(dynamicColor = false) {
                    QuizContent(state.value, {}, {}, {}, {})
                }
            }
        }
        state.value = playing(MeaningFixture, Answer.Option(0))
        compose.waitForIdle()
        assertEquals(listOf(WRONG), played())

        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()

        assertEquals(listOf(WRONG), played())
    }

    @Test
    fun `a screen that appears already answered is silent`() {
        compose.setContent {
            CompositionLocalProvider(LocalTouchFeedback provides feedback) {
                WordOfTheWorldTheme(dynamicColor = false) {
                    QuizContent(playing(MeaningFixture, Answer.Option(1)), {}, {}, {}, {})
                }
            }
        }
        compose.waitForIdle()

        assertEquals(emptyList<FeedbackEvent>(), played())
    }

    @Test
    fun `tiles are placed, taken back and then graded`() {
        val viewModel = startViewModel(BuildFixture)

        tap("tree, Old Japanese, 800s. Tap to place")
        assertEquals(listOf(TILE_PLACED), played())

        tap("tree, Old Japanese, in slot 1. Tap to take back")
        assertEquals(listOf(TILE_PLACED, TILE_PICKED), played())

        tap("tree, Old Japanese, 800s. Tap to place")
        tap("leak, Middle Japanese, 1300s. Tap to place")
        tap("sun, Japanese, 1700s. Tap to place")

        assertEquals(Answer.Order(listOf(0, 1, 2)), (viewModel.uiState.value as QuizUiState.Playing).answered?.answer)
        assertEquals(
            listOf(TILE_PLACED, TILE_PICKED, TILE_PLACED, TILE_PLACED, TILE_PLACED, RIGHT),
            played(),
        )
    }

    @Test
    fun `a dragged tile plays pick at the start and place at the drop, a drop on nothing only the pick`() {
        startViewModel(BuildFixture)
        val slot = compose.onNodeWithContentDescription("Slot 3, empty").fetchSemanticsNode().boundsInRoot
        val tile = compose.onNodeWithContentDescription("sun, Japanese, 1700s. Tap to place")
        val delta: Offset = slot.center - tile.fetchSemanticsNode().boundsInRoot.center

        tile.performTouchInput {
            down(center)
            moveBy(delta / 2f)
            moveBy(delta / 2f)
            up()
        }
        compose.waitForIdle()
        assertEquals(listOf(TILE_PICKED, TILE_PLACED), played())

        // Taken out of the slot and dropped over nothing: picked, never placed.
        compose.onNodeWithContentDescription("sun, Japanese, in slot 3. Tap to take back").performTouchInput {
            down(center)
            moveBy(Offset(0f, -5000f))
            up()
        }
        compose.waitForIdle()
        assertEquals(listOf(TILE_PICKED, TILE_PLACED, TILE_PICKED), played())
    }
}
