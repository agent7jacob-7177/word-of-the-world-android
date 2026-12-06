package com.code7.wordoftheworld.ui.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import com.code7.wordoftheworld.ui.today.TodayViewModel
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class WotwNavHostTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val testUiState =
        TodayViewModel.TodayUiState.Ready(
            com.code7.wordoftheworld.data.pack.Word(
                id = "test",
                word = "test",
                transliteration = "",
                partOfSpeech = com.code7.wordoftheworld.data.pack.PartOfSpeech.NOUN,
                meaning = "test",
                language =
                    com.code7.wordoftheworld.data.pack.Language(
                        name = "Test",
                        nativeName = "Test",
                        iso6393 = "test",
                        familyPath = emptyList(),
                        script = "Latn",
                        speakersApprox = "0",
                    ),
                regions = emptyList(),
                continent = com.code7.wordoftheworld.data.pack.Continent.NORTH_AMERICA,
                category = com.code7.wordoftheworld.data.pack.Category.EVERYDAY,
                etymology = emptyList(),
                culture = "",
                facts = emptyList(),
                relatedEnglish = emptyList(),
                sources = emptyList(),
                review =
                    com.code7.wordoftheworld.data.pack.Review(
                        status = com.code7.wordoftheworld.data.pack.ReviewStatus.DRAFT,
                    ),
            ),
            false,
        )

    @Test
    fun startsOnToday() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WotwNavHost(todayUiState = testUiState)
            }
        }
        composeTestRule.onNodeWithContentDescription("Streak in days", substring = true).assertIsDisplayed()
    }

    @Test
    fun playingTheUnlockedQuizOpensTheDailyQuizRoute() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WotwNavHost(todayUiState = testUiState)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(21_000)
        composeTestRule.onNodeWithContentDescription("Play today's quiz").performClick()
        composeTestRule.onNodeWithContentDescription("Close quiz").assertIsDisplayed()
    }

    @Test
    fun bottomBarHidesDuringTheQuiz() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WotwNavHost(todayUiState = testUiState)
            }
        }
        composeTestRule.onNodeWithTag("settings_nav").assertIsDisplayed()
        composeTestRule.mainClock.advanceTimeBy(21_000)
        composeTestRule.onNodeWithContentDescription("Play today's quiz").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_nav").assertDoesNotExist()
    }

    @Test
    fun bottomBarFollowsNavigationThatSkipsTheTabs() {
        lateinit var navController: NavHostController
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                navController = rememberNavController()
                WotwNavHost(navController = navController, todayUiState = testUiState)
            }
        }
        composeTestRule.runOnUiThread { navController.navigate(PassportRoute) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Passport").assertIsSelected()
    }

    @Test
    fun finishedQuizDoesNotComeBackWithTheTodayTab() {
        lateinit var navController: NavHostController
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                navController = rememberNavController()
                WotwNavHost(navController = navController, todayUiState = testUiState)
            }
        }
        composeTestRule.runOnUiThread { navController.navigate(QuizRoute(testUiState.word.id, "DAILY")) }
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread { navController.leaveQuizForPassport() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Passport").assertIsSelected()
        composeTestRule.onNodeWithText("Today").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread {
            assertFalse(navController.currentDestination?.hasRoute<QuizRoute>() == true)
        }
        composeTestRule.onNodeWithTag("settings_nav").assertIsDisplayed()
    }

    @Test
    fun clickingExploreTabShowsExploreScreen() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WotwNavHost(todayUiState = testUiState)
            }
        }
        composeTestRule.onNodeWithText("Explore").performClick()
        composeTestRule.waitUntil(5_000) {
            composeTestRule.onAllNodesWithText("unlocked word", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun clickingPassportTabShowsFavorites() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WotwNavHost(todayUiState = testUiState)
            }
        }
        composeTestRule.onNodeWithText("Passport").performClick()
        composeTestRule.onNodeWithText("Favorites").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("No favorites yet", substring = true).assertIsDisplayed()
    }

    @Test
    fun clickingSettingsTabShowsSettingsScreen() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WotwNavHost(todayUiState = testUiState)
            }
        }
        composeTestRule.onNodeWithTag("settings_nav").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Explorer", ignoreCase = false).assertIsDisplayed()
    }
}
