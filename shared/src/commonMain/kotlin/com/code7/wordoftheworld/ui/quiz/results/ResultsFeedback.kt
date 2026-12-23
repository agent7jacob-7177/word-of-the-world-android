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
 * When the [number]th of [count] score ticks plays. Even steps as in the approved demo rather than the ring's own
 * easing, which would bunch the ticks at its start and leave the last one behind the headline.
 */
internal fun scoreTickMs(
    number: Int,
    count: Int,
): Int {
    val step = minOf(ScoreTicks.STEP_MS, (ScoreTicks.LAST_MS - ResultsTimeline.RING_START_MS) / count)
    return ResultsTimeline.RING_START_MS + number * step
}

private object ScoreTicks {
    const val STEP_MS = 320

    /** The last tick is heard on its own before the headline at HEADLINE_START_MS. */
    const val LAST_MS = 1_800
}

/**
 * Plays the events of the celebration as [timeMs] passes them: evenly paced TICKs, one per correct answer, while
 * the ring fills, then the headline at HEADLINE_START_MS and, with a new stamp, STAMP at SHOCK_START_MS. Returns
 * when the last one is played.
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
        while (ticks < state.correct && time >= scoreTickMs(ticks + 1, state.correct)) {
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
