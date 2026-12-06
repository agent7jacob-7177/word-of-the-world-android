package com.code7.wordoftheworld.ui.word

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.font.FontWeight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.data.pack.EnglishUsage
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Task 552: "Use in a sentence" appears only for words used in English. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class EnglishUsageSectionTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val written =
        EnglishUsage(
            word = "komorebi",
            url = "https://en.wiktionary.org/wiki/komorebi#English",
            revid = 1,
            example = "We ate lunch on a bench in the komorebi.",
            exampleFrom = "written",
        )

    private fun setSection(word: com.code7.wordoftheworld.data.pack.Word) {
        composeTestRule.setContent {
            WordOfTheWorldTheme { WordSectionContent(WordSection.CULTURE, word) {} }
        }
    }

    @Test
    fun aWordUsedInEnglishShowsItsSentence() {
        setSection(SampleKomorebi.copy(english = written))
        composeTestRule.onNodeWithText("USE IN A SENTENCE").assertExists()
        composeTestRule.onNodeWithText("We ate lunch on a bench in the komorebi.").assertExists()
        composeTestRule.onNodeWithText("Example from Wiktionary", substring = true).assertDoesNotExist()
    }

    @Test
    fun aWordNotUsedInEnglishHasNoSection() {
        setSection(SampleKomorebi.copy(english = null))
        composeTestRule.onNodeWithTag(WordPageKeys.ENGLISH_USAGE_TAG).assertDoesNotExist()
        composeTestRule.onNodeWithText("USE IN A SENTENCE").assertDoesNotExist()
    }

    @Test
    fun aWiktionarySentenceIsCreditedAndLinked() {
        var opened = ""
        composeTestRule.setContent {
            WordOfTheWorldTheme { EnglishUsageSection(written.copy(exampleFrom = "wiktionary"), { opened = it }) }
        }
        composeTestRule
            .onNodeWithText("Example from Wiktionary, CC BY-SA 4.0")
            .assertHasClickAction()
            .performClick()
        assertEquals("https://en.wiktionary.org/wiki/komorebi#English", opened)
    }

    @Test
    fun theWordIsBoldWithItsEndings() {
        val text = highlighted("Komorebi and two komorebis, but not rekomorebi.", "komorebi")
        val bold =
            text.spanStyles
                .filter { it.item.fontWeight == FontWeight.Bold }
                .map { text.text.substring(it.start, it.end) }
        assertEquals(listOf("Komorebi", "komorebis"), bold)
    }
}
