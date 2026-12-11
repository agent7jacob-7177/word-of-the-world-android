package com.code7.wordoftheworld.ui.quiz

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.quiz_close
import com.code7.wordoftheworld.resources.quiz_progress_description
import com.code7.wordoftheworld.resources.quiz_xp
import com.code7.wordoftheworld.resources.quiz_xp_description
import com.code7.wordoftheworld.ui.res.stringResource

@Composable
internal fun CloseButton(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClose, modifier = modifier.padding(4.dp).testTag("quiz-close")) {
        Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.quiz_close))
    }
}

@Composable
internal fun QuizTopBar(
    progress: Float,
    xp: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CloseButton(onClose)
        QuizProgressBar(progress, Modifier.weight(1f))
        XpCounter(xp)
    }
}

@Composable
private fun QuizProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotion()
    val shown by animateFloatAsState(progress, QuizMotion.bouncy(reduceMotion), label = "quizProgress")
    val description = stringResource(Res.string.quiz_progress_description)
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .height(10.dp)
            .clip(CircleShape)
            .background(colors.surfaceVariant)
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
            },
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(shown.coerceIn(0f, 1f))
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(colors.primary, QuizSuccess))),
        )
    }
}

@Composable
private fun XpCounter(xp: Int) {
    val reduceMotion = rememberReduceMotion()
    val shown by animateIntAsState(xp, QuizMotion.smooth(reduceMotion), label = "quizXp")
    val description = stringResource(Res.string.quiz_xp_description, xp)
    Text(
        text = stringResource(Res.string.quiz_xp, shown),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
    )
}
