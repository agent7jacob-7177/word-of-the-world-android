package com.code7.wordoftheworld.ui.word

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WordPageHeroTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun showHero(speakers: String) {
        val word = SampleKomorebi.copy(language = SampleKomorebi.language.copy(speakersApprox = speakers))
        composeRule.setContent {
            WordOfTheWorldTheme {
                WordPageHero(
                    word = word,
                    isFavorite = false,
                    isLearned = false,
                    actions = WordPageActions({}, {}, null, {}, {}),
                )
            }
        }
    }

    @Test
    fun speakers_chip_shows_a_count() {
        showHero("about 5.5 million")
        composeRule.onNodeWithText("5.5 M speakers").assertExists()
    }

    @Test
    fun speakers_chip_is_hidden_without_a_number() {
        showHero("majority of the population in Finland")
        composeRule.onNodeWithText("speakers", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText(SampleKomorebi.language.familyPath.first()).assertExists()
    }
}
