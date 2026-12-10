package com.code7.wordoftheworld.ui.quiz

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.quiz.QuizRound

private val MaxContentWidth = 600.dp

/** One round with its feedback sheet; slides in and out as a whole. */
@Composable
internal fun RoundPage(
    state: QuizUiState.Playing,
    onAnswer: (Answer) -> Unit,
    onNext: () -> Unit,
) {
    var sheetHeight by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            RoundContent(state, onAnswer)
            // Lets everything scroll clear of the sheet.
            Spacer(Modifier.height(with(LocalDensity.current) { sheetHeight.toDp() }))
        }
        state.answered?.let { answered ->
            FeedbackSheet(
                round = state.round,
                word = state.quiz.word,
                correct = answered.correct,
                onContinue = onNext,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = MaxContentWidth)
                        .onSizeChanged { sheetHeight = it.height },
            )
        }
    }
}

@Composable
private fun RoundContent(
    state: QuizUiState.Playing,
    onAnswer: (Answer) -> Unit,
) {
    val word: Word = state.quiz.word
    val answered = state.answered
    val number = RoundNumber(state.roundIndex + 1, state.quiz.rounds.size)
    when (val round = state.round) {
        is QuizRound.Meaning -> MeaningRound(round, word, number, answered, onAnswer)
        is QuizRound.WhereInWorld -> WhereRound(round, word, number, answered, onAnswer)
        is QuizRound.FactOrFiction -> FactOrFictionRound(round, word, number, answered, onAnswer)
        is QuizRound.BuildTheWord -> BuildTheWordRound(round, word, number, answered, onAnswer)
        is QuizRound.LanguageFamily -> LanguageFamilyRound(round, word, number, answered, onAnswer)
    }
}
