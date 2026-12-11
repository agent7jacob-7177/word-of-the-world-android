package com.code7.wordoftheworld.ui.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.quiz.QuizRound
import com.code7.wordoftheworld.domain.quiz.Statement
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.quiz_answer_fact
import com.code7.wordoftheworld.resources.quiz_answer_fiction
import com.code7.wordoftheworld.resources.quiz_statement_family
import com.code7.wordoftheworld.resources.quiz_statement_spoken_in
import com.code7.wordoftheworld.resources.quiz_statement_used_in
import com.code7.wordoftheworld.resources.quiz_swipe_hint
import com.code7.wordoftheworld.resources.quiz_topic_fact
import com.code7.wordoftheworld.ui.res.stringResource

@Composable
internal fun statementText(
    statement: Statement,
    word: Word,
): String =
    when (statement) {
        is Statement.FromFact -> {
            statement.text
        }

        is Statement.SpokenIn -> {
            stringResource(Res.string.quiz_statement_spoken_in, word.quizName, statement.languageName)
        }

        is Statement.BelongsToFamily -> {
            stringResource(Res.string.quiz_statement_family, word.quizName, statement.family)
        }

        is Statement.UsedIn -> {
            stringResource(Res.string.quiz_statement_used_in, word.quizName, statement.countryName)
        }
    }

/** Swipe the card right for fact, left for fiction; the two buttons do the same. */
@Composable
internal fun FactOrFictionRound(
    round: QuizRound.FactOrFiction,
    word: Word,
    number: RoundNumber,
    answered: AnswerState?,
    onAnswer: (Answer) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        RoundKicker(number, Res.string.quiz_topic_fact, Modifier.fillMaxWidth())
        SwipeCard(
            text = statementText(round.statement, word),
            sourceUrl = (round.statement as? Statement.FromFact)?.sourceUrl,
            answered = answered,
            onSwipe = { onAnswer(Answer.Fact(it)) },
            modifier = Modifier.padding(top = 20.dp, start = 8.dp, end = 8.dp).enterStaggered(1),
        )
        AnswerButtons(
            enabled = answered == null,
            onAnswer = { onAnswer(Answer.Fact(it)) },
            modifier = Modifier.padding(top = 26.dp).enterStaggered(2),
        )
        Text(
            text = stringResource(Res.string.quiz_swipe_hint),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun AnswerButtons(
    enabled: Boolean,
    onAnswer: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(26.dp)) {
        RoundButton(
            icon = Icons.Default.Close,
            description = stringResource(Res.string.quiz_answer_fiction),
            tint = MaterialTheme.colorScheme.error,
            enabled = enabled,
            onClick = { onAnswer(false) },
            modifier = Modifier.testTag("quiz-answer-fiction"),
        )
        RoundButton(
            icon = Icons.Default.Check,
            description = stringResource(Res.string.quiz_answer_fact),
            tint = QuizSuccess,
            enabled = enabled,
            onClick = { onAnswer(true) },
            modifier = Modifier.testTag("quiz-answer-fact"),
        )
    }
}

@Composable
private fun RoundButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = CircleShape,
        color = raisedSurface(),
        shadowElevation = 6.dp,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.padding(20.dp).size(36.dp),
        )
    }
}
