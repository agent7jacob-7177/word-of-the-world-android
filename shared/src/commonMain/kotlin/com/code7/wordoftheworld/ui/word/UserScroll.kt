package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow

/** Whether [listState] is moved by the user: from the start of a drag until its fling has stopped. */
@Composable
internal fun rememberUserScrolling(listState: LazyListState): () -> Boolean {
    val scroll = remember(listState) { UserScroll() }
    LaunchedEffect(scroll) {
        var moved = false
        snapshotFlow { listState.isScrollInProgress }.collect { moving ->
            if (moving) {
                moved = true
            } else if (moved) {
                scroll.active = false
            }
        }
    }
    LaunchedEffect(scroll) {
        listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) scroll.active = true }
    }
    return remember(scroll) { { scroll.active } }
}

private class UserScroll {
    var active = false
}
