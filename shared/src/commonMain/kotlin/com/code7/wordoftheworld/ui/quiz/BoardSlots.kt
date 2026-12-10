package com.code7.wordoftheworld.ui.quiz

internal object BoardSlots {
    /** Slot value for "no tile here". */
    const val EMPTY_SLOT = -1
}

/**
 * The slots of Build the word after [piece] is moved to slot [target]; a tile already there goes back to
 * the pool (or takes the moved tile's old slot). A null [target] returns [piece] to the pool.
 */
internal fun moveTile(
    slots: List<Int>,
    piece: Int,
    target: Int?,
): List<Int> {
    val from = slots.indexOf(piece)
    val result = slots.toMutableList()
    if (from >= 0) result[from] = BoardSlots.EMPTY_SLOT
    if (target != null && target in slots.indices) {
        if (from >= 0) result[from] = result[target]
        result[target] = piece
    }
    return result
}

/** What a tap does: a placed tile goes back to the pool, a pool tile fills the first empty slot. */
internal fun tapTile(
    slots: List<Int>,
    piece: Int,
): List<Int> {
    val target = if (piece in slots) null else slots.indexOf(BoardSlots.EMPTY_SLOT).takeIf { it >= 0 }
    return moveTile(slots, piece, target)
}
