package com.code7.wordoftheworld.ui.word

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The full word page (as on Detail) must lay out the Facts card inside the page's LazyColumn. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WordPageTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun full_page_with_facts_scrolls_to_first_fact() {
        val word = SampleKomorebi
        composeRule.setContent {
            WordContent(
                word = word,
                isFavorite = false,
                onToggleFavorite = {},
                onPronounce = null,
                onShare = {},
                sections = { fullWordSections(it, onOpenSource = {}) },
            )
        }
        val first = "1. ${word.facts.first().text}"
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(first))
        composeRule.onNodeWithText(first).assertIsDisplayed()
    }
}
