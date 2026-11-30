package com.code7.wordoftheworld.ui.quiz

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.code7.wordoftheworld.domain.quiz.QuizMode

/**
 * Entry point of the quiz flow (rounds, then results).
 * [onClose] leaves the quiz; [onOpenPassport] is used by the results screen.
 */
@Composable
fun QuizScreen(
    wordId: String,
    mode: QuizMode,
    onClose: () -> Unit,
    onOpenPassport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val quizViewModel: QuizViewModel =
        viewModel(key = "quiz-$wordId-${mode.name}", factory = quizViewModelFactory(wordId, mode))
    val state by quizViewModel.uiState.collectAsState()
    QuizContent(
        state = state,
        onAnswer = quizViewModel::answer,
        onNext = quizViewModel::next,
        onClose = onClose,
        onOpenPassport = onOpenPassport,
        modifier = modifier,
    )
}
