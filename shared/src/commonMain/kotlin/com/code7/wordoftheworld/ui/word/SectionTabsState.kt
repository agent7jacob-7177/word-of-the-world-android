package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.feedback.TouchFeedback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private object TabRules {
    /** A section counts as "in view" once its top passes this fraction of the viewport below the tabs. */
    const val ACTIVE_LINE_FRACTION = 0.25f

    /** The hero and the tabs come before the first section. */
    const val ITEMS_BEFORE_SECTIONS = 2
}

/** Which section is highlighted, and how tapping a tab scrolls to its section. */
@Stable
internal class SectionTabsState(
    val listState: LazyListState,
    private val scope: CoroutineScope,
    /** Number of list items before the first section. */
    private val firstSectionIndex: Int,
    val topInsetPx: Int,
    var reduceMotion: Boolean,
    var feedback: TouchFeedback = TouchFeedback.None,
) {
    /** True from the start of a drag until its fling has stopped: scrolling that is the user's own. */
    var userScrolling = false
    var tabsHeightPx by mutableIntStateOf(0)

    /** The tapped tab stays highlighted until the user scrolls, even if its section cannot reach the top. */
    var tapped by mutableStateOf<WordSection?>(null)

    private val inView by derivedStateOf {
        sectionInView(
            info = listState.layoutInfo,
            pinnedHeight = tabsHeightPx + topInsetPx,
            atEnd = !listState.canScrollForward && listState.canScrollBackward,
        )
    }

    val inViewSection: WordSection get() = inView

    val selected: WordSection get() = tapped ?: inView

    fun select(section: WordSection) {
        if (section != selected) feedback.play(FeedbackEvent.SELECT)
        tapped = section
        val index = firstSectionIndex + section.ordinal
        val offset = -(tabsHeightPx + topInsetPx)
        scope.launch {
            if (reduceMotion) {
                listState.scrollToItem(index, offset)
            } else {
                listState.animateScrollToItem(index, offset)
            }
        }
    }
}

internal fun sectionInView(
    info: LazyListLayoutInfo,
    pinnedHeight: Int,
    atEnd: Boolean,
): WordSection {
    if (atEnd) return WordSection.SOURCES
    val line = pinnedHeight + (info.viewportEndOffset * TabRules.ACTIVE_LINE_FRACTION).roundToInt()
    val keys = WordSection.entries.associateBy { it.key }
    return info.visibleItemsInfo
        .filter { it.offset <= line }
        .mapNotNull { keys[it.key] }
        .maxOrNull() ?: WordSection.ORIGIN
}

@Composable
internal fun rememberSectionTabsState(
    listState: LazyListState,
    layout: WordPageLayout,
    wordId: String,
    sectionEvent: (WordSection) -> FeedbackEvent = { FeedbackEvent.TICK },
): SectionTabsState {
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()
    val topInsetPx = with(LocalDensity.current) { layout.topInset.roundToPx() }
    val headerItems = if (layout.header == null) 0 else 1
    val firstSectionIndex = headerItems + TabRules.ITEMS_BEFORE_SECTIONS
    val state =
        remember(listState, wordId, topInsetPx, firstSectionIndex) {
            SectionTabsState(listState, scope, firstSectionIndex, topInsetPx, reduceMotion)
        }
    state.reduceMotion = reduceMotion
    state.feedback = LocalTouchFeedback.current
    val currentSectionEvent by rememberUpdatedState(sectionEvent)
    LaunchedEffect(state) {
        // The first section, and one found after a rotation or a restored position, is not the user's doing.
        var last: WordSection? = null
        snapshotFlow { state.inViewSection }.distinctUntilChanged().collect { section ->
            if (last != null && state.userScrolling && state.tapped == null) {
                state.feedback.play(currentSectionEvent(section))
            }
            last = section
        }
    }
    LaunchedEffect(state) {
        var moved = false
        snapshotFlow { listState.isScrollInProgress }.collect {
            if (it) {
                moved = true
            } else if (moved) {
                state.userScrolling = false
            }
        }
    }
    LaunchedEffect(state) {
        listState.interactionSource.interactions.collect {
            if (it is DragInteraction.Start) {
                state.tapped = null
                state.userScrolling = true
            }
        }
    }
    return state
}

/**
 * The tabs as a sticky header. On a page drawn under the status bar they stop below it, and the strip
 * behind the status bar is filled with [background].
 */
@Composable
internal fun PinnedTabs(
    state: SectionTabsState,
    background: Color,
    modifier: Modifier = Modifier,
) {
    val inset = state.topInsetPx

    fun push(): Float {
        val item =
            state.listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.key == WordPageKeys.TABS }
        return if (item == null) 0f else (inset - item.offset).coerceIn(0, inset).toFloat()
    }
    Box(
        modifier
            .fillMaxWidth()
            .onSizeChanged { state.tabsHeightPx = it.height }
            .graphicsLayer { translationY = push() }
            .drawBehind {
                if (push() > 0f) {
                    drawRect(background, Offset(0f, -inset.toFloat()), Size(size.width, inset.toFloat()))
                }
                drawRect(background)
            }.padding(vertical = 2.dp),
    ) {
        SectionTabs(state.selected, state::select)
    }
}
