package com.code7.wordoftheworld.ui.quiz

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.quiz.QuizRound

@Composable
internal fun MeaningRound(
    round: QuizRound.Meaning,
    word: Word,
    number: RoundNumber,
    answered: AnswerState?,
    onAnswer: (Answer) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        RoundKicker(number, R.string.quiz_topic_meaning)
        WordHeading(word, Modifier.padding(top = 12.dp).enterStaggered(1))
        RoundQuestion(stringResource(R.string.quiz_meaning_question), Modifier.padding(top = 16.dp, bottom = 12.dp))
        LetteredOptions(round.options, round.correctIndex, answered, onAnswer)
    }
}

/** The word in its own script, with the romanisation under it when it differs. */
@Composable
private fun WordHeading(
    word: Word,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(word.word, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.ExtraBold)
        if (word.transliteration.isNotBlank() && word.transliteration != word.word) {
            Text(
                word.transliteration,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
