package com.code7.wordoftheworld.ui.word

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import com.code7.wordoftheworld.data.pack.Fact
import com.code7.wordoftheworld.data.pack.Language
import com.code7.wordoftheworld.data.pack.Region
import com.code7.wordoftheworld.data.pack.Source
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.text_under_license
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SectionsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val testLanguage =
        Language(
            name = "Japanese",
            nativeName = "日本語",
            iso6393 = "jpn",
            familyPath =
                listOf(
                    "Japonic",
                    "Altaic",
                    "Indo-European",
                ),
            script = "Hiragana, Katakana, Kanji",
            speakersApprox = "125 million",
        )

    private val testRegions =
        listOf(
            Region(
                countryIso2 = "JP",
                name = "Japan",
                lat = 36.0,
                lon = 138.0,
            ),
        )

    private val testFacts =
        listOf(
            Fact(
                text = "The word originated as a polite form of greeting in the Edo period.",
                sourceUrl = "https://example.com/fact1",
            ),
            Fact(
                text = "It is traditionally used during daytime hours only.",
                sourceUrl = "https://example.com/fact2",
            ),
        )

    private val testSources =
        listOf(
            Source(
                title = "Etymological Dictionary of the Japanese Language",
                url = "https://example.com/source1",
                license = "CC BY-SA 4.0",
                revid = 12345,
            ),
            Source(
                title = "Japanese Language and Culture Handbook",
                url = "https://example.com/source2",
                license = "CC BY-SA 4.0",
                revid = 67890,
            ),
        )

    @Test
    fun mapSectionShowsFamilyPath() {
        composeRule.setContent {
            MapSection(
                language = testLanguage,
                regions = testRegions,
            )
        }

        val familyText = "Japonic › Altaic › Indo-European"
        composeRule.onNodeWithText(familyText).assertIsDisplayed()
    }

    @Test
    fun mapSectionShowsStatTiles() {
        composeRule.setContent {
            MapSection(language = testLanguage, regions = testRegions)
        }

        composeRule.onNodeWithText("125 M", substring = true).assertExists()
        composeRule.onNodeWithText("Japonic", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("scripts", substring = true).assertExists()
    }

    @Test
    fun mapSectionHidesTheSpeakersTileWithoutANumber() {
        composeRule.setContent {
            MapSection(
                language = testLanguage.copy(speakersApprox = "majority of the population in Finland"),
                regions = testRegions,
            )
        }

        composeRule.onNodeWithText("speakers", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Finland", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Japonic", useUnmergedTree = true).assertExists()
    }

    @Test
    fun factsSectionIsNumbered() {
        composeRule.setContent {
            FactsSection(
                facts = testFacts,
                onOpenSource = {},
            )
        }

        composeRule.onNodeWithText("1").assertIsDisplayed()
        composeRule
            .onNodeWithText("The word originated as a polite form of greeting in the Edo period.")
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Fact 1 of 2").assertExists()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
        composeRule.onNodeWithText("2").assertIsDisplayed()
        composeRule.onNodeWithText("It is traditionally used during daytime hours only.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Fact 2 of 2").assertExists()
    }

    @Test
    fun clickingSourcePassesUrl() {
        var capturedUrl = ""
        val onOpenSource: (String) -> Unit = { url ->
            capturedUrl = url
        }
        val singleFact =
            listOf(
                Fact(
                    text = "Single fact.",
                    sourceUrl = "https://example.com/fact1",
                ),
            )

        composeRule.setContent {
            FactsSection(
                facts = singleFact,
                onOpenSource = onOpenSource,
            )
        }

        composeRule.onNodeWithContentDescription("Open source of fact 1").performClick()
        assertEquals("https://example.com/fact1", capturedUrl)
    }

    @Test
    fun sourcesFooterShowsLicense() {
        val expectedLicenseText = runBlocking { getString(Res.string.text_under_license) }

        composeRule.setContent {
            SourcesFooter(
                sources = testSources,
                license = "CC BY-SA 4.0",
                onOpenSource = {},
            )
        }

        composeRule.onNodeWithText(expectedLicenseText).assertIsDisplayed()
    }
}
