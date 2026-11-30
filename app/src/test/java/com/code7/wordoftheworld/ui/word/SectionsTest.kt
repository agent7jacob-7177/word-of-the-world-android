package com.code7.wordoftheworld.ui.word

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.data.pack.Fact
import com.code7.wordoftheworld.data.pack.Language
import com.code7.wordoftheworld.data.pack.Region
import com.code7.wordoftheworld.data.pack.Source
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
    fun languageSectionShowsFamilyPath() {
        composeRule.setContent {
            LanguageSection(
                language = testLanguage,
                regions = testRegions,
            )
        }

        val familyText = "Japonic › Altaic › Indo-European"
        composeRule.onNodeWithText(familyText).assertIsDisplayed()
    }

    @Test
    fun factsSectionIsNumbered() {
        composeRule.setContent {
            FactsSection(
                facts = testFacts,
                onOpenSource = {},
            )
        }

        composeRule
            .onNodeWithText(
                "1. The word originated as a polite form of greeting in the Edo period.",
            ).assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "2. It is traditionally used during daytime hours only.",
            ).assertIsDisplayed()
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

        composeRule.onNodeWithText("Source").performClick()
        assertEquals("https://example.com/fact1", capturedUrl)
    }

    @Test
    fun sourcesFooterShowsLicense() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val expectedLicenseText = context.getString(R.string.text_under_license)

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
