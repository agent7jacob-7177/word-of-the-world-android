package com.code7.wordoftheworld.ui.quiz

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.quiz.QuizRound

@Composable
internal fun LanguageFamilyRound(
    round: QuizRound.LanguageFamily,
    word: Word,
    number: RoundNumber,
    answered: AnswerState?,
    onAnswer: (Answer) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        RoundKicker(number, R.string.quiz_topic_family)
        RoundQuestion(
            text = stringResource(R.string.quiz_family_question, word.quizName),
            highlight = word.quizName,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )
        LetteredOptions(round.options, round.correctIndex, answered, onAnswer)
    }
}
