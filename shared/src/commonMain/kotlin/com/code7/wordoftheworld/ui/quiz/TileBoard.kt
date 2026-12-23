package com.code7.wordoftheworld.ui.quiz

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.domain.quiz.WordPiece
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.quiz_slot_empty_description
import com.code7.wordoftheworld.resources.quiz_slot_filled_description
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.feedback.TouchFeedback
import com.code7.wordoftheworld.ui.res.stringResource

private object TileBoardSpec {
    const val MAX_COLUMNS = 3
    const val LINE_MS = 800
    const val DASH = 18f
}

internal val TileHeight = 112.dp

/**
 * Where the slots and the pool places are, relative to the board. Tiles live in one layer above both,
 * so that they can fly from one to the other.
 */
internal class BoardPlaces {
    private val board = mutableStateOf<LayoutCoordinates?>(null)
    val slots = mutableStateMapOf<Int, Rect>()
    val pool = mutableStateMapOf<Int, Rect>()

    fun boardPlaced(coordinates: LayoutCoordinates) {
        board.value = coordinates
    }

    fun boundsOf(coordinates: LayoutCoordinates): Rect? =
        board.value?.takeIf { it.isAttached }?.localBoundingBoxOf(coordinates, clipBounds = false)

    /** The slot under [point], if any. */
    fun slotAt(point: Offset): Int? = slots.entries.firstOrNull { it.value.contains(point) }?.key
}

private fun Modifier.reportPlace(
    places: BoardPlaces,
    target: MutableMap<Int, Rect>,
    key: Int,
): Modifier =
    onGloballyPositioned { coordinates ->
        places.boundsOf(coordinates)?.let { if (target[key] != it) target[key] = it }
    }

/** Slots on top (joined by the timeline line), the pool of loose tiles below. */
@Composable
internal fun TileBoard(
    pieces: List<WordPiece>,
    shuffled: List<Int>,
    slots: List<Int>,
    answered: AnswerState?,
    onSlotsChange: (List<Int>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val places = remember { BoardPlaces() }
    val columns = pieces.size.coerceIn(1, TileBoardSpec.MAX_COLUMNS)
    Box(modifier.fillMaxWidth().onGloballyPositioned(places::boardPlaced)) {
        Column {
            SlotRows(pieces.size, columns, slots, places)
            Spacer(Modifier.height(34.dp))
            PoolRows(shuffled, columns, places)
        }
        TileLayer(pieces, slots, answered, places, onSlotsChange)
        if (answered?.correct == true) Celebration()
    }
}

@Composable
private fun BoxScope.TileLayer(
    pieces: List<WordPiece>,
    slots: List<Int>,
    answered: AnswerState?,
    places: BoardPlaces,
    onSlotsChange: (List<Int>) -> Unit,
) {
    val feedback = LocalTouchFeedback.current
    pieces.forEachIndexed { index, piece ->
        val slot = slots.indexOf(index).takeIf { it >= 0 }
        val place = if (slot != null) places.slots[slot] else places.pool[index]
        if (place == null) return@forEachIndexed
        key(index) {
            PieceTile(
                piece = piece,
                state = TileState(slot, answered?.correct),
                place = place,
                onTap = {
                    // A placed tile goes back to the pool; a pool tile gets the first empty slot.
                    if (slot != null) feedback.play(FeedbackEvent.TILE_PICKED)
                    changeSlots(slots, tapTile(slots, index), feedback, onSlotsChange)
                },
                onDragStart = { feedback.play(FeedbackEvent.TILE_PICKED) },
                onDrop = { centre ->
                    val target = places.slotAt(centre)
                    changeSlots(slots, moveTile(slots, index, target), feedback, onSlotsChange)
                },
                modifier = Modifier.align(Alignment.TopStart).testTag("quiz-tile-$index"),
            )
        }
    }
}

/** Passes [changed] on and plays TILE_PLACED if a tile got a slot it did not have (by tap or drop). */
private fun changeSlots(
    before: List<Int>,
    changed: List<Int>,
    feedback: TouchFeedback,
    onSlotsChange: (List<Int>) -> Unit,
) {
    if (changed != before &&
        changed.indices.any { changed[it] != BoardSlots.EMPTY_SLOT && changed[it] != before[it] }
    ) {
        feedback.play(FeedbackEvent.TILE_PLACED)
    }
    onSlotsChange(changed)
}

@Composable
private fun SlotRows(
    count: Int,
    columns: Int,
    slots: List<Int>,
    places: BoardPlaces,
) {
    val complete = BoardSlots.EMPTY_SLOT !in slots
    val reduceMotion = rememberReduceMotion()
    val filled by animateFloatAsState(
        if (complete) 1f else 0f,
        QuizMotion.smooth(reduceMotion, TileBoardSpec.LINE_MS),
        label = "timelineFill",
    )
    val rows = (0 until count).chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEachIndexed { rowIndex, row ->
            Box {
                TimelineLine(
                    columns = columns,
                    used = row.size,
                    // Each row fills in turn.
                    fill = (filled * rows.size - rowIndex).coerceIn(0f, 1f),
                )
                TileRow(row, columns) { slot, cell ->
                    EmptySlotBox(
                        slot,
                        slots[slot] == BoardSlots.EMPTY_SLOT,
                        cell.reportPlace(places, places.slots, slot),
                    )
                }
            }
        }
    }
}

@Composable
private fun PoolRows(
    shuffled: List<Int>,
    columns: Int,
    places: BoardPlaces,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        shuffled.chunked(columns).forEach { row ->
            TileRow(row, columns) { piece, cell -> Box(cell.reportPlace(places, places.pool, piece)) }
        }
    }
}

/** Equal-width cells; short rows keep the same cell width. */
@Composable
private fun TileRow(
    items: List<Int>,
    columns: Int,
    cell: @Composable (Int, Modifier) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { cell(it, Modifier.weight(1f).height(TileHeight)) }
        repeat(columns - items.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun BoxScope.TimelineLine(
    columns: Int,
    used: Int,
    fill: Float,
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val lit = MaterialTheme.colorScheme.tertiary
    Canvas(Modifier.matchParentSize()) {
        val cell = size.width / columns
        val start = Offset(cell / 2, size.height / 2)
        val end = Offset(cell * used - cell / 2, size.height / 2)
        drawLine(track, start, end, strokeWidth = 4.dp.toPx())
        if (fill > 0f) drawLine(lit, start, start + (end - start) * fill, strokeWidth = 4.dp.toPx())
    }
}

@Composable
private fun EmptySlotBox(
    slot: Int,
    empty: Boolean,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.outline
    val description =
        stringResource(
            if (empty) Res.string.quiz_slot_empty_description else Res.string.quiz_slot_filled_description,
            slot + 1,
        )
    Box(
        modifier
            .testTag("quiz-slot-$slot")
            .semantics { contentDescription = description }
            .drawBehind {
                drawRoundRect(
                    color = color,
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style =
                        Stroke(
                            2.5.dp.toPx(),
                            pathEffect =
                                PathEffect.dashPathEffect(
                                    floatArrayOf(TileBoardSpec.DASH, TileBoardSpec.DASH),
                                ),
                        ),
                )
            }.padding(4.dp),
    )
}
