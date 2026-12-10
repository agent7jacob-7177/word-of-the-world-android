package com.code7.wordoftheworld.ui.quiz.results

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.domain.quiz.RecordResult
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.results_level_description
import com.code7.wordoftheworld.resources.results_level_label
import com.code7.wordoftheworld.resources.results_level_up_description
import com.code7.wordoftheworld.resources.results_level_up_label
import com.code7.wordoftheworld.resources.results_streak_description
import com.code7.wordoftheworld.resources.results_streak_flame
import com.code7.wordoftheworld.resources.results_streak_label
import com.code7.wordoftheworld.resources.results_xp_description
import com.code7.wordoftheworld.resources.results_xp_label
import com.code7.wordoftheworld.resources.results_xp_value
import com.code7.wordoftheworld.ui.quiz.QuizMotion
import com.code7.wordoftheworld.ui.res.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private object Chip {
    val Shape = RoundedCornerShape(18.dp)
    val MaxRowWidth = 420.dp
    const val FLAME_GROWTH = 0.5f
    const val FLAME_TILT = -8f
}

/** XP, streak and level, sliding in one after the other. */
@Composable
internal fun StatChips(
    record: RecordResult,
    colors: ResultsColors,
    timeMs: () -> Float,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .widthIn(max = Chip.MaxRowWidth)
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val slot = Modifier.weight(1f).fillMaxHeight()
        XpChip(record.xpGained, colors, slot.enterAt(0, timeMs))
        StreakChip(record.progress.streak, colors, timeMs, slot.enterAt(1, timeMs))
        LevelChip(record, colors, slot.enterAt(2, timeMs))
    }
}

@Composable
private fun XpChip(
    xp: Int,
    colors: ResultsColors,
    modifier: Modifier,
) {
    StatChip(
        label = stringResource(Res.string.results_xp_label),
        description = stringResource(Res.string.results_xp_description, xp),
        colors = colors,
        modifier = modifier,
    ) { ChipValue(stringResource(Res.string.results_xp_value, xp), colors) }
}

@Composable
private fun StreakChip(
    streak: Int,
    colors: ResultsColors,
    timeMs: () -> Float,
    modifier: Modifier,
) {
    StatChip(
        label = stringResource(Res.string.results_streak_label),
        description = stringResource(Res.string.results_streak_description, streak),
        colors = colors,
        modifier = modifier,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            ChipValue(
                text = stringResource(Res.string.results_streak_flame),
                colors = colors,
                modifier = if (streak > 0) Modifier.flamePulse(timeMs) else Modifier,
            )
            ChipValue(streak.toString(), colors)
        }
    }
}

@Composable
private fun LevelChip(
    record: RecordResult,
    colors: ResultsColors,
    modifier: Modifier,
) {
    val level = record.progress.level
    val label = if (record.leveledUp) Res.string.results_level_up_label else Res.string.results_level_label
    val description =
        if (record.leveledUp) Res.string.results_level_up_description else Res.string.results_level_description
    StatChip(
        label = stringResource(label),
        description = stringResource(description, level),
        colors = colors,
        modifier = modifier,
    ) { ChipValue(level.toString(), colors) }
}

@Composable
private fun StatChip(
    label: String,
    description: String,
    colors: ResultsColors,
    modifier: Modifier = Modifier,
    value: @Composable () -> Unit,
) {
    Column(
        modifier
            .background(colors.chip, Chip.Shape)
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        value()
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ChipValue(
    text: String,
    colors: ResultsColors,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Black,
        color = colors.text,
    )
}

private fun Modifier.enterAt(
    index: Int,
    timeMs: () -> Float,
): Modifier =
    graphicsLayer {
        val start = ResultsTimeline.CHIP_START_MS + index * ResultsTimeline.CHIP_STEP_MS
        val shown = ResultsTimeline.progress(timeMs(), start, ResultsTimeline.CHIP_MS)
        alpha = shown
        translationY = (1f - shown) * QuizMotion.ENTER_OFFSET_DP.dp.toPx()
    }

private fun Modifier.flamePulse(timeMs: () -> Float): Modifier =
    graphicsLayer {
        val pulses =
            ResultsTimeline.FLAME_PULSES *
                ResultsTimeline.progress(
                    timeMs(),
                    ResultsTimeline.FLAME_START_MS,
                    ResultsTimeline.FLAME_MS * ResultsTimeline.FLAME_PULSES,
                )
        val strength = abs(sin(pulses * PI.toFloat()))
        scaleX = 1f + Chip.FLAME_GROWTH * strength
        scaleY = scaleX
        rotationZ = Chip.FLAME_TILT * strength
    }
