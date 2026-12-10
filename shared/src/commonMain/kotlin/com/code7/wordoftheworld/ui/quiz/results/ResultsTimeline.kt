package com.code7.wordoftheworld.ui.quiz.results

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.code7.wordoftheworld.platform.rememberReduceMotion

/** Timings of the results celebration, in milliseconds from when the screen appears (design screen 6). */
internal object ResultsTimeline {
    const val RING_START_MS = 500
    const val RING_MS = 1_600
    const val HEADLINE_START_MS = 2_000
    const val HEADLINE_MS = 600
    const val CHIP_START_MS = 2_300
    const val CHIP_STEP_MS = 150
    const val CHIP_MS = 500
    const val FLAME_START_MS = 2_600
    const val FLAME_MS = 900
    const val FLAME_PULSES = 3
    const val STAMP_START_MS = 3_100
    const val STAMP_MS = 450
    const val SHOCK_START_MS = 3_500
    const val SHOCK_MS = 700
    const val END_MS = 6_400

    /** Progress (0..1) at [timeMs] of a step that starts at [startMs] and lasts [durationMs]. */
    fun progress(
        timeMs: Float,
        startMs: Int,
        durationMs: Int,
    ): Float = ((timeMs - startMs) / durationMs).coerceIn(0f, 1f)
}

/**
 * The celebration clock, read while drawing. It starts at its end when animations are off, or when the
 * celebration has already played (rotation, coming back from the passport).
 */
@Composable
internal fun rememberResultsTime(): () -> Float {
    val reduceMotion = rememberReduceMotion()
    var played by rememberSaveable { mutableStateOf(false) }
    val end = ResultsTimeline.END_MS.toFloat()
    val time = remember { Animatable(if (reduceMotion || played) end else 0f) }
    LaunchedEffect(reduceMotion) {
        played = true
        if (reduceMotion) {
            time.snapTo(end)
        } else {
            time.animateTo(end, tween((end - time.value).toInt(), easing = LinearEasing))
        }
    }
    return remember(time) { { time.value } }
}
