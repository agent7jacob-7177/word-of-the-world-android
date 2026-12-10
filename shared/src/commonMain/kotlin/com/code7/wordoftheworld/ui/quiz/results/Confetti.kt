package com.code7.wordoftheworld.ui.quiz.results

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

private object ConfettiSpec {
    const val PIECES = 30
    const val FIRST_START_MS = 2_000
    const val START_STEP_MS = 120
    const val START_GROUPS = 7
    const val FASTEST_MS = 2_200
    const val FALL_STEP_MS = 350
    const val FALL_GROUPS = 5
    const val COLUMN_STEP = 37
    const val COLUMNS = 360
    const val SPIN_STEP = 97
    const val MAX_SPIN = 720
    val Width = 9.dp
    val Height = 14.dp
    val Above = 20.dp
}

/** Paper falling through the whole screen. Nothing remains at the end, so reduced motion draws nothing. */
@Composable
internal fun Confetti(
    colors: ResultsColors,
    timeMs: () -> Float,
    modifier: Modifier = Modifier,
) {
    val palette = listOf(colors.gold, colors.mint, colors.lavender, colors.text)
    Canvas(modifier) {
        val piece = Size(ConfettiSpec.Width.toPx(), ConfettiSpec.Height.toPx())
        val above = ConfettiSpec.Above.toPx()
        repeat(ConfettiSpec.PIECES) { i ->
            val fallen = fallProgress(i, timeMs())
            if (fallen > 0f && fallen < 1f) {
                val x = size.width * (i * ConfettiSpec.COLUMN_STEP % ConfettiSpec.COLUMNS) / ConfettiSpec.COLUMNS
                val topLeft = Offset(x, -above + (size.height + above) * fallen)
                val spin = fallen * (i * ConfettiSpec.SPIN_STEP % ConfettiSpec.MAX_SPIN)
                rotate(spin, topLeft + Offset(piece.width / 2, piece.height / 2)) {
                    drawRect(palette[i % palette.size], topLeft, piece)
                }
            }
        }
    }
}

private fun fallProgress(
    piece: Int,
    timeMs: Float,
): Float =
    ResultsTimeline.progress(
        timeMs = timeMs,
        startMs = ConfettiSpec.FIRST_START_MS + piece % ConfettiSpec.START_GROUPS * ConfettiSpec.START_STEP_MS,
        durationMs = ConfettiSpec.FASTEST_MS + piece % ConfettiSpec.FALL_GROUPS * ConfettiSpec.FALL_STEP_MS,
    )
