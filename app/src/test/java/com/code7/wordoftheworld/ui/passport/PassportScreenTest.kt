package com.code7.wordoftheworld.ui.passport

import android.provider.Settings
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

private const val EMPTY = "Finish today's quiz to collect your first stamp"
private const val FAVORITES = "favourites list"
private const val KOMOREBI = "komorebi, Japan, stamped 8 Jan 2027"

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class PassportScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<String>()

    private fun show(state: PassportUiState) {
        compose.setContent {
            WordOfTheWorldTheme {
                PassportContent(state, onOpenWord = { opened += it }, favorites = { Text(FAVORITES) })
            }
        }
    }

    @Test
    fun header_shows_level_xp_streak_and_counts() {
        show(readyState())
        compose.onNodeWithText("7 stamps · 7 countries").assertIsDisplayed()
        compose.onNodeWithText("Level 4").assertIsDisplayed()
        compose.onNodeWithText("368 XP").assertIsDisplayed()
        compose.onNodeWithContentDescription("Streak in days: 7").assertIsDisplayed()
        compose.onNodeWithContentDescription("Progress to level 5").assertIsDisplayed()
    }

    @Test
    fun no_stamps_shows_the_empty_state() {
        show(readyState(stamps = emptyList(), xp = 0, streak = 0))
        compose.onNodeWithText(EMPTY).assertIsDisplayed()
        compose.onNodeWithText("0 stamps · 0 countries").assertIsDisplayed()
        compose.onNodeWithContentDescription("World map with no stamped countries yet").assertIsDisplayed()
        compose.onAllNodes(hasText("LOCKED")).assertCountEquals(6)
    }

    @Test
    fun tabs_switch_between_stamps_and_favorites() {
        show(readyState())
        compose.onNodeWithText("Stamps").assertIsSelected()
        compose.onNodeWithText(FAVORITES).assertIsNotDisplayed()

        compose.onNodeWithText("Favorites").performClick()

        compose.onNodeWithText("Favorites").assertIsSelected()
        compose.onNodeWithText(FAVORITES).assertIsDisplayed()
        compose.onNodeWithContentDescription(KOMOREBI).assertIsNotDisplayed()

        compose.onNodeWithText("Stamps").performClick()
        compose.onNodeWithContentDescription(KOMOREBI).assertIsDisplayed()
    }

    @Test
    fun tiles_show_word_and_country_and_open_the_word() {
        show(readyState())
        compose.onNode(hasText("komorebi") and hasText("Japan") and hasText("8 Jan 2027")).assertIsDisplayed()
        compose.onNode(hasText("sisu") and hasText("Finland")).assertIsDisplayed()

        compose.onNodeWithContentDescription(KOMOREBI).assertHasClickAction().performClick()

        assertEquals(listOf("komorebi"), opened)
    }

    @Test
    fun stamp_without_a_word_page_is_disabled() {
        show(readyState(stamps = listOf(StampFixtures.first().copy(canOpen = false))))
        compose.onNodeWithContentDescription(KOMOREBI).assertIsNotEnabled()
    }

    @Test
    fun every_stamp_can_be_reached_by_scrolling() {
        show(readyState())
        val last = hasContentDescription("kiasu, Singapore", substring = true)
        compose.onNodeWithTag(StampsPageKeys.GRID_TAG).performScrollToNode(last)
        compose.onNode(last).assertIsDisplayed()
    }

    @Test
    fun loading_shows_the_tabs_only() {
        show(PassportUiState.Loading)
        compose.onNodeWithText("Stamps").assertIsDisplayed()
        compose.onNodeWithText(EMPTY).assertDoesNotExist()
    }

    @Test
    fun reduced_motion_shows_the_end_state_on_the_first_frame() {
        Settings.Global.putFloat(
            ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
        compose.mainClock.autoAdvance = false
        show(readyState())
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithContentDescription(KOMOREBI).assertIsDisplayed()
        // The test clock is (almost) frozen, yet the newest country, which lights up last, is already lit.
        compose.waitUntil(MAP_TIMEOUT_MS) {
            compose.onAllNodes(mapNamingAllCountries).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Favorites").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Favorites").assertIsSelected()
    }

    private companion object {
        const val MAP_TIMEOUT_MS = 10_000L
        val mapNamingAllCountries =
            hasContentDescription("Map highlighting", substring = true) and
                hasContentDescription("Singapore", substring = true) and
                hasContentDescription("Japan", substring = true)
    }
}
