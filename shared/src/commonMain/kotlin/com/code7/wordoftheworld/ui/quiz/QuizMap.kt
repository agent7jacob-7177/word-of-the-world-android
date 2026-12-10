package com.code7.wordoftheworld.ui.quiz

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.domain.quiz.CountryOption
import com.code7.wordoftheworld.domain.quiz.QuizRound
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.quiz_pin_description
import com.code7.wordoftheworld.ui.map.Equirectangular
import com.code7.wordoftheworld.ui.map.WorldMap
import com.code7.wordoftheworld.ui.res.stringResource
import kotlinx.coroutines.delay

private object QuizMapSpec {
    /** Width over height of [WorldMap]. */
    const val WORLD_ASPECT = 2.5f
    const val ZOOM = 1.8f
    const val ZOOM_MS = 1400
    const val RIPPLE_MS = 1400
    const val RIPPLE_START = 0.1f
    const val RIPPLE_ALPHA = 0.9f
    const val STILL_RIPPLE = 0.5f
    const val WINNER_SCALE = 1.35f
    const val PINS_DELAY_STEPS = 3

    /** Turns the square corner of the teardrop down. */
    const val PIN_DEGREES = 45f
}

private val MapHeight = 240.dp
private val PinSize = 30.dp
private val PinDrop = 40.dp
private val RippleRadius = 40.dp
private val PinTip = TransformOrigin(0.5f, 1f)

/** Where a coordinate sits on a map layer of the given size, before zooming. */
internal fun mapPoint(
    country: CountryOption,
    width: Float,
    height: Float,
): Offset = Equirectangular.project(country.lon, country.lat, width, height, Equirectangular.DisplayLatitudes)

/** Where [point] ends up when the map is scaled by [scale] around [origin]. */
internal fun zoomed(
    point: Offset,
    origin: Offset,
    scale: Float,
): Offset = origin + (point - origin) * scale

/**
 * The world map with a numbered pin per option. Once [revealed] it zooms towards the answer, which lights
 * up with a ripple while the other pins fade away. Pins keep their size while the map zooms.
 */
@Composable
internal fun QuizMap(
    round: QuizRound.WhereInWorld,
    revealed: Boolean,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotion()
    val zoom =
        animateFloatAsState(
            if (revealed) QuizMapSpec.ZOOM else 1f,
            if (reduceMotion) snap() else tween(QuizMapSpec.ZOOM_MS, easing = FastOutSlowInEasing),
            label = "mapZoom",
        )
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(MapHeight)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(colors.secondaryContainer, colors.surfaceVariant))),
    ) {
        val mapHeight = maxWidth / QuizMapSpec.WORLD_ASPECT
        val top = (MapHeight - mapHeight) / 2
        val points =
            round.options.map {
                val point = mapPoint(it, maxWidth.value, mapHeight.value)
                DpOffset(point.x.dp, point.y.dp)
            }
        val answer = points[round.correctIndex]
        ZoomingWorld(
            highlight = if (revealed) setOf(round.options[round.correctIndex].countryIso2) else emptySet(),
            origin = TransformOrigin(answer.x / maxWidth, answer.y / mapHeight),
            zoom = zoom,
            modifier = Modifier.offset(y = top).size(maxWidth, mapHeight),
        )
        round.options.forEachIndexed { index, country ->
            val isAnswer = index == round.correctIndex
            val position = {
                val point =
                    zoomed(
                        Offset(points[index].x.value, points[index].y.value),
                        Offset(answer.x.value, answer.y.value),
                        zoom.value,
                    )
                DpOffset(point.x.dp, point.y.dp + top)
            }
            if (revealed && isAnswer) Ripple(position())
            MapPin(
                number = index + 1,
                countryName = country.name,
                fate = pinFate(revealed, isAnswer),
                position = position(),
            )
        }
    }
}

@Composable
private fun ZoomingWorld(
    highlight: Set<String>,
    origin: TransformOrigin,
    zoom: State<Float>,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.graphicsLayer {
            transformOrigin = origin
            scaleX = zoom.value
            scaleY = zoom.value
        },
    ) {
        WorldMap(highlight = highlight, pins = emptyList())
    }
}

internal enum class PinFate { WAITING, WINNER, LOSER }

private fun pinFate(
    revealed: Boolean,
    isAnswer: Boolean,
): PinFate =
    when {
        !revealed -> PinFate.WAITING
        isAnswer -> PinFate.WINNER
        else -> PinFate.LOSER
    }

/** A numbered teardrop whose tip is at [position]; it drops in with a bounce. */
@Composable
private fun MapPin(
    number: Int,
    countryName: String,
    fate: PinFate,
    position: DpOffset,
) {
    val reduceMotion = rememberReduceMotion()
    val drop = rememberPinDrop(number, reduceMotion)
    val scale by animateFloatAsState(
        if (fate == PinFate.WINNER) QuizMapSpec.WINNER_SCALE else 1f,
        QuizMotion.bouncy(reduceMotion),
        label = "pinScale",
    )
    val alpha by animateFloatAsState(
        if (fate == PinFate.LOSER) 0f else 1f,
        QuizMotion.smooth(reduceMotion),
        label = "pinAlpha",
    )
    val description = stringResource(Res.string.quiz_pin_description, number, countryName)
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .offset(x = position.x - PinSize / 2, y = position.y - PinSize)
            .size(PinSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = -PinDrop.toPx() * (1f - drop.value)
                this.alpha = alpha * drop.value.coerceIn(0f, 1f)
                transformOrigin = PinTip
            }.clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(PinSize).rotate(QuizMapSpec.PIN_DEGREES),
            shape = RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 50),
            color = if (fate == PinFate.WINNER) QuizSuccess else colors.secondary,
            shadowElevation = 3.dp,
        ) {}
        Text("$number", color = colors.surface, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun rememberPinDrop(
    number: Int,
    reduceMotion: Boolean,
): State<Float> {
    val drop = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            drop.snapTo(1f)
        } else {
            delay((QuizMapSpec.PINS_DELAY_STEPS + number).toLong() * QuizMotion.STAGGER_MS)
            drop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
        }
    }
    return drop.asState()
}

@Composable
private fun Ripple(center: DpOffset) {
    val progress =
        if (rememberReduceMotion()) {
            remember {
                mutableFloatStateOf(
                    QuizMapSpec.STILL_RIPPLE,
                )
            }
        } else {
            ripplePulse()
        }
    val color = MaterialTheme.colorScheme.primary
    Canvas(Modifier.offset(center.x - RippleRadius, center.y - RippleRadius).size(RippleRadius * 2)) {
        val t = progress.value
        drawCircle(
            color = color,
            radius = size.minDimension / 2 * (QuizMapSpec.RIPPLE_START + (1f - QuizMapSpec.RIPPLE_START) * t),
            alpha = QuizMapSpec.RIPPLE_ALPHA * (1f - t),
            style = Stroke(width = 3.dp.toPx()),
        )
    }
}

@Composable
private fun ripplePulse(): State<Float> =
    rememberInfiniteTransition(label = "ripple").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(QuizMapSpec.RIPPLE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "rippleProgress",
    )
