package com.code7.wordoftheworld.ui.quiz

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.platform.urlHost
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.quiz_source
import com.code7.wordoftheworld.resources.quiz_stamp_false
import com.code7.wordoftheworld.resources.quiz_stamp_true
import com.code7.wordoftheworld.ui.res.stringResource
import kotlinx.coroutines.launch
import kotlin.math.abs

/** The side a drag of [offset] over a card [width] wide picks: true, false, or null if too short. */
internal fun swipeDecision(
    offset: Float,
    width: Float,
): Boolean? = if (width > 0f && abs(offset) >= width * SwipeSpec.SWIPE_THRESHOLD) offset > 0f else null

/** -1 (fully left) to 1 (fully right); 1 in size is where the card comes to rest. */
private fun lean(
    offset: Float,
    width: Float,
): Float = if (width > 0f) (offset / (width * SwipeSpec.SETTLED_OFFSET)).coerceIn(-1f, 1f) else 0f

/**
 * How visible the TRUE ([isTrue]) or FALSE stamp is (0..1) with the card [lean]ing. While the user drags, a
 * stamp shows as the card leans its way. Once [saidTrue] is known only that side's stamp can show, and it
 * stays in full once the card has passed the middle. The answered card settles with a spring from wherever
 * it was let go, far past its resting place, and overshoots across the middle: the lean of the other side
 * is then briefly positive, which showed the wrong stamp (task 2022).
 */
internal fun stampStrength(
    isTrue: Boolean,
    lean: Float,
    saidTrue: Boolean?,
): Float =
    when {
        saidTrue == null -> {
            (if (isTrue) lean else -lean).coerceIn(0f, 1f)
        }

        // Past the middle the stamp has been in full for a while already.
        saidTrue == isTrue -> {
            val own = if (isTrue) lean else -lean
            if (own < 0f) 1f else own.coerceAtMost(1f)
        }

        else -> {
            0f
        }
    }

/** The statement card: follows the finger, tilts and shows a TRUE or FALSE stamp. */
@Composable
internal fun SwipeCard(
    text: String,
    sourceUrl: String?,
    answered: AnswerState?,
    onSwipe: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotion()
    val offset = remember { Animatable(0f) }
    var width by remember { mutableFloatStateOf(0f) }
    val saidTrue = (answered?.answer as? Answer.Fact)?.saidTrue
    LaunchedEffect(saidTrue, reduceMotion) {
        if (saidTrue == null) return@LaunchedEffect
        val rest = width * SwipeSpec.SETTLED_OFFSET * if (saidTrue) 1 else -1
        offset.animateTo(rest, QuizMotion.bouncy(reduceMotion))
    }
    Box(modifier.fillMaxWidth()) {
        CardBehind()
        Box(
            Modifier
                .onSizeChanged { width = it.width.toFloat() }
                .swipeable(offset, answered == null, onSwipe)
                .graphicsLayer {
                    translationX = offset.value
                    rotationZ = SwipeSpec.SETTLED_DEGREES * lean(offset.value, size.width)
                }.testTag(SwipeSpec.SWIPE_CARD_TAG),
        ) {
            StatementFace(text, sourceUrl, saidTrue?.let { resultColor(answered.correct) })
            SwipeStamp(isTrue = true) { stampStrength(true, lean(offset.value, width), saidTrue) }
            SwipeStamp(isTrue = false) { stampStrength(false, lean(offset.value, width), saidTrue) }
            if (answered?.correct == true) Celebration()
        }
    }
}

/**
 * Surface for cards and round buttons that sit on the page background. In dark theme `surface` equals
 * `background` and shadows do not show, so the card takes a lighter container tone.
 */
@Composable
internal fun raisedSurface(): Color {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < RaisedSurfaceSpec.DARK_LUMINANCE
    return if (dark) colors.surfaceContainerHigh else colors.surfaceContainerLowest
}

private object RaisedSurfaceSpec {
    const val DARK_LUMINANCE = 0.5f
}

@Composable
private fun resultColor(correct: Boolean): Color = if (correct) QuizSuccess else MaterialTheme.colorScheme.error

@Composable
private fun Modifier.swipeable(
    offset: Animatable<Float, *>,
    enabled: Boolean,
    onSwipe: (Boolean) -> Unit,
): Modifier {
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    return pointerInput(enabled) {
        if (!enabled) return@pointerInput
        var dragged = 0f
        val settleBack = { scope.launch { offset.animateTo(0f, QuizMotion.bouncy(reduceMotion)) } }
        detectHorizontalDragGestures(
            onDragStart = { dragged = 0f },
            onDragEnd = {
                val decision = swipeDecision(dragged, size.width.toFloat())
                if (decision == null) settleBack() else currentOnSwipe(decision)
            },
            onDragCancel = { settleBack() },
        ) { change, amount ->
            change.consume()
            dragged += amount
            val target = dragged
            scope.launch { offset.snapTo(target) }
        }
    }
}

@Composable
private fun BoxScope.CardBehind() {
    Surface(
        modifier =
            Modifier.matchParentSize().graphicsLayer {
                scaleX = SwipeSpec.BACK_SCALE
                scaleY = SwipeSpec.BACK_SCALE
                translationY = 26.dp.toPx()
            },
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {}
}

@Composable
private fun StatementFace(
    text: String,
    sourceUrl: String?,
    resultBorder: Color?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().heightIn(min = 320.dp),
        shape = RoundedCornerShape(28.dp),
        color = raisedSurface(),
        border = resultBorder?.let { BorderStroke(4.dp, it) },
        shadowElevation = 10.dp,
    ) {
        Column(
            Modifier.padding(start = 26.dp, end = 26.dp, top = 84.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            val host = sourceUrl?.let(::urlHost)
            if (host != null) {
                Text(
                    text = stringResource(Res.string.quiz_source, host),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Fades in as the card leans its way. Decorative: the answer is announced by the feedback sheet. */
@Composable
private fun BoxScope.SwipeStamp(
    isTrue: Boolean,
    strength: () -> Float,
) {
    val color = if (isTrue) QuizSuccess else MaterialTheme.colorScheme.error
    Text(
        text = stringResource(if (isTrue) Res.string.quiz_stamp_true else Res.string.quiz_stamp_false),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Black,
        color = color,
        modifier =
            Modifier
                .align(if (isTrue) Alignment.TopEnd else Alignment.TopStart)
                .padding(24.dp)
                .graphicsLayer { alpha = strength().coerceIn(0f, 1f) }
                .rotate(if (isTrue) SwipeSpec.STAMP_DEGREES else -SwipeSpec.STAMP_DEGREES)
                .border(4.dp, color, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .clearAndSetSemantics {},
    )
}
