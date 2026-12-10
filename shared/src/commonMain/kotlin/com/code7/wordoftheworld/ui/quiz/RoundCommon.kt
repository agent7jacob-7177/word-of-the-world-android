package com.code7.wordoftheworld.ui.quiz

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.quiz_round_kicker
import com.code7.wordoftheworld.ui.res.stringResource
import org.jetbrains.compose.resources.StringResource

/** The one colour the theme does not provide. */
internal val QuizSuccess = Color(0xFF1E9E62)

/** "Round [current] of [total]". */
internal data class RoundNumber(
    val current: Int,
    val total: Int,
)

/** The word as it reads in English text. */
internal val Word.quizName: String get() = transliteration.ifBlank { word }

@Composable
internal fun RoundKicker(
    number: RoundNumber,
    topic: StringResource,
    modifier: Modifier = Modifier,
) {
    Text(
        text =
            stringResource(Res.string.quiz_round_kicker, number.current, number.total, stringResource(topic))
                .uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.12.em,
        color = MaterialTheme.colorScheme.secondary,
        modifier = modifier.enterStaggered(0),
    )
}

/** A question heading with [highlight] picked out in [highlightColor]. */
@Composable
internal fun RoundQuestion(
    text: String,
    modifier: Modifier = Modifier,
    highlight: String = "",
    highlightColor: Color = MaterialTheme.colorScheme.primary,
) {
    val styled =
        buildAnnotatedString {
            append(text)
            val start = if (highlight.isEmpty()) -1 else text.indexOf(highlight)
            if (start >= 0) addStyle(SpanStyle(color = highlightColor), start, start + highlight.length)
        }
    Text(
        text = styled,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.ExtraBold,
        modifier = modifier.enterStaggered(1).semantics { heading() },
    )
}
