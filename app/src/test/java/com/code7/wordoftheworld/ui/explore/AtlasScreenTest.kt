package com.code7.wordoftheworld.ui.explore

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.testing.MainDispatcherRule
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.io.files.Path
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

/** Progress line, next-unlock row and atlas (task 384), on the bundled two-year (730-word) pack. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class AtlasScreenTest {
    @get:Rule
    val rule = createComposeRule()

    @get:Rule(order = 1)
    val main = MainDispatcherRule()

    private lateinit var database: WotwDatabase
    private lateinit var pack: PackRepository

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), WotwDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        pack =
            PackRepository(
                bundled =
                    PackSource {
                        File(
                            "../shared/src/commonMain/composeResources/files/content/pack.json",
                        ).readText()
                    },
                cacheFile = Path(File("build/tmp/atlas-test-no-cache.json").path),
                json = Json { ignoreUnknownKeys = true },
                io = Dispatchers.Unconfined,
            )
        runBlocking { pack.load() }
    }

    @After
    fun tearDown() {
        // Stop their database collectors before the database closes.
        main.clearViewModels()
        database.close()
    }

    private fun viewModel(day: Long) =
        ExploreViewModel(pack, UserRepository(database.userDao(), Dispatchers.Unconfined)) {
            LAUNCH.plus(day - 1, DateTimeUnit.DAY)
        }.let(main::track)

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

        assertEquals((1L..7L).map { LAUNCH.plus(41 + it, DateTimeUnit.DAY) }, before.comingWeek.map { it.date })
        assertEquals(Milestone(50, LocalDate(2027, 2, 19)), before.nextMilestone)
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
        assertEquals(
            Milestone(400, LAUNCH.plus(399, DateTimeUnit.DAY)),
            viewModel(day = 365).uiState.value.nextMilestone,
        )
        assertEquals(
            Milestone(730, LAUNCH.plus(729, DateTimeUnit.DAY)),
            viewModel(day = 720).uiState.value.nextMilestone,
        )
        assertNull(viewModel(day = 730).uiState.value.nextMilestone)
    }

    @Test
    fun atlasShowsCountsAndBackWorks() {
        var back = false
        showAtlas(viewModel(day = 42).uiState.value) { back = true }

        rule.onNodeWithText("of 730 words", useUnmergedTree = true).assertExists()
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
                cacheFile = Path(File("build/tmp/atlas-secret-no-cache.json").path),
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
        showAtlas(viewModel(day = 800).uiState.value)

        rule.onNodeWithText("730 of 730 · complete").assertExists()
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
        rule.onNodeWithText("42 of 730 unlocked").performClick()
        assertEquals(true, opened)
    }

    @Test
    fun progressLineSaysCompleteAndHasNoNextUnlock() {
        val viewModel = viewModel(day = 731)
        rule.setContent { WordOfTheWorldTheme { ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null) } }

        rule.onNodeWithText("730 of 730 · complete").assertExists()
        rule.onNodeWithText("Unlocks", substring = true).assertDoesNotExist()
    }

    @Test
    fun beforeLaunchTheNextUnlockIsTomorrowsWordAndTheWeekIsShown() {
        // 3 Dec 2026: today's word is day 702 (the schedule wraps), so days 1-702 are unlocked (task 551).
        val viewModel = viewModel(day = -28)
        assertEquals(702, viewModel.uiState.value.unlockedCount)
        assertEquals(7, viewModel.uiState.value.comingWeek.size)
        val next = viewModel.uiState.value.nextUnlock!!
        rule.setContent { WordOfTheWorldTheme { NextUnlockRow(next) } }

        rule.onNodeWithText("Unlocks tomorrow · ", substring = true).assertExists()
    }

    private companion object {
        val LAUNCH: LocalDate = LocalDate(2027, 1, 1)
    }
}
