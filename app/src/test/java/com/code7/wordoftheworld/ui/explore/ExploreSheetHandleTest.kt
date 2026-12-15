package com.code7.wordoftheworld.ui.explore

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.screenshots.setScreenshotContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Task 1291: the bottom panel on an upright iPad closes from its handle, by a drag down or by a screen reader. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w834dp-h1194dp-mdpi")
class ExploreSheetHandleTest {
    @get:Rule
    val rule = createComposeRule()

    private var closed = 0

    private fun showPanel() {
        rule.setScreenshotContent {
            ExploreDetailPane(
                pane = ExplorePane.BottomSheet,
                selectedWordId = "komorebi-jpn",
                onClearSelection = { closed++ },
                onPlayQuiz = { _, _ -> },
            ) {
                Box(Modifier.fillMaxSize())
            }
        }
    }

    private fun dragHandle(byDp: Int) {
        rule.onNodeWithTag(HANDLE).performTouchInput {
            swipe(start = center, end = center + Offset(0f, byDp.dp.toPx()), durationMillis = SWIPE_MS)
        }
        rule.waitForIdle()
    }

    @Test
    fun draggingDownPastTheCloseDistanceClosesThePanel() {
        showPanel()
        dragHandle(DRAG_DP)
        assertEquals(1, closed)
    }

    @Test
    fun aShortDragKeepsThePanelOpen() {
        showPanel()
        dragHandle(SHORT_DRAG_DP)
        assertEquals(0, closed)
    }

    @Test
    fun draggingUpKeepsThePanelOpen() {
        showPanel()
        dragHandle(-DRAG_DP)
        assertEquals(0, closed)
    }

    @Test
    fun aScreenReaderLandsOnTheHandleAndCanCloseThePanel() {
        showPanel()
        val node = rule.onNodeWithTag(HANDLE).fetchSemanticsNode()
        assertTrue("one focusable element", node.config.isMergingSemanticsOfDescendants)
        assertEquals(listOf("Drag handle"), node.config[SemanticsProperties.ContentDescription])
        val close = node.config[SemanticsActions.CustomActions].single { it.label == "Close word" }
        rule.runOnIdle { close.action() }
        assertEquals(1, closed)
    }

    private companion object {
        const val HANDLE = "explore-sheet-handle"
        const val DRAG_DP = 100
        const val SHORT_DRAG_DP = 30
        const val SWIPE_MS = 300L
    }
}
