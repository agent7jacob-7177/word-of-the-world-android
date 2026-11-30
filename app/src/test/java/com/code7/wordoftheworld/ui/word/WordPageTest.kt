package com.code7.wordoftheworld.ui.word

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The full word page: sections laid out inside one lazy list, with tabs that jump between them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WordPageTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val word = SampleKomorebi

    private fun showPage(onOpenSource: (String) -> Unit = {}) {
        composeRule.setContent {
            WordOfTheWorldTheme {
                WordContent(
                    word = word,
                    onOpenSource = onOpenSource,
                    hero = {
                        HeroCard(word, isFavorite = false, onToggleFavorite = {}, onPronounce = null, onShare = {})
                    },
                )
            }
        }
    }

    private fun tab(name: String) = composeRule.onNodeWithContentDescription("$name section")

    @Test
    fun full_page_with_facts_scrolls_to_first_fact() {
        showPage()
        val first = word.facts.first().text
        composeRule.onNodeWithTag(WordPageKeys.PAGE_TAG).performScrollToNode(hasText(first))
        composeRule.onNodeWithText(first).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun origin_tab_is_highlighted_at_the_top() {
        showPage()
        composeRule.onNodeWithTag(WordPageKeys.PAGE_TAG).performScrollToNode(hasText(word.word))
        tab("Origin").assertIsSelected()
        tab("Sources").assertIsNotSelected()
    }

    @Test
    fun tapping_a_tab_scrolls_to_its_section_and_highlights_it() {
        showPage()
        composeRule.onNodeWithText("CULTURE").assertDoesNotExist()

        tab("Culture").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("CULTURE").assertIsDisplayed()
        tab("Culture").assertIsSelected()
        tab("Origin").assertIsNotSelected()
    }

    @Test
    fun tabs_stay_pinned_and_follow_the_section_in_view() {
        showPage()
        tab("Sources").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("SOURCES").assertIsDisplayed()
        tab("Sources").assertIsDisplayed().assertIsSelected()

        // Scrolling by hand takes the highlight away from the tapped tab.
        composeRule.onNodeWithTag(WordPageKeys.PAGE_TAG).performScrollToNode(hasText("ORIGIN STORY"))
        composeRule.onNodeWithTag(WordPageKeys.PAGE_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()
        tab("Sources").assertIsNotSelected()
    }

    @Test
    fun tapping_a_source_row_opens_its_url() {
        var opened = ""
        showPage { opened = it }
        val source = word.sources.first()
        composeRule.onNodeWithTag(WordPageKeys.PAGE_TAG).performScrollToNode(hasText(source.title))
        composeRule.onNodeWithText(source.title).performScrollTo().performClick()
        assertEquals(source.url, opened)
    }
}
