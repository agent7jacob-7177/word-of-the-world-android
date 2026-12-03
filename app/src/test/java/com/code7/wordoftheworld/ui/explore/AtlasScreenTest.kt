package com.code7.wordoftheworld.ui.explore

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/** Progress line, next-unlock row and atlas (task 384), on the bundled 365-word pack. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class AtlasScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private lateinit var database: WotwDatabase
    private lateinit var pack: PackRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database =
            Room
                .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), WotwDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        pack =
            PackRepository(
                bundled = PackSource { File("src/main/assets/content/pack.json").readText() },
                cacheFile = File("build/tmp/atlas-test-no-cache.json"),
                json = Json { ignoreUnknownKeys = true },
                io = Dispatchers.Unconfined,
            )
        runBlocking { pack.load() }
    }

    private val viewModels = mutableListOf<ExploreViewModel>()

    @After
    fun tearDown() {
        // Stop their database collectors before the database closes.
        viewModels.forEach { it.viewModelScope.cancel() }
        Dispatchers.resetMain()
        database.close()
    }

    private fun viewModel(day: Long) =
        ExploreViewModel(pack, UserRepository(database.userDao(), Dispatchers.Unconfined)) {
            LAUNCH.plusDays(day - 1)
        }.also { viewModels += it }

    private fun showAtlas(
        state: ExploreUiState,
        onBack: () -> Unit = {},
    ) = rule.setContent { WordOfTheWorldTheme { AtlasScreen(state, onBack) } }

    @Test
    fun weekAndMilestoneIgnoreSearchAndFilter() {
        val viewModel = viewModel(day = 42)
        val before = viewModel.uiState.value
        viewModel.setQuery("zzzz")
        viewModel.setContinent("Europe")
        val after = viewModel.uiState.value

        assertEquals((1L..7L).map { LAUNCH.plusDays(41 + it) }, before.comingWeek.map { it.date })
        assertEquals(Milestone(50, LocalDate.of(2027, 2, 19)), before.nextMilestone)
        assertEquals(before.comingWeek, after.comingWeek)
        assertEquals(before.nextMilestone, after.nextMilestone)
        assertEquals(before.totalCountries, after.totalCountries)
    }

    @Test
    fun milestonesStepByFiftyAndEndAtTheWholeCalendar() {
        assertEquals(
            100,
            viewModel(day = 50)
                .uiState.value.nextMilestone
                ?.words,
        )
        assertEquals(Milestone(365, LAUNCH.plusDays(364)), viewModel(day = 360).uiState.value.nextMilestone)
        assertNull(viewModel(day = 365).uiState.value.nextMilestone)
    }

    @Test
    fun atlasShowsCountsAndBackWorks() {
        var back = false
        showAtlas(viewModel(day = 42).uiState.value) { back = true }

        rule.onNodeWithText("of 365 words", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Coming this week", ignoreCase = true).assertExists()
        rule.onNodeWithText("Next milestone: 50 words on", substring = true).assertExists()
        rule.onNodeWithContentDescription("Back").performClick()
        assertEquals(true, back)
    }

    @Test
    fun comingWeekShowsNoWordLanguageOrMeaning() {
        val real = pack.pack.value!!
        val secret =
            real.copy(
                words =
                    real.words.map {
                        it.copy(word = "SECRET", meaning = "SECRET", language = it.language.copy(name = "SECRET"))
                    },
            )
        val secretPack =
            PackRepository(
                bundled =
                    PackSource {
                        Json.encodeToString(
                            com.code7.wordoftheworld.data.pack.Pack
                                .serializer(),
                            secret,
                        )
                    },
                cacheFile = File("build/tmp/atlas-secret-no-cache.json"),
                json = Json { ignoreUnknownKeys = true },
                io = Dispatchers.Unconfined,
            )
        runBlocking { secretPack.load() }
        pack = secretPack
        val state = viewModel(day = 42).uiState.value
        rule.setContent {
            WordOfTheWorldTheme {
                AtlasScreen(state, onBack = {})
                NextUnlockRow(state.nextUnlock!!)
            }
        }

        rule.onNodeWithText("SECRET", substring = true, ignoreCase = true, useUnmergedTree = true).assertDoesNotExist()
        rule
            .onNodeWithContentDescription("SECRET", substring = true, ignoreCase = true, useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @Test
    fun afterTheLastDayTheAtlasSaysComplete() {
        showAtlas(viewModel(day = 400).uiState.value)

        rule.onNodeWithText("365 of 365 · complete").assertExists()
        rule.onNodeWithText("Coming this week", ignoreCase = true).assertDoesNotExist()
        rule.onNodeWithText("Next milestone", substring = true).assertDoesNotExist()
    }

    @Test
    fun exploreShowsTheProgressLineAndTomorrowAndOpensTheAtlas() {
        var opened = false
        val viewModel = viewModel(day = 42)
        rule.setContent {
            WordOfTheWorldTheme {
                ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null, onOpenAtlas = {
                    opened =
                        true
                })
            }
        }

        rule.onNodeWithText("Unlocks tomorrow · ", substring = true).assertExists()
        rule.onNodeWithText("42 of 365 unlocked").performClick()
        assertEquals(true, opened)
    }

    @Test
    fun progressLineSaysCompleteAndHasNoNextUnlock() {
        val viewModel = viewModel(day = 366)
        rule.setContent { WordOfTheWorldTheme { ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null) } }

        rule.onNodeWithText("365 of 365 · complete").assertExists()
        rule.onNodeWithText("Unlocks", substring = true).assertDoesNotExist()
    }

    @Test
    fun beforeLaunchTheNextUnlockCountsDaysAndNoWeekIsShown() {
        val viewModel = viewModel(day = -28)
        assertEquals(emptyList<ComingDay>(), viewModel.uiState.value.comingWeek)
        val next = viewModel.uiState.value.nextUnlock!!
        rule.setContent { WordOfTheWorldTheme { NextUnlockRow(next) } }

        rule.onNodeWithText("Unlocks in 29 days · ", substring = true).assertExists()
    }

    private companion object {
        val LAUNCH: LocalDate = LocalDate.of(2027, 1, 1)
    }
}
