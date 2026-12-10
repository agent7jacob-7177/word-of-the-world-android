package com.code7.wordoftheworld.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.ui.quiz.QuizMotion
import kotlinx.coroutines.delay

/**
 * Slide-up + fade entrance, delayed by [index] * [QuizMotion.STAGGER_MS]. Runs once per [key];
 * appears immediately when animations are off.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    key: Any = Unit,
): Modifier =
    composed {
        val reduceMotion = rememberReduceMotion()
        val progress = remember(key) { Animatable(if (reduceMotion) 1f else 0f) }
        val offsetPx = with(LocalDensity.current) { QuizMotion.ENTER_OFFSET_DP.toDp().toPx() }
        LaunchedEffect(key) {
            if (!reduceMotion) {
                delay(index.toLong() * QuizMotion.STAGGER_MS)
                progress.animateTo(
                    1f,
                    spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
                )
            }
        }
        graphicsLayer {
            alpha = progress.value.coerceIn(0f, 1f)
            translationY = (1f - progress.value) * offsetPx
        }
    }
