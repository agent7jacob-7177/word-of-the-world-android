package com.code7.wordoftheworld.ui.explore

import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class ExploreMapTest {
    @get:Rule
    val compose = createComposeRule()

    private val clicked = mutableListOf<String>()

    private val clusters =
        listOf(
            cluster("IN", "India", at = 21.0 to 78.0, unlocked = 5, total = 30),
            cluster("JP", "Japan", at = 36.2 to 138.3, unlocked = 1, total = 9),
            cluster("PT", "Portugal", at = 39.5 to -8.0, unlocked = 0, total = 2),
            cluster("BR", "Brazil", at = -10.0 to -52.0, unlocked = 0, total = 4),
        )

    @After
    fun resetMotion() {
        setAnimatorScale(1f)
    }

    private fun show(todayIso: String? = "IN") {
        compose.setContent {
            WordOfTheWorldTheme(dynamicColor = false) {
                ExploreMap(
                    clusters = clusters,
                    todayIso = todayIso,
                    unlockedCount = 6,
                    totalCount = 45,
                    onClusterClick = { clicked += it.iso },
                )
            }
        }
    }

    @Test
    fun each_country_is_its_own_talkback_node() {
        show()

        compose.onNodeWithContentDescription("India, 5 of 30 unlocked, today's word").assertExists()
        compose.onNodeWithContentDescription("Japan, 1 of 9 unlocked").assertExists()
        compose.onNodeWithContentDescription("Portugal, 0 of 2 unlocked").assertExists()
    }

    @Test
    fun without_today_india_reads_plainly() {
        show(todayIso = null)

        compose.onNodeWithContentDescription("India, 5 of 30 unlocked").assertExists()
    }

    @Test
    fun the_talkback_action_opens_that_country() {
        show()

        compose
            .onNodeWithContentDescription("Portugal, 0 of 2 unlocked")
            .performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf("PT"), clicked)
    }

    @Test
    fun the_legend_counts_unlocked_and_locked_words() {
        show()

        compose.onNodeWithText("All 45 words").assertIsDisplayed()
        compose.onNodeWithText("6 unlocked").assertIsDisplayed()
        compose.onNodeWithText("39 locked").assertIsDisplayed()
    }

    @Test
    fun it_opens_with_today_in_view() {
        show()

        compose.onNodeWithContentDescription("India, 5 of 30 unlocked, today's word").assertIsDisplayed()
    }

    @Test
    fun a_tap_near_a_pin_opens_it_and_a_tap_on_open_sea_does_nothing() {
        show()
        val india = compose.onNodeWithContentDescription("India, 5 of 30 unlocked, today's word")

        // 10dp beside the pin is still inside the 24dp hit radius.
        india.performTouchInput { click(center + Offset(10.dp.toPx(), 0f)) }
        assertEquals(listOf("IN"), clicked)

        // 60dp below India is the Indian Ocean, with no pin in reach.
        india.performTouchInput { click(center + Offset(0f, 60.dp.toPx())) }
        assertEquals(listOf("IN"), clicked)
    }

    @Test
    fun dragging_moves_the_pins() {
        show()
        val japan = compose.onNodeWithContentDescription("Japan, 1 of 9 unlocked")
        val before = japan.fetchSemanticsNode().boundsInRoot.left

        compose.onNodeWithContentDescription("India, 5 of 30 unlocked, today's word").performTouchInput {
            swipe(center, center - Offset(DRAG_DP.dp.toPx(), 0f), durationMillis = 300)
        }
        compose.waitForIdle()

        val after = japan.fetchSemanticsNode().boundsInRoot.left
        assertNotEquals(before, after)
        assertTrue("dragging left moves the map left", after < before)
        assertTrue(clicked.isEmpty())
    }

    @Test
    fun reduced_motion_draws_the_pins_on_the_first_frame() {
        setAnimatorScale(0f)
        compose.mainClock.autoAdvance = false
        show()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()

        // Centred and ready without waiting for an entrance; the explore_first_day golden shows the still pins.
        compose.onNodeWithContentDescription("India, 5 of 30 unlocked, today's word").assertIsDisplayed()
    }

    private companion object {
        const val DRAG_DP = 60
    }

    private fun setAnimatorScale(scale: Float) {
        Settings.Global.putFloat(
            ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            scale,
        )
    }

    private fun cluster(
        iso: String,
        name: String,
        at: Pair<Double, Double>,
        unlocked: Int,
        total: Int,
    ) = CountryCluster(
        iso = iso,
        name = name,
        lat = at.first,
        lon = at.second,
        continent = Continent.ASIA,
        totalWords = total,
        unlockedWords = unlocked,
        unlocked = unlocked == total,
    )
}
