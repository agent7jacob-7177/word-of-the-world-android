package com.code7.wordoftheworld.ui.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.quiz.CountryOption
import com.code7.wordoftheworld.domain.quiz.QuizRound
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.quiz_country_description
import com.code7.wordoftheworld.resources.quiz_topic_geography
import com.code7.wordoftheworld.resources.quiz_where_question
import com.code7.wordoftheworld.ui.res.stringResource

private object WhereRoundSpec {
    const val COLUMNS = 2
    const val FIRST_OPTION_STEP = 3
}

@Composable
internal fun WhereRound(
    round: QuizRound.WhereInWorld,
    word: Word,
    number: RoundNumber,
    answered: AnswerState?,
    onAnswer: (Answer) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        RoundKicker(number, Res.string.quiz_topic_geography)
        RoundQuestion(
            text = stringResource(Res.string.quiz_where_question, word.quizName),
            highlight = word.quizName,
            modifier = Modifier.padding(top = 8.dp),
        )
        QuizMap(round, answered != null, Modifier.padding(vertical = 14.dp).enterStaggered(2))
        CountryGrid(round, answered, onAnswer)
    }
}

@Composable
private fun CountryGrid(
    round: QuizRound.WhereInWorld,
    answered: AnswerState?,
    onAnswer: (Answer) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        round.options.indices.chunked(WhereRoundSpec.COLUMNS).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { index ->
                    CountryCard(
                        country = round.options[index],
                        number = index + 1,
                        mark = optionMark(index, round.correctIndex, answered),
                        celebrate = index == round.correctIndex && answered?.correct == true,
                        onClick = { onAnswer(Answer.Option(index)) },
                        modifier =
                            Modifier
                                .weight(
                                    1f,
                                ).fillMaxHeight()
                                .enterStaggered(WhereRoundSpec.FIRST_OPTION_STEP + index),
                    )
                }
                if (row.size < WhereRoundSpec.COLUMNS) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CountryCard(
    country: CountryOption,
    number: Int,
    mark: OptionMark,
    celebrate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(Res.string.quiz_country_description, number, country.name)
    OptionCard(
        label = OptionLabel(number.toString(), country.name, description, number - 1),
        mark = mark,
        celebrate = celebrate,
        onClick = onClick,
        modifier = modifier,
    )
}
