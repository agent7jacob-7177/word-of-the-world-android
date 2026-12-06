package com.code7.wordoftheworld.ui.word

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.data.pack.Audio
import com.code7.wordoftheworld.domain.Voice
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class VoiceLabelTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val audio =
        Audio(
            file = "audio/komorebi-jpn.ogg",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Ja-komorebi.ogg",
            author = "Example Speaker",
            licence = "CC BY-SA 4.0",
            licenceUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            modified = true,
        )

    @Test
    fun recordingShowsCreditAndOpensCommonsPage() {
        val opened = mutableListOf<String>()
        val uriHandler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                    HeroCard(
                        word = SampleKomorebi,
                        isFavorite = false,
                        onToggleFavorite = {},
                        onPronounce = {},
                        onShare = {},
                        voice = Voice.Recording(audio),
                    )
                }
            }
        }
        composeTestRule.onNodeWithText("Native speaker recording").assertExists()
        composeTestRule.onNodeWithText("Synthetic voice").assertDoesNotExist()
        composeTestRule
            .onNodeWithText("Recorded by Example Speaker · CC BY-SA 4.0", useUnmergedTree = true)
            .assertExists()
        composeTestRule.onNodeWithText("Native speaker recording").assertHasClickAction().performClick()
        assertEquals(listOf(audio.sourceUrl), opened)
    }

    @Test
    fun englishVoiceIsLabelledEnglishAndSynthetic() {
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
        composeTestRule.onNodeWithText("English pronunciation · synthetic voice").assertExists()
        composeTestRule.onNodeWithText("Native speaker recording").assertDoesNotExist()
    }

    @Test
    fun noLabelWithoutPronounceButton() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WordPageHero(
                    word = SampleKomorebi,
                    isFavorite = false,
                    isLearned = false,
                    actions = WordPageActions({}, {}, null, {}, {}, Voice.Recording(audio)),
                )
            }
        }
        composeTestRule.onNodeWithText("Native speaker recording").assertDoesNotExist()
        composeTestRule.onNodeWithText("Synthetic voice").assertDoesNotExist()
    }
}
