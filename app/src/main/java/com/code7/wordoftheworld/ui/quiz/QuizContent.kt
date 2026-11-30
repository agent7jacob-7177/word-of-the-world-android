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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.ui.quiz.results.QuizResultsScreen

/** The whole quiz for a given [state]; stateless so it can be driven by tests. */
@Composable
internal fun QuizContent(
    state: QuizUiState,
    onAnswer: (Answer) -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    onOpenPassport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when (state) {
            is QuizUiState.Finished -> {
                QuizResultsScreen(
                    state = state.results,
                    onShareStamp = {},
                    onOpenPassport = onOpenPassport,
                    onDone = onClose,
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
                    Text(stringResource(R.string.quiz_error), textAlign = TextAlign.Center)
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
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        QuizTopBar(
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
