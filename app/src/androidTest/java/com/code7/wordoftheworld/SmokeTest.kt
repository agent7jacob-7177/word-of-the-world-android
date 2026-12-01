package com.code7.wordoftheworld

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end smoke tests on a real device/emulator against the bundled pack (no network).
 * Waits poll the semantics tree (never assert inside waitUntil, which throws on the first
 * poll) and scroll lazy lists, so they hold on slow CI emulators and small screens.
 * Content is not hard-coded: the word of the day changes daily.
 */
@RunWith(AndroidJUnit4::class)
class SmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun str(id: Int) = composeRule.activity.getString(id)

    /** A fresh install opens on the welcome screen; go past it into the app. */
    @Before
    fun dismissWelcome() {
        val app = hasText(str(R.string.tab_today))
        val start = hasText(str(R.string.intro_start))
        composeRule.waitUntil(WELCOME_TIMEOUT) {
            composeRule.onAllNodes(app or start).fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodes(start).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNode(start).performClick()
        }
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        try {
            composeRule.waitUntil(TIMEOUT) {
                composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (e: ComposeTimeoutException) {
            throw AssertionError(
                "Timed out waiting for ${matcher.description}\n" + composeRule.onRoot().printToString(),
                e,
            )
        }
    }

    private fun waitGone(matcher: SemanticsMatcher) =
        composeRule.waitUntil(TIMEOUT) {
            composeRule.onAllNodes(matcher).fetchSemanticsNodes().isEmpty()
        }

    /** Scrolls whichever scrollable container holds [matcher] until it is composed. */
    private fun scrollTo(matcher: SemanticsMatcher) {
        waitFor(hasScrollToNodeAction())
        val containers = composeRule.onAllNodes(hasScrollToNodeAction())
        repeat(containers.fetchSemanticsNodes().size) { i ->
            if (runCatching { containers[i].performScrollToNode(matcher) }.isSuccess) return
        }
        fail("No scrollable container contains $matcher")
    }

    /** Scrolls [matcher] into view first: on small screens the hero's buttons are below the fold. */
    private fun tap(matcher: SemanticsMatcher) {
        scrollTo(matcher)
        composeRule.onAllNodes(matcher).onFirst().performClick()
    }

    private fun tab(id: Int) = composeRule.onAllNodes(hasText(str(id))).onFirst()

    private fun pressBack() {
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
    }

    private val openWord: SemanticsMatcher
        get() {
            val label = str(R.string.a11y_open_word)
            return SemanticsMatcher("click label '$label'") {
                it.config.getOrNull(SemanticsActions.OnClick)?.label == label
            }
        }

    private val add get() = hasContentDescription(str(R.string.add_favorite))
    private val remove get() = hasContentDescription(str(R.string.remove_favorite))

    @Test
    fun bottomBarShowsAllTabs() {
        listOf(R.string.tab_today, R.string.tab_explore, R.string.tab_passport, R.string.tab_settings)
            .forEach { waitFor(hasText(str(it))) }
    }

    @Test
    fun todayShowsWordWithFavouriteButton() {
        waitFor(add or remove)
    }

    @Test
    fun exploreSearchAndDetailShowsOrigin() {
        tab(R.string.tab_explore).performClick()
        waitFor(hasSetTextAction())
        composeRule.onNode(hasSetTextAction()).performTextInput("a")
        waitFor(openWord)
        composeRule.onAllNodes(openWord).onFirst().performClick()

        // The section heading is shown in capitals; the "Origin" tab above it must not match.
        val origin = hasText(str(R.string.section_origin_story), ignoreCase = true)
        scrollTo(origin)
        composeRule.onAllNodes(origin).onFirst().assertIsDisplayed()

        pressBack()
        waitFor(hasSetTextAction())
    }

    @Test
    fun toggleFavoriteAndCheckFavoritesList() {
        waitFor(add or remove)
        if (composeRule.onAllNodes(remove).fetchSemanticsNodes().isNotEmpty()) {
            tap(remove)
        }
        waitFor(add)
        tap(add)
        waitFor(remove)

        tab(R.string.tab_passport).performClick()
        tab(R.string.passport_tab_favorites).performClick()
        waitFor(openWord)

        tab(R.string.tab_today).performClick()
        waitFor(remove)
        tap(remove)
        waitFor(add)

        tab(R.string.tab_passport).performClick()
        tab(R.string.passport_tab_favorites).performClick()
        waitGone(openWord)
    }

    @Test
    fun settingsShowsAboutAndLicences() {
        tab(R.string.tab_settings).performClick()
        listOf(R.string.settings_about, R.string.settings_license_content, R.string.settings_report_problem)
            .forEach {
                val row = hasText(str(it), ignoreCase = true)
                scrollTo(row)
                composeRule.onAllNodes(row).onFirst().assertIsDisplayed()
            }
    }

    private companion object {
        const val TIMEOUT = 20_000L
        const val WELCOME_TIMEOUT = 10_000L
    }
}
