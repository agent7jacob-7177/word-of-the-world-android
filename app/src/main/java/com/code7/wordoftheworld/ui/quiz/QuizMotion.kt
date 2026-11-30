package com.code7.wordoftheworld.ui.quiz

import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Shared motion tokens for the quiz and passport so every screen moves the same way. */
object QuizMotion {
    /** Delay between staggered entrance items (options, stats, stamps). */
    const val STAGGER_MS = 90

    /** Entrance slide distance in dp. */
    const val ENTER_OFFSET_DP = 24

    /** Pause after a correct/wrong answer before the feedback sheet slides up. */
    const val FEEDBACK_DELAY_MS = 450

    fun <T> bouncy(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow,
            )
        }

    fun <T> smooth(
        reduceMotion: Boolean,
        durationMs: Int = 600,
    ): FiniteAnimationSpec<T> = if (reduceMotion) snap() else tween(durationMs)
}

/**
 * True when the user turned animations off (Developer options / Accessibility "Remove animations").
 * Every quiz/passport animation must then jump straight to its end state.
 */
@Composable
fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
