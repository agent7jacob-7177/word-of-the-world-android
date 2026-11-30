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
    fun speaker_counts_are_shortened_and_other_text_is_kept() {
        composeRule.setContent {
            Text(
                listOf("about 125 million", "1.5 billion people", "around 800 thousand", "very few")
                    .map { shortSpeakers(it) }
                    .joinToString("|"),
            )
        }
        composeRule.onNodeWithText("125 M|1.5 B|800 K|very few").assertExists()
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
