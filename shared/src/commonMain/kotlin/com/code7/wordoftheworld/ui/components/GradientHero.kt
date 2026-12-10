package com.code7.wordoftheworld.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.ui.theme.ContinentColors

private object Hero {
    const val BLOB_ALPHA = 0.18f
    const val SMALL_BLOB_ALPHA = 0.12f
    const val DRIFT_MS = 7_000
    const val BIG_BLOB_RATIO = 0.45f
    const val SMALL_BLOB_RATIO = 0.5f
    const val DRIFT_PX = 24f
}

/**
 * Rounded gradient surface with two slowly drifting light blobs (static when animations are off).
 * Content is drawn on top with [contentPadding]; use white / onPrimary text.
 */
@Composable
fun GradientHero(
    colors: ContinentColors,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    contentPadding: Dp = 22.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val reduceMotion = rememberReduceMotion()
    val drift =
        if (reduceMotion) {
            0f
        } else {
            rememberInfiniteTransition(label = "heroDrift")
                .animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(Hero.DRIFT_MS, easing = LinearEasing), RepeatMode.Reverse),
                    label = "drift",
                ).value
        }
    Box(
        modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.brush),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val r = size.minDimension * Hero.BIG_BLOB_RATIO
            val d = drift * Hero.DRIFT_PX
            drawCircle(Color.White.copy(alpha = Hero.BLOB_ALPHA), r, Offset(size.width - r / 2 - d, d))
            drawCircle(
                Color.White.copy(alpha = Hero.SMALL_BLOB_ALPHA),
                r * Hero.SMALL_BLOB_RATIO,
                Offset(
                    d,
                    size.height - d / 2,
                ),
            )
        }
        Box(Modifier.padding(contentPadding), content = content)
    }
}
