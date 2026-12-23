package com.code7.wordoftheworld.ui.explore

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.pack.bundled
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.testing.ViewModelClearingRule
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.feedback.RecordingTouchFeedback
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Touch feedback of Explore (docs/TOUCH_FEEDBACK.md), on the bundled pack, day 42. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ExploreFeedbackTest {
    @get:Rule
    val rule = createComposeRule()

    @get:Rule
    val tmp = TemporaryFolder()

    @get:Rule(order = 1)
    val viewModels = ViewModelClearingRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database =
        Room.inMemoryDatabaseBuilder(context, WotwDatabase::class.java).allowMainThreadQueries().build()
    private val feedback = RecordingTouchFeedback()
    private val opened = mutableListOf<String>()

    @After
    fun tearDown() {
        viewModels.clearViewModels()
        database.close()
    }

    @Test
    fun draggingTheListTicksAsRowsPassAndOnlyThen() {
        rule.setContent { Screen(viewModel()) }
        rule.onNodeWithText("List").performClick()
        assertEquals(emptyList<FeedbackEvent>(), feedback.played.filter { it != FeedbackEvent.SELECT })

        rule.onNodeWithTag(EXPLORE_LIST_TAG).performTouchInput { swipeUp(durationMillis = SLOW_MS) }
        rule.waitForIdle()

        val ticks = feedback.played.size
        assertTrue("ticks: $ticks", ticks >= 1)
        assertEquals(List(ticks) { FeedbackEvent.TICK }, feedback.played)
    }

    @Test
    fun draggingBackUpTicksToo() {
        rule.setContent { Screen(viewModel()) }
        rule.onNodeWithText("List").performClick()
        rule.onNodeWithTag(EXPLORE_LIST_TAG).performScrollToIndex(FAR)
        rule.waitForIdle()
        assertEquals(emptyList<FeedbackEvent>(), feedback.played)

        rule.onNodeWithTag(EXPLORE_LIST_TAG).performTouchInput {
            swipeDown(durationMillis = SLOW_MS)
        }
        rule.waitForIdle()

        assertTrue(feedback.played.isNotEmpty())
        assertEquals(setOf(FeedbackEvent.TICK), feedback.played.toSet())
    }

    @Test
    fun theFlingAfterTheFingerLiftsIsSilent() {
        rule.setContent { Screen(viewModel()) }
        rule.onNodeWithText("List").performClick()
        val list = rule.onNodeWithTag(EXPLORE_LIST_TAG)

        fun offset() = list.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

        list.performTouchInput {
            down(center)
            repeat(DRAG_STEPS) {
                moveBy(
                    androidx.compose.ui.geometry
                        .Offset(0f, -DRAG_STEP_PX),
                    delayMillis = STEP_MS,
                )
            }
        }
        val during = feedback.played.toList()
        val before = offset()
        list.performTouchInput { up() }
        rule.waitForIdle()

        assertTrue("the list flung on", offset() > before)
        assertTrue(during.isNotEmpty())
        assertEquals(during, feedback.played)
    }

    @Test
    fun scrollingByTheAppFilteringAndRestoringAreSilent() {
        val viewModel = viewModel()
        val restoration = StateRestorationTester(rule)
        restoration.setContent { Screen(viewModel) }
        rule.onNodeWithText("List").performClick()
        feedback.played.clear()

        rule.onNodeWithTag(EXPLORE_LIST_TAG).performScrollToIndex(FAR)
        rule.waitForIdle()
        viewModel.setContinent("Africa")
        rule.waitForIdle()
        viewModel.setQuery("a")
        rule.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        rule.waitForIdle()

        assertEquals(emptyList<FeedbackEvent>(), feedback.played)
    }

    @Test
    fun theSelectedWordScrollingIntoViewIsSilent() {
        val viewModel = viewModel()
        val far =
            viewModel.uiState.value.unlockedWords[FAR]
                .id
        rule.setContent { Screen(viewModel, selectedWordId = far) }
        rule.waitForIdle()

        assertEquals(emptyList<FeedbackEvent>(), feedback.played)
    }

    @Test
    fun aContinentChipAndClearingTheCountryFilterSelect() {
        val viewModel = viewModel()
        rule.setContent { Screen(viewModel) }

        rule.onNodeWithText("Africa").performClick()
        assertEquals(listOf(FeedbackEvent.SELECT), feedback.played)
        rule.onNodeWithText("All").performClick()
        assertEquals(listOf(FeedbackEvent.SELECT, FeedbackEvent.SELECT), feedback.played)

        feedback.played.clear()
        val india =
            viewModel.uiState.value.countryWords
                .getValue("IN")
        openCountry("India")
        rule.onNodeWithText("See all", substring = true).performClick()
        assertEquals(listOf(FeedbackEvent.WORD_OPENED), feedback.played)
        feedback.played.clear()
        rule.onNodeWithContentDescription("show all countries").performClick()
        assertEquals(listOf(FeedbackEvent.SELECT), feedback.played)
        assertTrue(india.unlocked.size + india.locked.size > 0)
    }

    @Test
    fun aCardOpensOncePerTap() {
        rule.setContent { Screen(viewModel()) }
        rule.onNodeWithText("List").performClick()

        rule.onNodeWithTag("explore-word-1").performClick()

        assertEquals(listOf(FeedbackEvent.WORD_OPENED), feedback.played)
        assertEquals(1, opened.size)
    }

    @Test
    fun aLockedCardIsLocked() {
        rule.setContent { Screen(viewModel()) }
        rule.onNodeWithText("List").performClick()
        rule.onNodeWithTag(EXPLORE_LIST_TAG).performScrollToNode(hasTestTag("explore-locked-0"))
        feedback.played.clear()

        rule.onNodeWithTag("explore-locked-0").performClick()

        assertEquals(listOf(FeedbackEvent.WORD_LOCKED), feedback.played)
        assertTrue(opened.isEmpty())
    }

    @Test
    fun aPinThatOpensASheetPlaysAndSoDoesTheWordOpenedFromIt() {
        val viewModel = viewModel()
        rule.setContent { Screen(viewModel) }
        val country =
            viewModel.uiState.value.countryWords.values
                .first { it.unlocked.size >= 2 }

        openCountry(country.name)
        assertEquals(listOf(FeedbackEvent.WORD_OPENED), feedback.played)

        rule.onNodeWithText(country.unlocked.first().wordText).performClick()
        assertEquals(listOf(FeedbackEvent.WORD_OPENED, FeedbackEvent.WORD_OPENED), feedback.played)
        assertEquals(1, opened.size)
    }

    @Test
    fun aPinWithOnlyLockedWordsIsLockedAndClosingTheSheetIsSilent() {
        val viewModel = viewModel()
        rule.setContent { Screen(viewModel) }
        val country =
            viewModel.uiState.value.countryWords.values
                .first { it.unlocked.isEmpty() }

        openCountry(country.name)
        rule.onNodeWithContentDescription("Close sheet").performClick()

        assertEquals(listOf(FeedbackEvent.WORD_LOCKED), feedback.played)
    }

    @Composable
    private fun Screen(
        viewModel: ExploreViewModel,
        selectedWordId: String? = null,
    ) {
        CompositionLocalProvider(LocalTouchFeedback provides feedback) {
            WordOfTheWorldTheme {
                ExploreScreen(
                    onOpen = { opened += it },
                    viewModel = viewModel,
                    settings = null,
                    selectedWordId = selectedWordId,
                )
            }
        }
    }

    private fun openCountry(name: String) {
        rule.onNodeWithContentDescription("$name, ", substring = true).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun viewModel(): ExploreViewModel {
        val pack =
            PackRepository(
                bundled = PackSource.bundled(),
                cacheFile = Path(File(tmp.root, "pack.json").path),
                json = Json { ignoreUnknownKeys = true },
                io = Dispatchers.Unconfined,
            )
        runBlocking { pack.load() }
        return viewModels.track(
            ExploreViewModel(
                pack,
                UserRepository(database.userDao(), Dispatchers.Unconfined),
                clock = { LocalDate(2027, 2, 11) },
            ),
        )
    }

    private companion object {
        const val FAR = 30
        const val SLOW_MS = 600L
        const val DRAG_STEPS = 10
        const val DRAG_STEP_PX = 60f
        const val STEP_MS = 10L
    }
}
