package com.code7.wordoftheworld.ui.quiz.results

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.feedback.TouchFeedback
import kotlinx.coroutines.flow.first

/**
 * Sound and vibration of the results, driven by the same clock as the picture ([timeMs]). Played once: a
 * rotation or coming back to the screen is silent. Leaving the screen early drops what is left.
 */
@Composable
internal fun ResultsFeedback(
    state: QuizResultsState,
    timeMs: () -> Float,
) {
    val feedback = LocalTouchFeedback.current
    val reduceMotion = rememberReduceMotion()
    var played by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(reduceMotion) {
        if (played) return@LaunchedEffect
        played = true
        if (reduceMotion) {
            feedback.play(headlineEvent(state))
        } else {
            playResultsFeedback(feedback, state, timeMs)
        }
    }
}

private fun headlineEvent(state: QuizResultsState) =
    if (state.total > 0 && state.correct == state.total) FeedbackEvent.PERFECT else FeedbackEvent.SCORE_SHOWN

/**
 * Plays the events of the celebration as [timeMs] passes them: a TICK each time the ring's eased fill passes
 * a correct answer (the arc reaches `i / total` of the circle), the headline at HEADLINE_START_MS and, with
 * a new stamp, STAMP at SHOCK_START_MS. Returns when the last one is played.
 */
internal suspend fun playResultsFeedback(
    feedback: TouchFeedback,
    state: QuizResultsState,
    timeMs: () -> Float,
) {
    var ticks = 0
    var headline = false
    var stamp = state.record.newStamp == null
    snapshotFlow { timeMs() }.first { time ->
        val fill = ringFill(time)
        while (ticks < state.correct && fill >= (ticks + 1f) / state.correct) {
            ticks++
            feedback.play(FeedbackEvent.TICK)
        }
        if (!headline && time >= ResultsTimeline.HEADLINE_START_MS) {
            headline = true
            feedback.play(headlineEvent(state))
        }
        if (!stamp && time >= ResultsTimeline.SHOCK_START_MS) {
            stamp = true
            feedback.play(FeedbackEvent.STAMP)
        }
        ticks == state.correct && headline && stamp
    }
}
