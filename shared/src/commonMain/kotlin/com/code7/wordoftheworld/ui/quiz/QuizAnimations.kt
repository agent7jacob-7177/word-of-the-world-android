package com.code7.wordoftheworld.ui.quiz

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.domain.quiz.XpRules
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.quiz_points
import com.code7.wordoftheworld.ui.res.stringResource
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private object QuizAnimationsSpec {
    const val ENTER_MS = 600
    const val POP_MS = 500
    const val POP_SCALE = 1.04f
    const val SHAKE_MS = 420
    const val BURST_MS = 800
    const val FLOAT_MS = 1200
    const val PARTICLES = 12
    const val BURST_ORIGIN_X = 0.75f
    const val PARTICLE_END_SCALE = 0.4f
    const val FLOAT_FADE_IN = 0.2f
}

private val ShakeOffsetsDp = listOf(-10f, 9f, -7f, 5f, -3f)

/** Slides up and fades in, [index] steps of [QuizMotion.STAGGER_MS] after the first item. */
internal fun Modifier.enterStaggered(index: Int): Modifier =
    composed {
        val reduceMotion = rememberReduceMotion()
        val shown = remember { Animatable(if (reduceMotion) 1f else 0f) }
        LaunchedEffect(reduceMotion) {
            if (reduceMotion) {
                shown.snapTo(1f)
            } else {
                delay(index.toLong() * QuizMotion.STAGGER_MS)
                shown.animateTo(1f, tween(QuizAnimationsSpec.ENTER_MS))
            }
        }
        graphicsLayer {
            alpha = shown.value
            translationY = (1f - shown.value) * QuizMotion.ENTER_OFFSET_DP.dp.toPx()
        }
    }

/** A short scale bump when [active] turns true. */
internal fun Modifier.popWhen(active: Boolean): Modifier =
    composed {
        val reduceMotion = rememberReduceMotion()
        val scale = remember { Animatable(1f) }
        LaunchedEffect(active, reduceMotion) {
            if (active && !reduceMotion) {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec =
                        keyframes {
                            durationMillis = QuizAnimationsSpec.POP_MS
                            QuizAnimationsSpec.POP_SCALE at QuizAnimationsSpec.POP_MS / 2
                        },
                )
            } else {
                scale.snapTo(1f)
            }
        }
        graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
    }

/** A sideways shake when [active] turns true. */
internal fun Modifier.shakeWhen(active: Boolean): Modifier =
    composed {
        val reduceMotion = rememberReduceMotion()
        val offset = remember { Animatable(0f) }
        LaunchedEffect(active, reduceMotion) {
            if (active && !reduceMotion) {
                offset.animateTo(
                    targetValue = 0f,
                    animationSpec =
                        keyframes {
                            durationMillis = QuizAnimationsSpec.SHAKE_MS
                            ShakeOffsetsDp.forEachIndexed { step, dp ->
                                dp at (step + 1) * QuizAnimationsSpec.SHAKE_MS / (ShakeOffsetsDp.size + 1)
                            }
                        },
                )
            } else {
                offset.snapTo(0f)
            }
        }
        graphicsLayer { translationX = offset.value.dp.toPx() }
    }

/**
 * Particle burst and floating "+10", drawn over (and beyond) the parent box.
 * Nothing is left on screen at the end, so with reduced motion nothing is drawn.
 */
@Composable
internal fun BoxScope.Celebration() {
    if (rememberReduceMotion()) return
    ParticleBurst(Modifier.matchParentSize())
    FloatingPoints(Modifier.align(Alignment.CenterEnd))
}

@Composable
private fun ParticleBurst(modifier: Modifier = Modifier) {
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) { time.animateTo(1f, tween(QuizAnimationsSpec.BURST_MS, easing = LinearOutSlowInEasing)) }
    val scheme = MaterialTheme.colorScheme
    val colors = listOf(QuizSuccess, scheme.tertiary, scheme.secondary, scheme.primary)
    Canvas(modifier) {
        val t = time.value
        if (t <= 0f || t >= 1f) return@Canvas
        val origin = Offset(size.width * QuizAnimationsSpec.BURST_ORIGIN_X, size.height / 2)
        repeat(QuizAnimationsSpec.PARTICLES) { i ->
            val angle = 2 * PI.toFloat() * i / QuizAnimationsSpec.PARTICLES
            val reach = (if (i % 2 == 0) 72.dp else 46.dp).toPx() * t
            drawCircle(
                color = colors[i % colors.size],
                radius = 4.dp.toPx() * (1f - (1f - QuizAnimationsSpec.PARTICLE_END_SCALE) * t),
                center = origin + Offset(cos(angle) * reach, sin(angle) * reach),
                alpha = 1f - t,
            )
        }
    }
}

@Composable
private fun FloatingPoints(modifier: Modifier = Modifier) {
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) { time.animateTo(1f, tween(QuizAnimationsSpec.FLOAT_MS)) }
    Box(modifier) {
        Text(
            text = stringResource(Res.string.quiz_points, XpRules.PER_CORRECT),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.tertiary,
            modifier =
                Modifier
                    .graphicsLayer {
                        val t = time.value
                        alpha =
                            if (t < QuizAnimationsSpec.FLOAT_FADE_IN) t / QuizAnimationsSpec.FLOAT_FADE_IN else 1f - t
                        translationY = -60.dp.toPx() * t
                        translationX = -24.dp.toPx()
                    }.clearAndSetSemantics {},
        )
    }
}
