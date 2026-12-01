package com.code7.wordoftheworld.ui.quiz.results

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class QuizResultsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val clicks = mutableListOf<String>()

    private fun show(state: QuizResultsState) {
        compose.setContent {
            WordOfTheWorldTheme(dynamicColor = false) {
                QuizResultsScreen(
                    state = state,
                    onShareStamp = { clicks += "share" },
                    onOpenPassport = { clicks += "passport" },
                    onDone = { clicks += "done" },
                )
            }
        }
    }

    @Test
    fun `all correct shows the perfect headline`() {
        show(resultsState())

        compose.onNodeWithText("Perfect round!").assertIsDisplayed()
        compose.onNodeWithContentDescription("Score: 4 out of 4").assertIsDisplayed()
        compose.onNodeWithText("DAILY CHALLENGE COMPLETE").assertIsDisplayed()
        compose.onAllNodesWithText("4 of 4 correct").assertCountEquals(0)
    }

    @Test
    fun `some wrong shows how many were correct`() {
        show(resultsState(correct = 3))

        compose.onNodeWithText("3 of 4 correct").assertIsDisplayed()
        compose.onNodeWithContentDescription("Score: 3 out of 4").assertIsDisplayed()
        compose.onAllNodesWithText("Perfect round!").assertCountEquals(0)
    }

    @Test
    fun `no rounds is not a perfect round`() {
        show(resultsState(correct = 0).copy(total = 0))

        compose.onNodeWithText("0 of 0 correct").assertIsDisplayed()
    }

    @Test
    fun `chips show xp, streak and level`() {
        show(resultsState())

        compose.onNodeWithContentDescription("50 XP earned").assertIsDisplayed()
        compose.onNodeWithContentDescription("Streak in days: 6").assertIsDisplayed()
        compose.onNodeWithContentDescription("Level 3").assertIsDisplayed()
    }

    @Test
    fun `a new level is called out`() {
        show(resultsState(leveledUp = true))

        compose.onNodeWithContentDescription("Level up! You reached level 3").assertIsDisplayed()
    }

    @Test
    fun `an earned stamp is shown and can be shared`() {
        show(resultsState())

        compose.onNodeWithContentDescription(STAMP, substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Share stamp").assertIsDisplayed()
        compose.onAllNodesWithText(PRACTICE).assertCountEquals(0)
    }

    @Test
    fun `a replay shows the practice note and no stamp`() {
        show(resultsState(mode = QuizMode.REPLAY))

        compose.onNodeWithText("PRACTICE QUIZ COMPLETE").assertIsDisplayed()
        compose.onNodeWithText(PRACTICE).performScrollTo().assertIsDisplayed()
        assertNoStamp()
    }

    @Test
    fun `a daily quiz without a new stamp shows neither stamp nor practice note`() {
        show(resultsState(stamped = false))

        compose.onNodeWithText("This word is already in your passport").performScrollTo().assertIsDisplayed()
        compose.onAllNodesWithText(PRACTICE).assertCountEquals(0)
        assertNoStamp()
    }

    @Test
    fun `each button calls its own callback`() {
        show(resultsState())

        listOf("Share stamp", "See passport", "Done").forEach {
            compose.onNodeWithText(it).assertHeightIsAtLeast(48.dp).performClick()
        }

        compose.runOnIdle { assertEquals(listOf("share", "passport", "done"), clicks) }
    }

    @Test
    fun `replay buttons call their callbacks`() {
        show(resultsState(mode = QuizMode.REPLAY))

        compose.onNodeWithText("See passport").performClick()
        compose.onNodeWithText("Done").performClick()

        compose.runOnIdle { assertEquals(listOf("passport", "done"), clicks) }
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun `on a short screen the stamp scrolls into view and the buttons stay`() {
        show(resultsState())

        compose.onNodeWithText("Done").assertIsDisplayed()
        compose.onNodeWithContentDescription(STAMP, substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Done").assertIsDisplayed()
    }

    @Test
    fun `with animations off the first frame is the end state`() {
        Settings.Global.putFloat(
            ApplicationProvider.getApplicationContext<Context>().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
        compose.mainClock.autoAdvance = false
        show(resultsState())
        compose.mainClock.advanceTimeByFrame()
        val first = compose.onRoot().captureToImage().asAndroidBitmap()

        compose.mainClock.advanceTimeBy(ResultsTimeline.END_MS.toLong())
        val last = compose.onRoot().captureToImage().asAndroidBitmap()

        assertTrue(first.sameAs(last))
    }

    private fun assertNoStamp() {
        compose.onAllNodesWithContentDescription(STAMP, substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("Share stamp").assertCountEquals(0)
    }

    private companion object {
        const val STAMP = "New passport stamp: Japan, komorebi"
        const val PRACTICE = "Practice round — no stamp"
    }
}
