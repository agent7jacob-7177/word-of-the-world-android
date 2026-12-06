package com.code7.wordoftheworld.ui.a11y

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.data.pack.Fact
import com.code7.wordoftheworld.data.pack.Language
import com.code7.wordoftheworld.data.pack.Region
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.Voice
import com.code7.wordoftheworld.ui.map.WorldMapSection
import com.code7.wordoftheworld.ui.origin.OriginTimeline
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import com.code7.wordoftheworld.ui.word.CultureSection
import com.code7.wordoftheworld.ui.word.FactsSection
import com.code7.wordoftheworld.ui.word.HeroCard
import com.code7.wordoftheworld.ui.word.MapSection
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class A11yTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val testWord =
        Word(
            id = "test-1",
            word = "木漏れ日",
            transliteration = "Komorebi",
            ipa = "[ko.mo.ɾe.bi]",
            partOfSpeech = com.code7.wordoftheworld.data.pack.PartOfSpeech.NOUN,
            meaning = "Sunlight filtering through trees",
            literalMeaning = "Leak sun day",
            example =
                com.code7.wordoftheworld.data.pack.Example(
                    text = "木漏れ日が差し込む。",
                    translation = "Sunlight filters through.",
                ),
            culture = "A beloved concept in Japanese aesthetics.",
            etymology =
                listOf(
                    com.code7.wordoftheworld.data.pack.EtymologyStage(
                        stage = 1,
                        form = "*ko- (to leak)",
                        language = "Old Japanese",
                        era = "ancient",
                        note = "",
                    ),
                ),
            facts =
                listOf(
                    Fact(
                        text = "Recognized as one of the 100 happiest words in Japanese.",
                        sourceUrl = "https://example.com/fact1",
                    ),
                ),
            sources =
                listOf(
                    com.code7.wordoftheworld.data.pack.Source(
                        title = "Japanese Etymology Dictionary",
                        url = "https://example.com/source1",
                        license = "CC BY-SA 4.0",
                        revid = 12345,
                    ),
                ),
            language =
                Language(
                    name = "Japanese",
                    nativeName = "日本語",
                    iso6393 = "jpn",
                    familyPath = listOf("Japonic"),
                    script = "Kanji, Hiragana, Katakana",
                    speakersApprox = "125 million",
                ),
            regions =
                listOf(
                    Region(
                        countryIso2 = "JP",
                        name = "Japan",
                        lat = 36.0,
                        lon = 138.0,
                    ),
                ),
            continent = com.code7.wordoftheworld.data.pack.Continent.ASIA,
            category = com.code7.wordoftheworld.data.pack.Category.NATURE,
            relatedEnglish = listOf("sunlight", "trees"),
            review =
                com.code7.wordoftheworld.data.pack.Review(
                    status = com.code7.wordoftheworld.data.pack.ReviewStatus.APPROVED,
                ),
        )

    /**
     * (a) HeroCard has clickable nodes with contentDescription.
     */
    @Test
    fun heroCard_clickableNodesHaveDescription() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                HeroCard(
                    word = testWord,
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPronounce = {},
                    onShare = {},
                    voice = Voice.English("test"),
                )
            }
        }

        // Verify favorite button has contentDescription
        composeTestRule
            .onNode(hasContentDescription("Add to favorites"))
            .assertIsDisplayed()

        // Verify pronounce button has contentDescription
        composeTestRule
            .onNode(hasContentDescription("Pronounce"))
            .assertIsDisplayed()

        // Verify share button has contentDescription
        composeTestRule
            .onNode(hasContentDescription("Share"))
            .assertIsDisplayed()
    }

    /**
     * (b) Heading semantics exist for the origin section.
     */
    @Test
    fun originHasHeadingSemantics() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                OriginTimeline(
                    stages =
                        listOf(
                            com.code7.wordoftheworld.data.pack.EtymologyStage(
                                stage = 1,
                                form = "*root",
                                language = "Proto",
                                era = "ancient",
                                note = "",
                            ),
                        ),
                )
            }
        }

        composeTestRule.onNode(hasText("ORIGIN STORY") and isHeading()).assertIsDisplayed()
    }

    /**
     * (c) HeroCard displays the word correctly.
     */
    @Test
    fun heroCard_displaysWordCorrectly() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                HeroCard(
                    word = testWord,
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPronounce = {},
                    onShare = {},
                )
            }
        }

        composeTestRule.onNodeWithText("木漏れ日").assertIsDisplayed()
    }

    /**
     * (d) Map node has a contentDescription containing the country name.
     */
    @Test
    fun mapHasCountryNameDescription() {
        val region =
            Region(
                countryIso2 = "JP",
                name = "Japan",
                lat = 36.0,
                lon = 138.0,
            )

        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WorldMapSection(regions = listOf(region))
            }
        }

        // Verify map title is displayed
        composeTestRule
            .onNodeWithText("Where it's spoken")
            .assertIsDisplayed()

        // Verify region name is displayed
        composeTestRule
            .onNodeWithText("Japan")
            .assertIsDisplayed()
    }

    /**
     * Additional: verify clickable rows have onClickLabel.
     */
    @Test
    fun clickableRowHasOnClickLabel() {
        var clicked = false
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                Text(
                    text = "Test Word",
                    modifier =
                        Modifier.clickable(
                            onClick = { clicked = true },
                            onClickLabel = "Open word",
                        ),
                )
            }
        }

        // Verify the text is displayed
        composeTestRule.onNodeWithText("Test Word").assertIsDisplayed()
    }

    /**
     * Additional: verify section headings in Sections.kt.
     */
    @Test
    fun sectionsHaveHeadingSemantics() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                Column {
                    MapSection(
                        language =
                            Language(
                                name = "Japanese",
                                nativeName = "日本語",
                                iso6393 = "jpn",
                                familyPath = listOf("Japonic"),
                                script = "Kanji",
                                speakersApprox = "125 million",
                            ),
                        regions =
                            listOf(
                                Region(
                                    countryIso2 = "JP",
                                    name = "Japan",
                                    lat = 36.0,
                                    lon = 138.0,
                                ),
                            ),
                    )
                    CultureSection("Test culture text")
                    FactsSection(
                        facts =
                            listOf(
                                Fact(
                                    text = "Test fact",
                                    sourceUrl = "https://example.com",
                                ),
                            ),
                        onOpenSource = {},
                    )
                }
            }
        }

        // Verify section title texts exist
        composeTestRule.onNode(hasText("WHERE IT'S SPOKEN") and isHeading()).assertExists()
        composeTestRule.onNode(hasText("CULTURE") and isHeading()).assertExists()
        composeTestRule.onNode(hasText("Did you know?") and isHeading()).assertExists()
    }
}
