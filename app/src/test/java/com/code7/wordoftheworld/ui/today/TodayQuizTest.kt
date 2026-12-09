package com.code7.wordoftheworld.ui.today

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.screenshots.fixtureWord
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import com.code7.wordoftheworld.ui.word.WordPageKeys
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

private const val PLAY = "Play today's quiz"
private const val DONE = "Quiz done ✓ — come back tomorrow"

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TodayQuizTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val state =
        TodayViewModel.TodayUiState.Ready(
            word = fixtureWord("komorebi-jpn"),
            isFavorite = false,
            date = LocalDate(2027, 2, 3),
        )

    private val played = mutableListOf<Pair<String, QuizMode>>()

    private fun showToday(dailyDone: Boolean = false) {
        composeRule.setContent {
            WordOfTheWorldTheme {
                TodayScreen(
                    uiState = state,
                    progress = Progress(xp = 320, streak = 6),
                    dailyDone = dailyDone,
                    onPlayQuiz = { id, mode -> played += id to mode },
                )
            }
        }
    }

    private fun play() = composeRule.onNodeWithContentDescription(PLAY)

    private fun scrollToSources() {
        composeRule.onNodeWithTag(WordPageKeys.PAGE_TAG).performScrollToNode(hasText("SOURCES"))
    }

    @Test
    fun header_shows_date_streak_and_xp_but_no_word_number() {
        showToday()
        composeRule.onNodeWithText("Wednesday 3 Feb", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Word #", substring = true).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Streak in days: 6").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Experience points: 320").assertIsDisplayed()
    }

    @Test
    fun unlock_banner_is_hidden_at_the_start() {
        showToday()
        play().assertDoesNotExist()
        composeRule.onNodeWithText("Quiz unlocked").assertDoesNotExist()
    }

    @Test
    fun unlock_banner_appears_after_twenty_seconds() {
        showToday()
        // Settling the entrance animations already uses a little of the 20 s.
        composeRule.mainClock.advanceTimeBy(QuizUnlockTiming.DELAY_MS - 3_000)
        play().assertDoesNotExist()

        composeRule.mainClock.advanceTimeBy(3_500)

        play().assertIsDisplayed()
        composeRule.onNodeWithText("4 rounds · up to +50 XP").assertIsDisplayed()
    }

    @Test
    fun unlock_banner_appears_on_reaching_sources_and_stays() {
        showToday()
        scrollToSources()
        play().assertIsDisplayed()

        composeRule
            .onNodeWithTag(WordPageKeys.PAGE_TAG)
            .performScrollToNode(hasText("Wednesday 3 Feb", substring = true))

        play().assertIsDisplayed()
    }

    @Test
    fun play_starts_the_daily_quiz_of_todays_word() {
        showToday()
        scrollToSources()
        play().performClick()
        assertEquals(listOf("komorebi-jpn" to QuizMode.DAILY), played)
    }

    @Test
    fun finished_daily_quiz_replaces_the_banner() {
        showToday(dailyDone = true)
        composeRule.mainClock.advanceTimeBy(QuizUnlockTiming.DELAY_MS + 1_000)
        play().assertDoesNotExist()

        composeRule.onNodeWithTag(WordPageKeys.PAGE_TAG).performScrollToNode(hasText(DONE))

        composeRule.onNodeWithText(DONE).assertIsDisplayed()
        play().assertDoesNotExist()
    }
}
