package com.code7.wordoftheworld.ui.quiz

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.QuizRound
import com.code7.wordoftheworld.testing.ViewModelClearingRule
import com.code7.wordoftheworld.ui.quiz.results.QuizResultsScreen
import com.code7.wordoftheworld.ui.quiz.results.resultsState
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What TalkBack needs from the quiz. Every step is the semantics click that a TalkBack double tap sends, so
 * no test here can depend on a swipe, a drag or even a touch.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QuizAccessibilityTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val tmp = TemporaryFolder()

    // Inner to tmp, so ViewModels are cleared before their files go away.
    @get:Rule(order = 1)
    val viewModels = ViewModelClearingRule()

    private lateinit var viewModel: QuizViewModel

    @Test
    fun `meaning controls`() = assertControls(MeaningFixture, MeaningLabels, "Option B: Light through leaves")

    @Test
    fun `where controls`() = assertControls(WhereFixture, CountryLabels, "Option 2: Japan")

    @Test
    fun `fact or fiction controls`() = assertControls(FactFixture, FactLabels, "Answer: fact")

    @Test
    fun `build the word controls`() = assertControls(BuildFixture, TileLabels, *TileLabels.toTypedArray())

    @Test
    fun `language family controls`() = assertControls(FamilyFixture, FamilyLabels, "Option A: Japonic")

    @Test
    fun `map pins are described`() {
        start(WhereFixture)
        listOf("1: Brazil", "2: Japan", "3: India", "4: Turkey").forEach {
            compose.onNodeWithContentDescription("Map pin $it").assertExists()
        }
    }

    @Test
    fun `slots say whether they are filled`() {
        start(BuildFixture)
        (1..3).forEach { compose.onNodeWithContentDescription("Slot $it, empty").assertExists() }

        click(TileLabels[0])

        compose.onNodeWithContentDescription("Slot 1, filled").assertExists()
        compose.onNodeWithContentDescription("Slot 2, empty").assertExists()
    }

    @Test
    fun `fact or fiction is completed with the fact button`() {
        start(FactFixture)
        click("Answer: fact")
        assertEquals(AnswerState(Answer.Fact(true), correct = true), answered())
    }

    @Test
    fun `fact or fiction is completed with the fiction button`() {
        start(FactFixture)
        click("Answer: fiction")
        assertEquals(AnswerState(Answer.Fact(false), correct = false), answered())
    }

    @Test
    fun `build the word is completed by tapping tiles`() {
        start(BuildFixture)
        TileLabels.forEach(::click)
        assertEquals(AnswerState(Answer.Order(listOf(0, 1, 2)), correct = true), answered())
    }

    @Test
    fun `a misplaced tile is taken back by tapping it`() {
        start(BuildFixture)
        click(TileLabels[1])
        click("leak, Middle Japanese, in slot 1. Tap to take back")
        TileLabels.forEach(::click)
        assertEquals(AnswerState(Answer.Order(listOf(0, 1, 2)), correct = true), answered())
    }

    @Test
    fun `a right answer is announced`() {
        start(MeaningFixture)
        assertNothingAnnounced()
        click("Option B: Light through leaves")
        assertAnnounced("✓ Spot on!", "komorebi: Sunlight filtering through the leaves of trees on a summer day")
    }

    @Test
    fun `a wrong answer is announced with the right one`() {
        start(MeaningFixture)
        click("Option A: Dusk sadness")
        assertAnnounced("✗ Not quite", "The right answer: Light through leaves")
    }

    @Test
    fun `the final result is announced`() {
        start(MeaningFixture)
        click("Option A: Dusk sadness")
        compose.onNodeWithText("Continue").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(TIMEOUT_MS) { viewModel.uiState.value is QuizUiState.Finished }
        compose.waitForIdle()

        assertAnnounced("0 of 1 correct")
    }

    @Test
    fun `results controls`() {
        compose.setContent {
            WordOfTheWorldTheme(dynamicColor = false) {
                QuizResultsScreen(resultsState(), onShareStamp = {}, onOpenPassport = {}, onDone = {})
            }
        }
        compose.waitForIdle()

        assertEquals(setOf("Share stamp", "See passport", "Done"), assertEveryControlIsUsable())
        assertAnnounced("Perfect round!")
    }

    /** The round offers exactly [labels] and Close; after [answers] also Continue; all are big enough. */
    private fun assertControls(
        round: QuizRound,
        labels: List<String>,
        vararg answers: String,
    ) {
        start(round)
        assertEquals((labels + CLOSE).toSet(), assertEveryControlIsUsable())

        answers.forEach(::click)

        val after = assertEveryControlIsUsable()
        assertTrue("$after", after.containsAll(listOf(CLOSE, "Continue")))
    }

    /**
     * Every clickable node has a label and a 48dp target that no other target takes a part of. Returns the
     * labels. Controls must themselves be that big; only the Close icon may rely on the target that Compose
     * extends past what is drawn, which is worth something as long as nothing overlaps it.
     */
    private fun assertEveryControlIsUsable(): Set<String> {
        val controls = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertFalse("No controls", controls.isEmpty())
        controls.forEach { control ->
            assertTrue("No label: ${control.config}", control.label().isNotBlank())
            val target = if (control.label() == CLOSE) control.touchBoundsInRoot else control.boundsInRoot
            val least = MIN_TARGET_DP * compose.density.density
            assertTrue("${control.label()} is $target", target.width >= least && target.height >= least)
        }
        val enabled = controls.filter { SemanticsProperties.Disabled !in it.config }
        enabled.forEachIndexed { i, first ->
            enabled.drop(i + 1).forEach { second ->
                assertFalse(
                    "${first.label()} overlaps ${second.label()}",
                    overlap(first.touchBoundsInRoot, second.touchBoundsInRoot),
                )
            }
        }
        return controls.map { it.label() }.toSet()
    }

    private fun overlap(
        a: Rect,
        b: Rect,
    ): Boolean = a.overlaps(b) && a.intersect(b).let { it.width > ROUNDING_PX && it.height > ROUNDING_PX }

    private fun SemanticsNode.label(): String {
        val description = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString()
        return description.ifBlank { config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString { it.text } }
    }

    private fun assertAnnounced(vararg texts: String) {
        val matcher = texts.map { hasText(it) }.reduce { all, next -> all and next }
        compose.onNode(PoliteRegion and matcher).assertIsDisplayed()
    }

    private fun assertNothingAnnounced() = compose.onNode(PoliteRegion).assertDoesNotExist()

    private fun start(vararg rounds: QuizRound) {
        viewModel =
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
            WordOfTheWorldTheme(dynamicColor = false) {
                QuizContent(state, viewModel::answer, viewModel::next, onClose = {}, onOpenPassport = {})
            }
        }
        compose.waitUntil(TIMEOUT_MS) { viewModel.uiState.value is QuizUiState.Playing }
        compose.waitForIdle()
    }

    private fun click(description: String) {
        compose.onNodeWithContentDescription(description).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun answered(): AnswerState? = (viewModel.uiState.value as QuizUiState.Playing).answered

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val MIN_TARGET_DP = 48
        const val ROUNDING_PX = 1f
        const val CLOSE = "Close quiz"
        val PoliteRegion = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        val MeaningLabels =
            listOf(
                "Option A: Dusk sadness",
                "Option B: Light through leaves",
                "Option C: Rain smell",
                "Option D: Forest walk",
            )
        val CountryLabels = listOf("Option 1: Brazil", "Option 2: Japan", "Option 3: India", "Option 4: Turkey")
        val FactLabels = listOf("Answer: fiction", "Answer: fact")
        val TileLabels =
            listOf(
                "tree, Old Japanese, 800s. Tap to place",
                "leak, Middle Japanese, 1300s. Tap to place",
                "sun, Japanese, 1700s. Tap to place",
            )
        val FamilyLabels =
            listOf("Option A: Japonic", "Option B: Bantu", "Option C: Uralic", "Option D: Romance")
    }
}
