package com.code7.wordoftheworld.ui.word

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WordFormattingTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun speaker_counts_are_shortened_and_plain_counts_are_kept() {
        composeRule.setContent {
            Text(
                listOf(
                    "about 125 million",
                    "1.5 billion people",
                    "around 800 thousand",
                    "68–85 million",
                    "about 150,000",
                ).map { shortSpeakers(it) }
                    .joinToString("|"),
            )
        }
        composeRule.onNodeWithText("125 M|1.5 B|800 K|68–85 M|about 150,000").assertExists()
    }

    @Test
    fun text_without_a_usable_number_gives_no_speaker_count() {
        val unusable =
            listOf(
                "unknown",
                "",
                "0",
                "very few",
                "majority of the population in Finland",
                "around 90% of the population in Norway",
            )
        composeRule.setContent { Text(unusable.map { shortSpeakers(it) }.joinToString("|")) }
        composeRule.onNodeWithText(unusable.joinToString("|") { "null" }).assertExists()
    }

    @Test
    fun scripts_are_counted_from_the_description() {
        assertEquals(1, scriptCount("Latin"))
        assertEquals(2, scriptCount("Hiragana, Kanji"))
        assertEquals(3, scriptCount("Hiragana, Katakana and Kanji"))
        assertEquals(2, scriptCount("Latin (with diacritics, tones) / Ajami"))
    }

    @Test
    fun compound_forms_are_split_into_parts() {
        assertEquals(listOf("木", "漏れ", "日"), formParts("木 + 漏れ + 日"))
        assertEquals(listOf("saudade ← Latin sedere"), formParts("saudade ← Latin sedere"))
    }
}
