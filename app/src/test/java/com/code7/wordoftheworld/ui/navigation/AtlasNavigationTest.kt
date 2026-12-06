package com.code7.wordoftheworld.ui.navigation

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Explore -> atlas -> back, with the real nav host and app container. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class AtlasNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    private fun openAtlasWithSearchAndContinent() {
        compose.setContent { WotwNavHost() }
        compose.onNodeWithText("Explore").performClick()
        waitForText("unlocked")
        compose.onNode(hasSetTextAction()).performTextInput("a")
        compose.onNodeWithText("Asia").performClick()
        compose.onNodeWithText("Asia").assertIsSelected()
        compose.onNodeWithText(" of 730 unlocked", substring = true).performClick()
        waitForText("Your atlas")
    }

    private fun waitForText(text: String) {
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertExploreKeptItsState() {
        compose.waitForIdle()
        compose.onNodeWithText("Your atlas").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).assert(hasText("a"))
        compose.onNodeWithText("Asia").assertIsSelected()
    }

    @Test
    fun backReturnsToExploreWithSearchAndContinentKept() {
        openAtlasWithSearchAndContinent()
        compose.onNodeWithContentDescription("Back").performClick()
        assertExploreKeptItsState()
    }

    @Test
    fun theExploreTabAlsoLeavesTheAtlas() {
        openAtlasWithSearchAndContinent()
        compose.onNodeWithText("Explore").performClick()
        assertExploreKeptItsState()
    }
}
