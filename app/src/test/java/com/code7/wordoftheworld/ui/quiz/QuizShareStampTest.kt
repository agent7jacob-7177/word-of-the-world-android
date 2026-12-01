package com.code7.wordoftheworld.ui.quiz

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.ui.quiz.results.resultsState
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class QuizShareStampTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `share stamp hands the quiz word to the share action`() {
        val results = resultsState()
        val shared = mutableListOf<Word>()
        compose.setContent {
            WordOfTheWorldTheme {
                QuizContent(
                    state = QuizUiState.Finished(results),
                    onAnswer = {},
                    onNext = {},
                    onClose = {},
                    onOpenPassport = {},
                    onShareStamp = { shared += it },
                )
            }
        }
        compose.onNodeWithText("Share stamp").performClick()
        assertEquals(listOf(results.word), shared)
    }
}
