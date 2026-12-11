package com.code7.wordoftheworld.ui.quiz

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.quiz_state_right
import com.code7.wordoftheworld.resources.quiz_state_wrong
import com.code7.wordoftheworld.ui.res.stringResource

private object OptionCardSpec {
    const val DIMMED_ALPHA = 0.45f
    const val RESULT_TINT = 0.12f
}

/** How an option looks once the round is answered. */
internal enum class OptionMark { OPEN, RIGHT, WRONG, DIMMED }

internal fun optionMark(
    index: Int,
    correctIndex: Int,
    answered: AnswerState?,
): OptionMark =
    when {
        answered == null -> OptionMark.OPEN
        index == correctIndex -> OptionMark.RIGHT
        (answered.answer as? Answer.Option)?.index == index -> OptionMark.WRONG
        else -> OptionMark.DIMMED
    }

/** What an option card shows: a short [badge] (A, B… or a pin number), its [text] and what TalkBack reads. */
internal data class OptionLabel(
    val badge: String,
    val text: String,
    val description: String,
    /** The option's position, for its test id. */
    val index: Int,
)

/** One tappable answer. [celebrate] adds the burst and "+10" to the right answer the user picked. */
@Composable
internal fun OptionCard(
    label: OptionLabel,
    mark: OptionMark,
    celebrate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotion()
    val accent = markAccent(mark)
    val surface = MaterialTheme.colorScheme.surface
    val container by animateColorAsState(
        accent?.copy(alpha = OptionCardSpec.RESULT_TINT)?.compositeOver(surface) ?: surface,
        QuizMotion.smooth(reduceMotion),
        label = "optionContainer",
    )
    val alpha by animateFloatAsState(
        if (mark == OptionMark.DIMMED) OptionCardSpec.DIMMED_ALPHA else 1f,
        QuizMotion.smooth(reduceMotion),
        label = "optionAlpha",
    )
    val state = markDescription(mark)
    Box(modifier.popWhen(mark == OptionMark.RIGHT).shakeWhen(mark == OptionMark.WRONG)) {
        Surface(
            onClick = onClick,
            enabled = mark == OptionMark.OPEN,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .heightIn(min = 56.dp)
                    .testTag("quiz-option-${label.index}")
                    .alpha(alpha)
                    .semantics {
                        contentDescription = label.description
                        if (state != null) stateDescription = state
                    },
            shape = RoundedCornerShape(18.dp),
            color = container,
            border = BorderStroke(2.dp, accent ?: MaterialTheme.colorScheme.outlineVariant),
        ) {
            OptionRow(label, accent)
        }
        if (celebrate) Celebration()
    }
}

@Composable
private fun OptionRow(
    label: OptionLabel,
    accent: Color?,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = accent ?: colors.secondaryContainer,
            contentColor = if (accent != null) colors.surface else colors.onSecondaryContainer,
        ) {
            Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                Text(label.badge, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
        Text(label.text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun markAccent(mark: OptionMark): Color? =
    when (mark) {
        OptionMark.RIGHT -> QuizSuccess
        OptionMark.WRONG -> MaterialTheme.colorScheme.error
        OptionMark.OPEN, OptionMark.DIMMED -> null
    }

@Composable
private fun markDescription(mark: OptionMark): String? =
    when (mark) {
        OptionMark.RIGHT -> stringResource(Res.string.quiz_state_right)
        OptionMark.WRONG -> stringResource(Res.string.quiz_state_wrong)
        OptionMark.OPEN, OptionMark.DIMMED -> null
    }
