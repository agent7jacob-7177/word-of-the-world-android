package com.code7.wordoftheworld.ui.intro

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.intro_chip_aloha
import com.code7.wordoftheworld.resources.intro_chip_komorebi
import com.code7.wordoftheworld.resources.intro_chip_sisu
import com.code7.wordoftheworld.resources.intro_chip_ubuntu
import com.code7.wordoftheworld.ui.res.stringResource
import org.jetbrains.compose.resources.StringResource

private object Orbit {
    val Diameter = 290.dp
    val Stroke = 1.5.dp
    val Dash = 5.dp
    const val ALPHA = 0.3f
    const val TURN_MS = 20_000
    const val FULL_TURN = 360f
}

private data class OrbitChip(
    val word: StringResource,
    val x: Dp,
    val y: Dp,
)

/** Top-left corners of the chips inside the ring: top, right, bottom and left. */
private val Chips =
    listOf(
        OrbitChip(Res.string.intro_chip_sisu, 120.dp, (-14).dp),
        OrbitChip(Res.string.intro_chip_ubuntu, 242.dp, 120.dp),
        OrbitChip(Res.string.intro_chip_aloha, 110.dp, 270.dp),
        OrbitChip(Res.string.intro_chip_komorebi, (-26).dp, 120.dp),
    )

/**
 * Dashed ring with sample words that turns slowly. It is drawn at full size even where its parent is smaller.
 * [chipTextColor] must be readable on white.
 */
@Composable
internal fun IntroOrbit(
    reduceMotion: Boolean,
    chipTextColor: Color,
    modifier: Modifier = Modifier,
) {
    val angle = rememberAngle(reduceMotion)
    Box(
        modifier
            .requiredSize(Orbit.Diameter)
            .graphicsLayer { rotationZ = angle.value }
            .drawBehind {
                val dash = Orbit.Dash.toPx()
                drawCircle(
                    color = Color.White.copy(alpha = Orbit.ALPHA),
                    style =
                        Stroke(
                            width = Orbit.Stroke.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
                        ),
                )
            },
    ) {
        Chips.forEach { chip ->
            Text(
                text = stringResource(chip.word),
                color = chipTextColor,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier =
                    Modifier
                        .offset(chip.x, chip.y)
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun rememberAngle(reduceMotion: Boolean): State<Float> =
    if (reduceMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        rememberInfiniteTransition(label = "orbit").animateFloat(
            initialValue = 0f,
            targetValue = Orbit.FULL_TURN,
            animationSpec = infiniteRepeatable(tween(Orbit.TURN_MS, easing = LinearEasing)),
            label = "angle",
        )
    }
