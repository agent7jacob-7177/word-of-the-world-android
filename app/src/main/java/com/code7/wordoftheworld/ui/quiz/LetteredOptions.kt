package com.code7.wordoftheworld.ui.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R

private object LetteredOptionsSpec {
    const val FIRST_OPTION_STEP = 2
}

/** The A–D list shared by the Meaning and Language family rounds. */
@Composable
internal fun LetteredOptions(
    options: List<String>,
    correctIndex: Int,
    answered: AnswerState?,
    onAnswer: (Answer) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(11.dp)) {
        options.forEachIndexed { index, option ->
            val letter = ('A' + index).toString()
            val mark = optionMark(index, correctIndex, answered)
            OptionCard(
                label = OptionLabel(letter, option, stringResource(R.string.quiz_option_description, letter, option)),
                mark = mark,
                celebrate = mark == OptionMark.RIGHT && answered?.correct == true,
                onClick = { onAnswer(Answer.Option(index)) },
                modifier = Modifier.enterStaggered(LetteredOptionsSpec.FIRST_OPTION_STEP + index),
            )
        }
    }
}
