package com.code7.wordoftheworld.ui.today

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.domain.quiz.XpRules
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.today_quiz_done
import com.code7.wordoftheworld.resources.today_quiz_play
import com.code7.wordoftheworld.resources.today_quiz_play_description
import com.code7.wordoftheworld.resources.today_quiz_subtitle
import com.code7.wordoftheworld.resources.today_quiz_unlocked
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.theme.ContinentColors

private object Shine {
    const val PERIOD_MS = 2_400

    /** The sweep crosses the banner in the first part of the period and then rests. */
    const val SWEEP_MS = 1_440
    const val ALPHA = 0.28f
    const val WIDTH_FRACTION = 0.4f
    const val SUBTITLE_ALPHA = 0.85f
    const val ROUNDS = 4
}

/** Invites the user to today's quiz, in the colours of today's word. */
@Composable
internal fun QuizUnlockCard(
    colors: ContinentColors,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .fillMaxWidth()
            .shadow(10.dp, shape)
            .clip(shape)
            .background(colors.brush)
            .shine()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("✦", color = Color.White, fontSize = 26.sp)
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.today_quiz_unlocked),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            )
            Text(
                stringResource(
                    Res.string.today_quiz_subtitle,
                    Shine.ROUNDS,
                    XpRules.xpFor(Shine.ROUNDS, Shine.ROUNDS),
                ),
                color = Color.White.copy(alpha = Shine.SUBTITLE_ALPHA),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        PlayButton(colors.end, onPlay)
    }
}

@Composable
private fun PlayButton(
    textColor: Color,
    onPlay: () -> Unit,
) {
    val description = stringResource(Res.string.today_quiz_play_description)
    Button(
        onClick = onPlay,
        modifier =
            Modifier.heightIn(min = 48.dp).testTag("today-quiz-play").semantics {
                contentDescription =
                    description
            },
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = textColor),
    ) {
        Text(stringResource(Res.string.today_quiz_play), fontWeight = FontWeight.ExtraBold)
    }
}

/** A band of light that sweeps across the content again and again; absent when animations are off. */
@Composable
private fun Modifier.shine(): Modifier {
    if (rememberReduceMotion()) return this
    val sweep =
        rememberInfiniteTransition(label = "shine").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    keyframes {
                        durationMillis = Shine.PERIOD_MS
                        0f at 0 using LinearEasing
                        1f at Shine.SWEEP_MS
                    },
                ),
            label = "sweep",
        )
    return drawWithContent {
        drawContent()
        val band = size.width * Shine.WIDTH_FRACTION
        val start = -band + (size.width + band) * sweep.value
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = Shine.ALPHA), Color.Transparent),
                start = Offset(start, 0f),
                end = Offset(start + band, size.height / 2),
            ),
        )
    }
}

/** Shown instead of the invitation once today's quiz is finished. */
@Composable
internal fun QuizDoneCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            stringResource(Res.string.today_quiz_done),
            Modifier.padding(16.dp).testTag("today-quiz-done"),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
    }
}
