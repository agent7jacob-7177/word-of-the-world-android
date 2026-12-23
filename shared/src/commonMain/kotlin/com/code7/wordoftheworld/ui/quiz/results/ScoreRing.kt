package com.code7.wordoftheworld.ui.quiz.results

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.results_score
import com.code7.wordoftheworld.resources.results_score_description
import com.code7.wordoftheworld.resources.results_score_label
import com.code7.wordoftheworld.ui.res.stringResource

private object Ring {
    val Diameter = 190.dp
    val Width = 14.dp
    val Easing = CubicBezierEasing(0.3f, 0.8f, 0.3f, 1f)
    const val TOP_ANGLE = -90f
    const val FULL_TURN = 360f
}

/** How much of the ring's fill is done (0..1, eased) at [timeMs] of the celebration. */
internal fun ringFill(timeMs: Float): Float =
    Ring.Easing.transform(ResultsTimeline.progress(timeMs, ResultsTimeline.RING_START_MS, ResultsTimeline.RING_MS))

/** Ring that fills to [correct] / [total], with the score inside. */
@Composable
internal fun ScoreRing(
    correct: Int,
    total: Int,
    colors: ResultsColors,
    timeMs: () -> Float,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(Res.string.results_score_description, correct, total)
    Box(
        modifier
            .size(Ring.Diameter)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        RingArc(if (total > 0) correct.toFloat() / total else 0f, colors, timeMs)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(Res.string.results_score, correct, total),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Black,
                color = colors.text,
            )
            Text(
                text = stringResource(Res.string.results_score_label),
                style = MaterialTheme.typography.labelLarge,
                color = colors.muted,
            )
        }
    }
}

@Composable
private fun RingArc(
    fraction: Float,
    colors: ResultsColors,
    timeMs: () -> Float,
) {
    Canvas(Modifier.size(Ring.Diameter)) {
        val width = Ring.Width.toPx()
        val stroke = Stroke(width, cap = StrokeCap.Round)
        val topLeft = Offset(width / 2, width / 2)
        val arcSize = Size(size.width - width, size.height - width)
        val filled = ringFill(timeMs())
        drawArc(colors.faint, 0f, Ring.FULL_TURN, false, topLeft, arcSize, style = stroke)
        val sweep = Ring.FULL_TURN * fraction * filled
        if (sweep > 0f) {
            val brush = Brush.verticalGradient(listOf(colors.gold, colors.mint))
            drawArc(brush, Ring.TOP_ANGLE, sweep, false, topLeft, arcSize, style = stroke)
        }
    }
}
