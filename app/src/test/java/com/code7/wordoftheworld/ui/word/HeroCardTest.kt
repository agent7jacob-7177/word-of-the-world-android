package com.code7.wordoftheworld.ui.word

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.domain.Voice
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
// Tall enough for the whole hero, actions included.
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class HeroCardTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun showsWord() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                HeroCard(
                    word = SampleKomorebi,
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPronounce = null,
                    onShare = {},
                )
            }
        }
        composeTestRule.onNodeWithText("木漏れ日").assertIsDisplayed()
    }

    @Test
    fun showsMeaning() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                HeroCard(
                    word = SampleKomorebi,
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPronounce = null,
                    onShare = {},
                )
            }
        }
        composeTestRule
            .onNodeWithText(
                "Sunlight filtering through the leaves of trees on a summer day",
            ).assertIsDisplayed()
    }

    @Test
    fun showsIpa() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                HeroCard(
                    word = SampleKomorebi,
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPronounce = null,
                    onShare = {},
                )
            }
        }
        composeTestRule.onNodeWithText("komorebi · [ko.mo.ɾe.bi]").assertIsDisplayed()
    }

    @Test
    fun favouriteClickCallsLambda() {
        var clicked = false
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                HeroCard(
                    word = SampleKomorebi,
                    isFavorite = false,
                    onToggleFavorite = { clicked = true },
                    onPronounce = null,
                    onShare = {},
                )
            }
        }
        composeTestRule
            .onNode(hasContentDescription("Add to favorites"))
            .assertIsDisplayed()
        composeTestRule
            .onNode(hasContentDescription("Add to favorites"))
            .performClick()
        assert(clicked) { "onToggleFavorite should have been called" }
    }

    @Test
    fun pronounceButtonAbsentWhenNull() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                HeroCard(
                    word = SampleKomorebi,
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPronounce = null,
                    onShare = {},
                )
            }
        }
        composeTestRule
            .onNode(hasContentDescription("Pronounce"))
            .assertDoesNotExist()
    }

    @Test
    fun soundWaveMovesOnlyWhileSpeaking() {
        var spoken = 0
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                HeroCard(
                    word = SampleKomorebi,
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPronounce = { spoken++ },
                    onShare = {},
                    voice = Voice.English("komorebi"),
                )
            }
        }
        composeTestRule.onNodeWithTag(SoundWaveTags.IDLE, useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithContentDescription("Pronounce").performClick()
        composeTestRule.onNodeWithTag(SoundWaveTags.SPEAKING, useUnmergedTree = true).assertExists()
        composeTestRule.mainClock.advanceTimeBy(estimatedSpeechMs("komorebi") + 100)
        composeTestRule.onNodeWithTag(SoundWaveTags.IDLE, useUnmergedTree = true).assertExists()
        assert(spoken == 1) { "onPronounce should have been called once" }
    }

    @Test
    fun contentDescriptionsPresent() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                HeroCard(
                    word = SampleKomorebi,
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPronounce = {},
                    onShare = {},
                    voice = Voice.English("komorebi"),
                )
            }
        }
        composeTestRule
            .onNode(hasContentDescription("Add to favorites"))
            .assertIsDisplayed()
        composeTestRule
            .onNode(hasContentDescription("Pronounce"))
            .assertIsDisplayed()
        composeTestRule
            .onNode(hasContentDescription("Share"))
            .assertIsDisplayed()
    }
}
