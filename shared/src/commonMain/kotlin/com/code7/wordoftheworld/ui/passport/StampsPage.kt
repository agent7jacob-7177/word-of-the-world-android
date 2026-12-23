package com.code7.wordoftheworld.ui.passport

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.passport_empty
import com.code7.wordoftheworld.resources.passport_empty_title
import com.code7.wordoftheworld.ui.components.SectionCard
import com.code7.wordoftheworld.ui.components.staggeredEntrance
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.res.stringResource
import kotlinx.coroutines.delay

private object Stamps {
    const val MAX_LOCKED = 2

    /** An empty passport shows more slots to fill. */
    const val EMPTY_LOCKED = 6

    /** Entrances run only while the page opens; tiles scrolled into view later are simply there. */
    const val INTRO_MS = 1_500L
}

/** Map of the stamped countries above the grid of stamps, newest first. */
@Composable
internal fun StampsPage(
    state: PassportUiState.Ready,
    onOpenWord: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** Word id of the newest stamp whose arrival was already felt. */
    stampFelt: String? = null,
    /** Called with the newest stamp's word id once its arrival is felt. */
    onStampFelt: (String) -> Unit = {},
) {
    val feedback = LocalTouchFeedback.current
    val newest = state.stamps.firstOrNull()?.wordId
    var settledFor by remember { mutableStateOf<String?>(null) }
    val currentFelt by rememberUpdatedState(stampFelt)
    val currentOnFelt by rememberUpdatedState(onStampFelt)
    // Read when the pop starts: a stamp felt once (also before a rotation or a restart) stays silent.
    val feelArrival: (String) -> Unit = { id ->
        if (id != currentFelt) {
            feedback.play(FeedbackEvent.STAMP)
            currentOnFelt(id)
        }
    }
    LaunchedEffect(newest) {
        delay(Stamps.INTRO_MS)
        settledFor = newest
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(104.dp),
        modifier = modifier.fillMaxSize().testTag(StampsPageKeys.GRID_TAG),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "map", span = { GridItemSpan(maxLineSpan) }) {
            PassportMap(state.stamps, Modifier.staggeredEntrance(1))
        }
        if (state.stamps.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) { EmptyStamps(Modifier.staggeredEntrance(2)) }
            lockedTiles(minOf(Stamps.EMPTY_LOCKED, state.remaining))
        } else {
            stampTiles(state, animate = settledFor != newest, onOpenWord, feelArrival)
        }
    }
}

private fun LazyGridScope.stampTiles(
    state: PassportUiState.Ready,
    animate: Boolean,
    onOpenWord: (String) -> Unit,
    onPop: (String) -> Unit,
) {
    itemsIndexed(state.stamps, key = { _, stamp -> stamp.wordId }) { index, stamp ->
        val animated = remember { animate }
        val entrance =
            when {
                !animated -> Modifier
                index == 0 -> Modifier.stampPop { onPop(stamp.wordId) }
                else -> Modifier.staggeredEntrance(index)
            }
        StampTile(stamp, index, onOpenWord, entrance.testTag("passport-stamp-$index"))
    }
    lockedTiles(minOf(Stamps.MAX_LOCKED, state.remaining))
}

private fun LazyGridScope.lockedTiles(count: Int) {
    items(count, key = { "locked-$it" }) { LockedTile() }
}

@Composable
private fun EmptyStamps(modifier: Modifier = Modifier) {
    SectionCard(
        title = stringResource(Res.string.passport_empty_title),
        icon = Icons.Default.Public,
        modifier = modifier,
    ) {
        Text(
            stringResource(Res.string.passport_empty),
            Modifier.padding(bottom = 4.dp),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
