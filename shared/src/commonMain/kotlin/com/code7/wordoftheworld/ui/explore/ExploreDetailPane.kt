package com.code7.wordoftheworld.ui.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.platform.PlatformBackHandler
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.explore_close_word
import com.code7.wordoftheworld.resources.explore_pane_empty
import com.code7.wordoftheworld.resources.explore_sheet_handle
import com.code7.wordoftheworld.ui.detail.DetailScreen
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.word.LocalSharedTransitionScope
import com.code7.wordoftheworld.ui.word.LocalWordTransitionVisibilityScope

private object PaneStyle {
    val sideWidth = 440.dp
    val cornerRadius = 28.dp
    val tonalElevation = 3.dp
    val shadowElevation = 8.dp
    val emptyPadding = 24.dp
    val handleTopPadding = 8.dp
    val handleWidth = 32.dp
    val handleHeight = 4.dp
    val dragZoneHeight = 24.dp
    val closeDragDistance = 56.dp
    const val HANDLE_ALPHA = 0.4f
    const val BOTTOM_HEIGHT_FRACTION = 0.5f
}

/**
 * Wraps [explore] with a side panel ([ExplorePane.SidePanel]) or a non-modal bottom sheet
 * ([ExplorePane.BottomSheet]) showing [selectedWordId]. On [ExplorePane.Navigate], renders [explore] alone.
 */
@Composable
fun ExploreDetailPane(
    pane: ExplorePane,
    selectedWordId: String?,
    onClearSelection: () -> Unit,
    onPlayQuiz: (String, QuizMode) -> Unit,
    explore: @Composable () -> Unit,
) {
    if (pane != ExplorePane.Navigate && selectedWordId != null) {
        PlatformBackHandler(onBack = onClearSelection)
    }

    when (pane) {
        ExplorePane.Navigate -> explore()
        ExplorePane.SidePanel -> SideDetailLayout(selectedWordId, onClearSelection, onPlayQuiz, explore)
        ExplorePane.BottomSheet -> BottomDetailLayout(selectedWordId, onClearSelection, onPlayQuiz, explore)
    }
}

@Composable
private fun SideDetailLayout(
    selectedWordId: String?,
    onClearSelection: () -> Unit,
    onPlayQuiz: (String, QuizMode) -> Unit,
    explore: @Composable () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            explore()
        }
        VerticalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        Box(modifier = Modifier.width(PaneStyle.sideWidth).fillMaxHeight()) {
            if (selectedWordId != null) {
                PaneWordDetail(selectedWordId, onClearSelection, onPlayQuiz)
            } else {
                EmptyPaneHint()
            }
        }
    }
}

@Composable
private fun BottomDetailLayout(
    selectedWordId: String?,
    onClearSelection: () -> Unit,
    onPlayQuiz: (String, QuizMode) -> Unit,
    explore: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        explore()
        if (selectedWordId != null) {
            Surface(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(PaneStyle.BOTTOM_HEIGHT_FRACTION)
                        .pointerInput(Unit) { detectTapGestures {} },
                shape = RoundedCornerShape(topStart = PaneStyle.cornerRadius, topEnd = PaneStyle.cornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = PaneStyle.tonalElevation,
                shadowElevation = PaneStyle.shadowElevation,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    SheetDragHandle(onClose = onClearSelection)
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        PaneWordDetail(selectedWordId, onClearSelection, onPlayQuiz)
                    }
                }
            }
        }
    }
}

/**
 * The bottom panel's handle (task 1291): dragging it down [PaneStyle.closeDragDistance] closes the panel like back
 * does. Screen readers land on it as one element, "Drag handle", with a "Close word" action.
 */
@Composable
private fun SheetDragHandle(onClose: () -> Unit) {
    var dragged by remember { mutableFloatStateOf(0f) }
    val closePx = with(LocalDensity.current) { PaneStyle.closeDragDistance.toPx() }
    val handleLabel = stringResource(Res.string.explore_sheet_handle)
    val closeLabel = stringResource(Res.string.explore_close_word)

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(PaneStyle.dragZoneHeight)
                .testTag("explore-sheet-handle")
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta -> dragged += delta },
                    onDragStarted = { dragged = 0f },
                    onDragStopped = {
                        if (shouldCloseSheet(dragged, closePx)) onClose()
                        dragged = 0f
                    },
                ).semantics(mergeDescendants = true) {
                    contentDescription = handleLabel
                    customActions =
                        listOf(
                            CustomAccessibilityAction(closeLabel) {
                                onClose()
                                true
                            },
                        )
                },
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier =
                Modifier
                    .padding(top = PaneStyle.handleTopPadding)
                    .size(PaneStyle.handleWidth, PaneStyle.handleHeight)
                    .background(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = PaneStyle.HANDLE_ALPHA),
                        shape = RoundedCornerShape(percent = 50),
                    ),
        )
    }
}

internal fun shouldCloseSheet(
    draggedDownPx: Float,
    closeDistancePx: Float,
): Boolean = draggedDownPx >= closeDistancePx

@Composable
private fun PaneWordDetail(
    wordId: String,
    onBack: () -> Unit,
    onPlayQuiz: (String, QuizMode) -> Unit,
) {
    key(wordId) {
        // DetailScreen inside the panel lives outside a NavHost destination; clear any outer transition scopes.
        CompositionLocalProvider(
            LocalSharedTransitionScope provides null,
            LocalWordTransitionVisibilityScope provides null,
        ) {
            DetailScreen(
                wordId = wordId,
                onBack = onBack,
                topInset = 0.dp,
                onPlayQuiz = onPlayQuiz,
            )
        }
    }
}

@Composable
private fun EmptyPaneHint() {
    Box(
        modifier = Modifier.fillMaxSize().padding(PaneStyle.emptyPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.explore_pane_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
