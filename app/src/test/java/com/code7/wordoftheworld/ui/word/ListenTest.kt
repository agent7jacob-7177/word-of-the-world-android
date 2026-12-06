package com.code7.wordoftheworld.ui.word

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.domain.Voice
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Task 553: Listen shows only when a recording or the English voice can say the word; it never asks for a download. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class ListenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setHero(
        voice: Voice?,
        onPronounce: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                HeroCard(
                    word = SampleKomorebi,
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPronounce = onPronounce,
                    onShare = {},
                    voice = voice,
                )
            }
        }
    }

    @Test
    fun noVoiceHidesTheButtonAndItsLabel() {
        setHero(null)
        composeTestRule.onNodeWithContentDescription("Pronounce").assertDoesNotExist()
        composeTestRule.onNodeWithText("synthetic voice", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("No voice", substring = true).assertDoesNotExist()
    }

    @Test
    fun theEnglishVoiceSpeaksAndIsLabelled() {
        var pronounced = 0
        setHero(Voice.English("komorebi")) { pronounced++ }
        composeTestRule.onNodeWithText("English pronunciation · synthetic voice").assertExists()
        composeTestRule.onNodeWithContentDescription("Pronounce").performClick()
        assertEquals(1, pronounced)
        composeTestRule.onNodeWithTag(SoundWaveTags.SPEAKING, useUnmergedTree = true).assertExists()
    }

    @Test
    fun wordPageHidesTheButtonWithoutAVoice() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WordPageHero(
                    word = SampleKomorebi,
                    isFavorite = false,
                    isLearned = false,
                    actions = WordPageActions({}, {}, {}, {}, {}, null),
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Pronounce").assertDoesNotExist()
    }

    @Test
    fun wordPageSpeaksWithTheEnglishVoice() {
        var pronounced = 0
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WordPageHero(
                    word = SampleKomorebi,
                    isFavorite = false,
                    isLearned = false,
                    actions = WordPageActions({}, {}, { pronounced++ }, {}, {}, Voice.English("komorebi")),
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Pronounce").performClick()
        assertEquals(1, pronounced)
    }
}
