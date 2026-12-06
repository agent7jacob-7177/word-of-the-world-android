package com.code7.wordoftheworld.ui.today

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.ui.navigation.WotwNavHost
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import com.code7.wordoftheworld.ui.today.TodayViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TodayScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val testUiState =
        TodayViewModel.TodayUiState.Ready(
            com.code7.wordoftheworld.data.pack.Word(
                id = "test",
                word = "test",
                transliteration = "",
                partOfSpeech = com.code7.wordoftheworld.data.pack.PartOfSpeech.NOUN,
                meaning = "test",
                language =
                    com.code7.wordoftheworld.data.pack.Language(
                        name = "Test",
                        nativeName = "Test",
                        iso6393 = "test",
                        familyPath = emptyList(),
                        script = "Latn",
                        speakersApprox = "0",
                    ),
                regions = emptyList(),
                continent = com.code7.wordoftheworld.data.pack.Continent.NORTH_AMERICA,
                category = com.code7.wordoftheworld.data.pack.Category.EVERYDAY,
                etymology = emptyList(),
                culture = "",
                facts = emptyList(),
                relatedEnglish = emptyList(),
                sources = emptyList(),
                review =
                    com.code7.wordoftheworld.data.pack.Review(
                        status = com.code7.wordoftheworld.data.pack.ReviewStatus.DRAFT,
                    ),
            ),
            false,
        )

    @Test
    fun navHost_startsOnToday() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WotwNavHost(todayUiState = testUiState)
            }
        }
        composeTestRule.onNodeWithContentDescription("Streak in days", substring = true).assertIsDisplayed()
    }
}
