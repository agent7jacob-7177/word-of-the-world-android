package com.code7.wordoftheworld.ui.quiz

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.quiz.QuizRound
import kotlinx.coroutines.delay

private object FeedbackSheetSpec {
    const val SHEET_TINT = 0.12f
}

/** The right answer to this round, as text. */
@Composable
private fun QuizRound.rightAnswer(): String =
    when (this) {
        is QuizRound.Meaning -> {
            options[correctIndex]
        }

        is QuizRound.WhereInWorld -> {
            options[correctIndex].name
        }

        is QuizRound.LanguageFamily -> {
            options[correctIndex]
        }

        is QuizRound.BuildTheWord -> {
            pieces.joinToString(stringResource(R.string.quiz_chain_separator)) { it.form }
        }

        is QuizRound.FactOrFiction -> {
            stringResource(if (isTrue) R.string.quiz_statement_is_true else R.string.quiz_statement_is_false)
        }
    }

/** Slides up shortly after an answer with the verdict and a Continue button. */
@Composable
internal fun FeedbackSheet(
    round: QuizRound,
    word: Word,
    correct: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotion()
    var visible by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) delay(QuizMotion.FEEDBACK_DELAY_MS.toLong())
        visible = true
    }
    val enter =
        if (reduceMotion) {
            EnterTransition.None
        } else {
            slideInVertically(spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow)) { it }
        }
    AnimatedVisibility(visible = visible, modifier = modifier, enter = enter) {
        SheetBody(
            title = stringResource(if (correct) R.string.quiz_correct_title else R.string.quiz_wrong_title),
            message =
                if (correct) {
                    stringResource(R.string.quiz_correct_message, word.quizName, word.meaning)
                } else {
                    stringResource(R.string.quiz_wrong_message, round.rightAnswer())
                },
            accent = if (correct) QuizSuccess else MaterialTheme.colorScheme.error,
            onContinue = onContinue,
        )
    }
}

@Composable
private fun SheetBody(
    title: String,
    message: String,
    accent: Color,
    onContinue: () -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = accent.copy(alpha = FeedbackSheetSpec.SHEET_TINT).compositeOver(surface),
        shadowElevation = 8.dp,
    ) {
        Column(
            Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                )
                Text(text = message, style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = surface),
            ) {
                Text(stringResource(R.string.quiz_continue), fontWeight = FontWeight.Bold)
            }
        }
    }
}
