package com.code7.wordoftheworld.ui.word

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.pronounce
import com.code7.wordoftheworld.resources.word_say_it
import com.code7.wordoftheworld.ui.res.stringResource
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private object Wave {
    const val BARS = 9
    const val PERIOD_MS = 1_000
    const val PHASE_STEP = 0.12f

    /** Bar heights while silent, as a fraction of the tallest. */
    val Resting = listOf(0.5f, 0.8f, 1f, 0.65f, 0.35f, 0.3f, 0.5f, 0.75f, 0.95f)
    const val MIN_FRACTION = 0.28f
    const val BAR_AND_GAP = 5f
    const val BAR = 3f

    // The speech engine reports no end of utterance, so its length is estimated from the word.
    const val BASE_SPEECH_MS = 600L
    const val SPEECH_MS_PER_CHAR = 120L
    const val MIN_SPEECH_MS = 1_200L
    const val MAX_SPEECH_MS = 3_500L
}

internal object SoundWaveTags {
    const val SPEAKING = "sound_wave_speaking"
    const val IDLE = "sound_wave_idle"
}

internal fun estimatedSpeechMs(text: String): Long =
    (Wave.BASE_SPEECH_MS + Wave.SPEECH_MS_PER_CHAR * text.length)
        .coerceIn(Wave.MIN_SPEECH_MS, Wave.MAX_SPEECH_MS)

/** White "Say it" pill; its sound wave moves while the word is being spoken. */
@Composable
internal fun SayItPill(
    spokenText: String,
    accent: Color,
    onPronounce: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var taps by remember { mutableIntStateOf(0) }
    var speaking by remember { mutableStateOf(false) }
    LaunchedEffect(taps) {
        if (taps > 0) {
            speaking = true
            delay(estimatedSpeechMs(spokenText))
            speaking = false
        }
    }
    val description = stringResource(Res.string.pronounce)
    Surface(
        onClick = {
            taps++
            onPronounce()
        },
        modifier = modifier.heightIn(min = 48.dp).testTag("word-say-it").semantics { contentDescription = description },
        shape = CircleShape,
        color = Color.White,
        contentColor = accent,
    ) {
        Row(
            Modifier.padding(start = 10.dp, end = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(30.dp).background(accent, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp), tint = Color.White)
            }
            SoundWave(speaking, accent)
            Text(
                stringResource(Res.string.word_say_it),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun SoundWave(
    speaking: Boolean,
    color: Color,
) {
    val animate = speaking && !rememberReduceMotion()
    val phase: State<Float> =
        if (animate) {
            rememberInfiniteTransition(label = "soundWave").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(Wave.PERIOD_MS, easing = LinearEasing)),
                label = "phase",
            )
        } else {
            rememberUpdatedState(0f)
        }
    val tag = if (speaking) SoundWaveTags.SPEAKING else SoundWaveTags.IDLE
    Canvas(Modifier.size(width = (Wave.BARS * Wave.BAR_AND_GAP).dp, height = 18.dp).testTag(tag)) {
        repeat(Wave.BARS) { index ->
            val fraction =
                if (animate) {
                    val wave = abs(sin(PI * (phase.value - index * Wave.PHASE_STEP))).toFloat()
                    Wave.MIN_FRACTION + (1f - Wave.MIN_FRACTION) * wave
                } else {
                    Wave.Resting[index]
                }
            val height = size.height * fraction
            drawRoundRect(
                color = color,
                topLeft = Offset(index * Wave.BAR_AND_GAP.dp.toPx(), (size.height - height) / 2),
                size = Size(Wave.BAR.dp.toPx(), height),
                cornerRadius = CornerRadius(Wave.BAR.dp.toPx()),
            )
        }
    }
}
