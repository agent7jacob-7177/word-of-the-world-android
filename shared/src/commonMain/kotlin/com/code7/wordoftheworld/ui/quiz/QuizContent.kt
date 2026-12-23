package com.code7.wordoftheworld.ui.quiz

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.quiz_error
import com.code7.wordoftheworld.ui.components.ContentWidth
import com.code7.wordoftheworld.ui.components.contentWidth
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.navigation.extendUnderStatusBar
import com.code7.wordoftheworld.ui.quiz.results.QuizResultsScreen
import com.code7.wordoftheworld.ui.res.stringResource

/** The whole quiz for a given [state]; stateless so it can be driven by tests. */
@Composable
internal fun QuizContent(
    state: QuizUiState,
    onAnswer: (Answer) -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    onOpenPassport: () -> Unit,
    modifier: Modifier = Modifier,
    onShareStamp: (Word) -> Unit = {},
    topInset: Dp = 0.dp,
) {
    // The results gradient runs up behind the status bar; the rounds stay below it.
    val frame = if (state is QuizUiState.Finished) modifier.extendUnderStatusBar(topInset) else modifier
    Surface(modifier = frame.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when (state) {
            is QuizUiState.Finished -> {
                QuizResultsScreen(
                    state = state.results,
                    onShareStamp = { onShareStamp(state.results.word) },
                    onOpenPassport = onOpenPassport,
                    onDone = onClose,
                    topInset = topInset,
                )
            }

            is QuizUiState.Playing -> {
                PlayingContent(state, onAnswer, onNext, onClose)
            }

            QuizUiState.Loading -> {
                StatusContent(onClose) { CircularProgressIndicator() }
            }

            QuizUiState.Error -> {
                StatusContent(onClose) {
                    Text(stringResource(Res.string.quiz_error), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun StatusContent(
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        CloseButton(onClose, Modifier.align(Alignment.TopStart))
        Box(Modifier.align(Alignment.Center)) { content() }
    }
}

@Composable
private fun PlayingContent(
    state: QuizUiState.Playing,
    onAnswer: (Answer) -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val reduceMotion = rememberReduceMotion()
    GradeFeedback(state)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        QuizTopBar(
            modifier = Modifier.contentWidth(ContentWidth.Reading),
            progress = (state.roundIndex + 1f) / state.quiz.rounds.size,
            xp = state.xpSoFar,
            onClose = onClose,
        )
        AnimatedContent(
            targetState = state,
            modifier = Modifier.weight(1f),
            transitionSpec = { roundTransition(reduceMotion) },
            contentKey = { it.roundIndex },
            label = "quizRound",
        ) { page ->
            RoundPage(page, onAnswer, onNext)
        }
    }
}

private fun roundTransition(reduceMotion: Boolean): ContentTransform =
    if (reduceMotion) {
        EnterTransition.None togetherWith ExitTransition.None
    } else {
        slideInHorizontally { it } togetherWith slideOutHorizontally { -it }
    }

/**
 * The one place where a round goes from not answered to answered: plays RIGHT or WRONG, once per round.
 * The last round graded is saved, so rotation and restoring a process stay silent; so does a page that is
 * already answered when it first appears.
 */
@Composable
private fun GradeFeedback(state: QuizUiState.Playing) {
    val feedback = LocalTouchFeedback.current
    var gradedRound by rememberSaveable { mutableIntStateOf(GradeSpec.NO_ROUND) }
    val answeredOnEntry = remember { if (state.answered != null) state.roundIndex else GradeSpec.NO_ROUND }
    val grade = state.answered?.correct
    LaunchedEffect(state.roundIndex, grade) {
        if (grade == null || gradedRound == state.roundIndex) return@LaunchedEffect
        gradedRound = state.roundIndex
        if (answeredOnEntry != state.roundIndex) {
            feedback.play(if (grade) FeedbackEvent.RIGHT else FeedbackEvent.WRONG)
        }
    }
}

private object GradeSpec {
    const val NO_ROUND = -1
}
