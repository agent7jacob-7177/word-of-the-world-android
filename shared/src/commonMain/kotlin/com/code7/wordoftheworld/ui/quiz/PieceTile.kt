package com.code7.wordoftheworld.ui.quiz

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.code7.wordoftheworld.domain.quiz.WordPiece
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.quiz_tile_placed_description
import com.code7.wordoftheworld.resources.quiz_tile_pool_description
import com.code7.wordoftheworld.ui.components.fitScale
import com.code7.wordoftheworld.ui.res.stringResource
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private object PieceTileSpec {
    const val FIT_CHARS = 10
    const val FORM_LINES = 3
}

/** [slot] the tile sits in (null while in the pool) and, once checked, whether the order was right. */
internal data class TileState(
    val slot: Int?,
    val correct: Boolean?,
)

/** A tile that springs to [place]. Tap it, or drag it and let go over a slot ([onDrop] gets its centre). */
@Composable
internal fun PieceTile(
    piece: WordPiece,
    state: TileState,
    place: Rect,
    onTap: () -> Unit,
    onDrop: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    onDragStart: () -> Unit = {},
) {
    val reduceMotion = rememberReduceMotion()
    val position = remember { Animatable(place.topLeft, Offset.VectorConverter) }
    var dragging by remember { mutableStateOf(false) }
    var drops by remember { mutableIntStateOf(0) }
    // Also runs after every drop, so a tile dropped nowhere springs back.
    LaunchedEffect(place.topLeft, drops, reduceMotion) {
        position.animateTo(place.topLeft, QuizMotion.bouncy(reduceMotion))
    }
    val enabled = state.correct == null
    val dragModifier =
        Modifier.tileDrag(
            position = position,
            enabled = enabled,
            onDragging = { dragging = it },
            onStart = onDragStart,
            onRelease = { moved ->
                if (moved) onDrop(position.value + Offset(place.width / 2, place.height / 2))
                drops++
            },
        )
    val density = LocalDensity.current
    TileFace(
        piece = piece,
        state = state,
        onTap = onTap,
        modifier =
            modifier
                .zIndex(if (dragging) 1f else 0f)
                .offset { IntOffset(position.value.x.roundToInt(), position.value.y.roundToInt()) }
                .size(with(density) { place.width.toDp() }, TileHeight)
                .then(dragModifier)
                .shakeWhen(state.correct == false),
    )
}

@Composable
private fun Modifier.tileDrag(
    position: Animatable<Offset, *>,
    enabled: Boolean,
    onDragging: (Boolean) -> Unit,
    onStart: () -> Unit,
    onRelease: (Boolean) -> Unit,
): Modifier {
    val start by rememberUpdatedState(onStart)
    val scope = rememberCoroutineScope()
    val release by rememberUpdatedState(onRelease)
    val setDragging by rememberUpdatedState(onDragging)
    return pointerInput(enabled) {
        if (!enabled) return@pointerInput
        var target = Offset.Zero

        fun end(moved: Boolean) {
            setDragging(false)
            // Queued behind the last snap, so the tile's final position is in place.
            scope.launch { release(moved) }
        }
        detectDragGestures(
            onDragStart = {
                target = position.value
                setDragging(true)
                start()
            },
            onDragEnd = { end(true) },
            onDragCancel = { end(false) },
        ) { change, amount ->
            change.consume()
            target += amount
            val next = target
            scope.launch { position.snapTo(next) }
        }
    }
}

@Composable
private fun TileFace(
    piece: WordPiece,
    state: TileState,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val description =
        if (state.slot == null) {
            stringResource(Res.string.quiz_tile_pool_description, piece.form, piece.origin)
        } else {
            stringResource(Res.string.quiz_tile_placed_description, piece.form, piece.language, state.slot + 1)
        }
    val border =
        when (state.correct) {
            true -> BorderStroke(2.dp, QuizSuccess)
            false -> BorderStroke(2.dp, colors.error)
            null -> BorderStroke(1.dp, colors.outlineVariant)
        }
    Surface(
        onClick = onTap,
        enabled = state.correct == null,
        modifier = modifier.semantics { contentDescription = description },
        shape = RoundedCornerShape(20.dp),
        color = if (state.slot == null) colors.surface else colors.tertiaryContainer,
        contentColor = if (state.slot == null) colors.onSurface else colors.onTertiaryContainer,
        border = border,
        shadowElevation = 4.dp,
    ) {
        Column(
            Modifier.padding(6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = piece.form,
                style = MaterialTheme.typography.titleMedium,
                fontSize =
                    MaterialTheme.typography.titleMedium.fontSize *
                        fitScale(
                            piece.form,
                            PieceTileSpec.FIT_CHARS,
                        ),
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = PieceTileSpec.FORM_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = piece.language,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
