package com.code7.wordoftheworld.ui.explore

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.pack.bundled
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.screenshots.capture
import com.code7.wordoftheworld.screenshots.setScreenshotContent
import com.code7.wordoftheworld.testing.ViewModelClearingRule
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** List mode and the wiring of the sheets (task 382), on the bundled pack, day 42 (Thu 11 Feb 2027). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ExploreListTest {
    @get:Rule
    val rule = createComposeRule()

    @get:Rule
    val tmp = TemporaryFolder()

    // Inner to tmp, so ViewModels are cleared before their files go away.
    @get:Rule(order = 1)
    val viewModels = ViewModelClearingRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val database =
        Room
            .inMemoryDatabaseBuilder(context, WotwDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    private val opened = mutableListOf<String>()

    @After
    fun tearDown() {
        // Stop the ViewModels' database collectors before the database closes.
        viewModels.clearViewModels()
        database.close()
    }

    @Test
    fun listGolden() = golden("explore_list", darkTheme = false)

    @Test
    fun listDarkGolden() = golden("explore_list_dark", darkTheme = true)

    @Test
    fun theToggleSurvivesRecreation() {
        val viewModel = viewModel()
        val restoration = StateRestorationTester(rule)
        restoration.setContent { Screen(viewModel) }
        rule.onNodeWithText("List").performClick()

        restoration.emulateSavedInstanceStateRestore()

        rule.onNodeWithText("List").assertIsSelected()
        rule.onNodeWithText("UNLOCKED · 42").assertIsDisplayed()
    }

    @Test
    fun theMapKeepsItsPanAfterRecreationAndAVisitToTheList() {
        val viewModel = viewModel()
        val restoration = StateRestorationTester(rule)
        restoration.setContent { Screen(viewModel) }
        val opening = indiaX()
        rule.onNodeWithContentDescription("India, ", substring = true).performTouchInput {
            swipeLeft(startX = centerX, endX = centerX - SWIPE)
        }
        rule.waitForIdle()
        val panned = indiaX()
        assertTrue(panned < opening)

        restoration.emulateSavedInstanceStateRestore()
        assertEquals(panned, indiaX(), 1f)

        rule.onNodeWithText("List").performClick()
        rule.onNodeWithText("Map").performClick()
        assertEquals(panned, indiaX(), 1f)
    }

    @Test
    fun aNewFilterOpensTheListAtTheTop() {
        // Launch day: a single word is unlocked.
        val viewModel = viewModel(LocalDate(2027, 1, 1))
        rule.setContent { Screen(viewModel) }
        rule.onNodeWithText("List").performClick()
        val word =
            viewModel.uiState.value.unlockedWords
                .single()
        val here = ExploreViewModel.label(word.word.continent)
        val elsewhere = ExploreViewModel.label(Continent.entries.first { it != word.word.continent })

        viewModel.setContinent(elsewhere)
        rule.waitForIdle()
        rule.onNodeWithText("${elsewhere.uppercase()} · ", substring = true).assertIsDisplayed()
        viewModel.setContinent(here)
        rule.waitForIdle()

        rule.onNodeWithText("${here.uppercase()} · 1 UNLOCKED").assertIsDisplayed()
    }

    @Test
    fun theListKeepsItsPlaceAfterRecreationWithTheSameFilter() {
        val viewModel = viewModel()
        val restoration = StateRestorationTester(rule)
        restoration.setContent { Screen(viewModel) }
        rule.onNodeWithText("List").performClick()
        viewModel.setContinent("Africa")
        rule.waitForIdle()
        rule.onNodeWithTag(EXPLORE_LIST_TAG).performScrollToIndex(GOLDEN_INDEX)
        rule.waitForIdle()
        val place = listPlace()
        assertTrue(place > 0f)

        restoration.emulateSavedInstanceStateRestore()

        assertEquals(place, listPlace(), 0f)
    }

    @Test
    fun lockedCardsNeverShowTheirWordOrMeaningAndOpenTheTeaser() {
        val viewModel = viewModel()
        rule.setContent { Screen(viewModel) }
        rule.onNodeWithText("List").performClick()
        val next =
            viewModel.uiState.value.lockedWords
                .first()
        rule.onNodeWithTag(EXPLORE_LIST_TAG).performScrollToNode(
            androidx.compose.ui.test
                .hasContentDescription("locked, Tomorrow", substring = true),
        )
        assertSecret(next)

        rule.onNodeWithContentDescription("locked, Tomorrow", substring = true).performClick()

        rule.onNodeWithText("The word, its language and meaning stay hidden until that day.").assertExists()
        assertSecret(next)
        assertTrue(opened.isEmpty())
    }

    @Test
    fun searchLeavesLockedWordsOutAndShowsResultsInEitherMode() {
        val viewModel = viewModel()
        rule.setContent { Screen(viewModel) }

        viewModel.setQuery("a")
        rule.waitForIdle()

        val matches =
            viewModel.uiState.value.unlockedWords.size
        rule.onNodeWithText("$matches unlocked matches for “a”").assertExists()
        rule.onNodeWithText("soonest first").assertDoesNotExist()
        rule.onAllNodesWithContentDescription("locked,", substring = true).assertCountIsZero()
    }

    @Test
    fun aContinentFilterNamesTheSectionsAndAnEmptySearchSaysSo() {
        val viewModel = viewModel()
        rule.setContent { Screen(viewModel) }
        rule.onNodeWithText("List").performClick()

        viewModel.setContinent("Africa")
        rule.waitForIdle()
        rule.onNodeWithText("AFRICA · ", substring = true).assertExists()

        viewModel.setQuery("zzzzzz")
        rule.waitForIdle()
        rule.onNodeWithText("0 unlocked matches for “zzzzzz”").assertExists()
        rule.onNodeWithText("Locked words are left out of search", substring = true).assertExists()
    }

    @Test
    fun searchingForALockedWordFindsNothingAndNeverShowsIt() {
        val viewModel = viewModel()
        rule.setContent { Screen(viewModel) }
        val next =
            viewModel.uiState.value.lockedWords
                .first()

        viewModel.setQuery(next.meaning)
        rule.waitForIdle()

        rule.onNodeWithText("0 unlocked matches", substring = true).assertExists()
        rule.onAllNodesWithContentDescription("locked,", substring = true).assertCountIsZero()
    }

    @Test
    fun chipCountsShowOnlyWhileAContinentIsSelected() {
        val viewModel = viewModel()
        rule.setContent { Screen(viewModel) }
        rule.onNodeWithText("Search 42 unlocked words").assertExists()
        rule.onNodeWithText("255", useUnmergedTree = true).assertDoesNotExist()

        rule.onNodeWithText("Africa").performClick()
        rule.onNodeWithText("255", useUnmergedTree = true).assertExists()

        rule.onNodeWithText("All").performClick()
        assertNull(viewModel.selectedContinent.value)
    }

    @Test
    fun searchGolden() {
        val viewModel = viewModel()
        rule.setScreenshotContent { ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null) }
        rule.onNodeWithText("List").performClick()
        viewModel.setQuery("tree")
        rule.mainClock.advanceTimeBy(SETTLE_MS)
        rule.capture("explore_search")
    }

    @Test
    fun filterDarkGolden() {
        val viewModel = viewModel()
        rule.setScreenshotContent(
            darkTheme = true,
        ) { ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null) }
        rule.onNodeWithText("List").performClick()
        viewModel.setContinent("Africa")
        rule.waitForIdle()
        rule.onNodeWithTag(EXPLORE_LIST_TAG).performScrollToIndex(FILTER_INDEX)
        rule.mainClock.advanceTimeBy(SETTLE_MS)
        rule.capture("explore_filter_dark")
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi", fontScale = 2f)
    fun atLargeFontOnASmallPhoneTheHeaderScrollsAway() {
        val viewModel = viewModel()
        rule.setContent { Box(Modifier.height(SMALL_HEIGHT.dp)) { Screen(viewModel) } }
        rule.onNodeWithText("List").performClick()

        rule.onNodeWithTag(EXPLORE_LIST_TAG).performTouchInput { swipeUp() }
        rule.waitForIdle()
        rule.onNodeWithText("Explore").assertIsNotDisplayed()
        val list = rule.onNodeWithTag(EXPLORE_LIST_TAG).fetchSemanticsNode()
        assertEquals(SMALL_HEIGHT, list.size.height)

        repeat(SWIPES_BACK) { rule.onNodeWithTag(EXPLORE_LIST_TAG).performTouchInput { swipeDown() } }
        rule.waitForIdle()
        rule.onNodeWithText("Explore").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi", fontScale = 2f)
    fun atLargeFontDraggingTheHeaderUncoversTheNextUnlockUnderTheMap() {
        val viewModel = viewModel()
        rule.setContent { Box(Modifier.height(SMALL_HEIGHT.dp)) { Screen(viewModel) } }

        rule.onNodeWithText("42 of 730 unlocked").performTouchInput {
            swipeUp(startY = centerY, endY = centerY - SMALL_HEIGHT)
        }
        rule.waitForIdle()

        rule.onNodeWithText("Explore").assertIsNotDisplayed()
        rule.onNodeWithText("Unlocks tomorrow", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun atNormalFontTheHeaderStaysPut() {
        val viewModel = viewModel()
        rule.setContent { Box(Modifier.height(SMALL_HEIGHT.dp)) { Screen(viewModel) } }
        rule.onNodeWithText("List").performClick()

        rule.onNodeWithTag(EXPLORE_LIST_TAG).performTouchInput { swipeUp() }
        rule.waitForIdle()

        rule.onNodeWithText("Explore").assertIsDisplayed()
    }

    @Test
    fun seeAllOpensTheListForThatCountryWithATeaserBehindEachLockedCard() {
        val viewModel = viewModel()
        rule.setContent { Screen(viewModel) }
        val india =
            viewModel.uiState.value.countryWords
                .getValue("IN")
        openCountry("India")
        rule.onAllNodesWithContentDescription("India, Asia, locked", substring = true).onFirst().performClick()
        rule.onNodeWithText("The word, its language", substring = true).assertExists()
        // Closing the teaser goes back to the country sheet.
        rule.onNodeWithContentDescription("Close sheet").performClick()
        rule.onNodeWithText("See all ${india.unlocked.size + india.locked.size}", substring = true).performClick()

        rule.onNodeWithText("List").assertIsSelected()
        rule.onNodeWithText("INDIA · ${india.unlocked.size} UNLOCKED").assertExists()

        rule.onNodeWithContentDescription("show all countries").performClick()
        rule.onNodeWithText("UNLOCKED · 42").assertExists()
    }

    @Test
    fun aCountryWithOneWordOpensItsPeekOrTeaserDirectly() {
        val viewModel = viewModel()
        rule.setContent { Screen(viewModel) }
        val countries =
            viewModel.uiState.value.countryWords.values
                .filter { it.unlocked.size + it.locked.size == 1 }
        val unlocked = countries.first { it.unlocked.size == 1 }
        val locked = countries.first { it.locked.size == 1 }

        openCountry(unlocked.name)
        rule.onNodeWithText("Unlocked ", substring = true).assertExists()
        rule.onNodeWithText("Open word →").performClick()
        assertEquals(listOf(unlocked.unlocked.single().id), opened)
        rule.onNodeWithContentDescription("Close sheet").performClick()

        openCountry(locked.name)
        rule.onNodeWithText("The word, its language", substring = true).assertExists()
    }

    @Test
    fun beforeLaunchTheUnlockedPreviewWordsHaveNoUnlockDate() {
        val state = viewModel(LocalDate(2026, 12, 3)).uiState.value

        assertEquals(702, state.unlockedWords.size)
        assertTrue(state.unlockedWords.all { it.unlockDate == null })
        assertTrue(
            state.countryWords.values
                .flatMap { it.unlocked }
                .all { it.unlockDate == null },
        )
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun aSmallPhoneHasRoomInBothModes() {
        val viewModel = viewModel()
        // 640dp less the status bar and bottom navigation.
        rule.setContent { Box(Modifier.height(SMALL_HEIGHT.dp)) { Screen(viewModel) } }
        rule.onNodeWithText("Unlocks tomorrow", substring = true).assertIsDisplayed()

        rule.onNodeWithText("List").performClick()

        val list = rule.onNodeWithTag(EXPLORE_LIST_TAG).fetchSemanticsNode()
        assertTrue("list is ${list.size.height}px", list.size.height >= MIN_LIST_HEIGHT)
        rule.onNodeWithText("Today").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi", fontScale = 2f)
    fun atLargeFontALockedCardGrowsAndKeepsItsWaitInside() {
        val teaser =
            LockedTeaser("BR", "Brazil", Continent.SOUTH_AMERICA, LocalDate(2027, 2, 13), 2)
        rule.setScreenshotContent { LockedWordCard(teaser, {}, Modifier.width(CARD_WIDTH.dp)) }

        val card = rule.onNodeWithContentDescription("Brazil", substring = true).fetchSemanticsNode()
        val wait = rule.onNodeWithText("in 2 days", useUnmergedTree = true).fetchSemanticsNode()
        assertTrue(wait.boundsInRoot.bottom <= card.boundsInRoot.bottom)
        assertTrue(wait.size.height >= MIN_PILL_HEIGHT)
    }

    private fun golden(
        name: String,
        darkTheme: Boolean,
    ) {
        val viewModel = viewModel()
        rule.setScreenshotContent(darkTheme) { ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null) }
        rule.onNodeWithText("List").performClick()
        // Scroll so the golden shows both the last unlocked cards and the first locked ones.
        rule.onNodeWithTag(EXPLORE_LIST_TAG).performScrollToIndex(GOLDEN_INDEX)
        rule.mainClock.advanceTimeBy(SETTLE_MS)
        rule.capture(name)
    }

    @Composable
    private fun Screen(viewModel: ExploreViewModel) {
        WordOfTheWorldTheme { ExploreScreen(onOpen = { opened += it }, viewModel = viewModel, settings = null) }
    }

    private fun openCountry(name: String) {
        rule.onNodeWithContentDescription("$name, ", substring = true).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun listPlace(): Float =
        rule
            .onNodeWithTag(EXPLORE_LIST_TAG)
            .fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange]
            .value()

    private fun indiaX(): Float =
        rule
            .onNodeWithContentDescription("India, ", substring = true)
            .fetchSemanticsNode()
            .positionInRoot.x

    private fun SemanticsNodeInteractionCollection.assertCountIsZero() {
        assertTrue(fetchSemanticsNodes().isEmpty())
    }

    private fun assertSecret(locked: LockedWordEntry) {
        fun collect(node: SemanticsNode): List<String> =
            node.config
                .getOrNull(SemanticsProperties.Text)
                .orEmpty()
                .map { it.text } +
                node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                node.children.flatMap(::collect)
        val rendered = collect(rule.onRoot(useUnmergedTree = true).fetchSemanticsNode()).joinToString("\n")
        assertFalse(rendered, rendered.contains(locked.wordText))
        assertFalse(rendered, rendered.contains(locked.meaning))
    }

    private fun viewModel(today: LocalDate = LocalDate(2027, 2, 11)): ExploreViewModel {
        val pack =
            PackRepository(
                bundled = PackSource.bundled(),
                cacheFile = Path(File(tmp.root, "pack.json").path),
                json = Json { ignoreUnknownKeys = true },
                io = Dispatchers.Unconfined,
            )
        runBlocking { pack.load() }
        return viewModels.track(
            ExploreViewModel(pack, UserRepository(database.userDao(), Dispatchers.Unconfined), clock = { today }),
        )
    }

    private companion object {
        const val GOLDEN_INDEX = 40
        const val FILTER_INDEX = 6
        const val SWIPES_BACK = 3
        const val CARD_WIDTH = 141
        const val MIN_PILL_HEIGHT = 24
        const val SWIPE = 200f
        const val SETTLE_MS = 3_000L
        const val SMALL_HEIGHT = 536
        const val MIN_LIST_HEIGHT = 250
    }
}
