package com.code7.wordoftheworld

import android.view.KeyEvent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.code7.wordoftheworld.R
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * End-to-end smoke tests that exercise the full app via the real
 * WotwApp container (bundled pack, real Room, real DataStore).
 *
 * No sleeps; all waits use [waitUntil].
 */
class SmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val ctx get() = composeRule.activity

    private fun pressBack() {
        val instrumentation = androidx.test.InstrumentationRegistry.getInstrumentation()
        val backEvent = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)
        instrumentation.sendKeySync(backEvent)
    }

    // ── (a) App launches and bottom bar shows Today, Explore, Favorites, Settings ──

    @Test
    fun bottomBarShowsAllTabs() {
        val today = ctx.getString(R.string.tab_today)
        val explore = ctx.getString(R.string.tab_explore)
        val favorites = ctx.getString(R.string.tab_favorites)
        val settings = ctx.getString(R.string.tab_settings)

        composeRule.waitUntil(timeoutMillis = 10_000) {
            val todayNodes = composeRule.onAllNodesWithText(today, ignoreCase = true).fetchSemanticsNodes()
            val exploreNodes = composeRule.onAllNodesWithText(explore, ignoreCase = true).fetchSemanticsNodes()
            val favNodes = composeRule.onAllNodesWithText(favorites, ignoreCase = true).fetchSemanticsNodes()
            val settingsNodes = composeRule.onAllNodesWithText(settings, ignoreCase = true).fetchSemanticsNodes()
            todayNodes.isNotEmpty() && exploreNodes.isNotEmpty() &&
                favNodes.isNotEmpty() && settingsNodes.isNotEmpty()
        }
    }

    // ── (b) Today shows a word (wait for favourite button) ──

    @Test
    fun todayShowsWordWithFavouriteButton() {
        val addFav = ctx.getString(R.string.add_favorite)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onNodeWithContentDescription(addFav).assertExists()
            true
        }
    }

    // ── (c) Tap Explore, type "a", tap first result, verify Origin heading, press back ──

    @Test
    fun exploreSearchAndDetailShowsOrigin() {
        val exploreLabel = ctx.getString(R.string.tab_explore)
        val searchDesc = ctx.getString(R.string.a11y_search)

        // Tap Explore
        composeRule.onNodeWithText(exploreLabel, ignoreCase = true).performClick()

        // Wait for the search field to appear
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onNodeWithContentDescription(searchDesc).assertExists()
            true
        }

        // Type "a" in the search field
        composeRule.onNodeWithContentDescription(searchDesc).performTextInput("a")

        // Wait for search results to appear
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("ubuntu", ignoreCase = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Tap the first result (the card with "ubuntu" text)
        composeRule.onNodeWithText("ubuntu", ignoreCase = true).performClick()

        // Wait for the Detail screen to show the Origin heading
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onNodeWithText("Origin", ignoreCase = true).assertExists()
            true
        }

        // Press back
        pressBack()

        // Verify we're back on Explore
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onNodeWithText(exploreLabel, ignoreCase = true).assertExists()
            true
        }
    }

    // ── (d) Toggle favourite on Today, open Favorites, list not empty, toggle off ──

    @Test
    fun toggleFavoriteAndCheckFavoritesList() {
        val todayLabel = ctx.getString(R.string.tab_today)
        val addFav = ctx.getString(R.string.add_favorite)
        val removeFav = ctx.getString(R.string.remove_favorite)
        val favLabel = ctx.getString(R.string.tab_favorites)

        // Ensure we're on Today
        composeRule.onNodeWithText(todayLabel, ignoreCase = true).performClick()

        // Wait for the word to appear
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onNodeWithContentDescription(addFav).assertExists()
            true
        }

        // Toggle favourite on (tap the favourite button)
        composeRule.onNodeWithContentDescription(addFav).performClick()

        // Verify the button changed to "remove"
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onNodeWithContentDescription(removeFav).assertExists()
            true
        }

        // Open Favorites tab
        composeRule.onNodeWithText(favLabel, ignoreCase = true).performClick()

        // Verify the favorites list is not empty (should see the word)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("ubuntu", ignoreCase = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Toggle favourite off
        composeRule.onNodeWithContentDescription(removeFav).performClick()

        // Verify it's gone
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("ubuntu", ignoreCase = true).fetchSemanticsNodes().isEmpty()
        }
    }

    // ── (e) Open Settings, verify About / licence text present ──

    @Test
    fun settingsShowsAboutAndLicences() {
        val settingsLabel = ctx.getString(R.string.tab_settings)

        // Tap Settings
        composeRule.onNodeWithText(settingsLabel, ignoreCase = true).performClick()

        // Wait for the About section header to appear.
        composeRule.waitUntil(timeoutMillis = 10_000) {
            val aboutNodes = composeRule.onAllNodesWithText("About", ignoreCase = true).fetchSemanticsNodes()
            aboutNodes.isNotEmpty()
        }

        // The About section is near the bottom of the Settings screen.
        // The licence rows (Content License, Code License) are below the About header.
        // Check for "Version" which is the first item in the About section
        // (rendered by VersionPreferenceRow).
        val versionNodes =
            composeRule
                .onAllNodesWithText("Version", ignoreCase = true)
                .fetchSemanticsNodes()
        assertTrue("Settings should show Version row", versionNodes.isNotEmpty())

        // Rows below the fold are not composed until the LazyColumn scrolls to them.
        val res = composeRule.activity
        for (id in listOf(R.string.settings_license_content, R.string.settings_report_problem)) {
            val text = res.getString(id)
            composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
            composeRule.onNodeWithText(text).assertIsDisplayed()
        }
    }
}
