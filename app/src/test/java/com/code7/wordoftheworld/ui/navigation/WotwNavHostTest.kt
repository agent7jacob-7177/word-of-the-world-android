package com.code7.wordoftheworld.ui.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class WotwNavHostTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun startsOnToday() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WotwNavHost()
            }
        }
        composeTestRule.onNodeWithText("Today screen").assertIsDisplayed()
    }

    @Test
    fun clickingExploreTabShowsExploreScreen() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WotwNavHost()
            }
        }
        composeTestRule.onNodeWithText("Explore").performClick()
        composeTestRule.onNodeWithText("Explore screen").assertIsDisplayed()
    }

    @Test
    fun clickingFavoritesTabShowsFavoritesScreen() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WotwNavHost()
            }
        }
        composeTestRule.onNodeWithText("Favorites").performClick()
        composeTestRule.onNodeWithText("Favorites screen").assertIsDisplayed()
    }

    @Test
    fun clickingSettingsTabShowsSettingsScreen() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WotwNavHost()
            }
        }
        composeTestRule.onNodeWithTag("settings_nav").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("APPEARANCE", ignoreCase = false).assertIsDisplayed()
    }
}
