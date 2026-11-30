package com.code7.wordoftheworld.screenshots

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.speech.Pronouncer
import com.code7.wordoftheworld.ui.map.WorldMap
import com.code7.wordoftheworld.ui.settings.SettingsScreen
import com.code7.wordoftheworld.ui.settings.SettingsViewModel
import com.code7.wordoftheworld.ui.settings.settingsViewModelFactory
import com.code7.wordoftheworld.ui.today.TodayScreen
import com.code7.wordoftheworld.ui.today.TodayViewModel
import com.code7.wordoftheworld.ui.word.WordPageKeys
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

private const val PHONE = "w411dp-h891dp-xxhdpi"
private const val TABLET = "w1280dp-h800dp-xhdpi"

/** A speech engine that has finished initialising, so the pronounce button is shown. */
private class ReadyPronouncer : Pronouncer {
    override val ready = MutableStateFlow(true)

    override fun isAvailable(iso6393: String): Boolean = true

    override fun speak(
        text: String,
        iso6393: String,
    ) = Unit

    override fun shutdown() = Unit
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = PHONE)
class ScreensScreenshotTest {
    // Declared first so the folder outlives the composition that reads from it.
    @get:Rule(order = 0)
    val tmp = TemporaryFolder()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private val viewModelStore = ViewModelStore()

    @After
    fun tearDown() {
        viewModelStore.clear()
    }

    @Test
    fun todayPhone() = today("today_phone")

    @Test
    @Config(qualifiers = TABLET)
    fun todayTablet() = today("today_tablet")

    @Test
    fun settings() {
        val file = File(tmp.root, "settings.preferences_pb")
        val repository = SettingsRepository(PreferenceDataStoreFactory.create(produceFile = { file }))
        val viewModel =
            ViewModelProvider.create(
                viewModelStore,
                settingsViewModelFactory(repository),
            )[SettingsViewModel::class]
        composeRule.setScreenshotContent {
            SettingsScreen(viewModel = viewModel)
        }
        composeRule.capture("settings_phone")
    }

    @Test
    fun worldMapHighlight() {
        composeRule.setScreenshotContent {
            // The Maldives have no outline in the map data, so they are shown as a pin.
            WorldMap(
                highlight = setOf("JP", "BR", "EG"),
                pins = listOf(3.2 to 73.2),
                modifier = Modifier.padding(16.dp),
            )
        }
        composeRule.waitForMap("Japan")
        composeRule.capture("world_map_highlight")
    }

    @Test
    fun todayDark() = today("today_dark", darkTheme = true)

    @Test
    fun todayMap() {
        showToday()
        composeRule.onNodeWithContentDescription("Map section").performClick()
        composeRule.waitForMap("Japan")
        composeRule.capture("today_map")
    }

    @Test
    fun todayFactsWithQuizBanner() = todayEnd("today_facts")

    @Test
    fun todayFactsDark() = todayEnd("today_facts_dark", darkTheme = true)

    @Test
    fun todayQuizDone() = todayEnd("today_quiz_done", dailyDone = true)

    private fun todayEnd(
        name: String,
        darkTheme: Boolean = false,
        dailyDone: Boolean = false,
    ) {
        showToday(darkTheme, dailyDone)
        composeRule.onNodeWithContentDescription("Facts section").performClick()
        composeRule.waitForIdle()
        if (dailyDone) {
            composeRule.onNodeWithTag(WordPageKeys.PAGE_TAG).performScrollToNode(hasText("Quiz done", substring = true))
        }
        composeRule.capture(name)
    }

    private fun today(
        name: String,
        darkTheme: Boolean = false,
    ) {
        showToday(darkTheme)
        composeRule.capture(name)
    }

    private fun showToday(
        darkTheme: Boolean = false,
        dailyDone: Boolean = false,
    ) {
        // A fixed date keeps the goldens stable.
        val state =
            TodayViewModel.TodayUiState.Ready(
                word = fixtureWord("komorebi-jpn"),
                isFavorite = false,
                date = LocalDate.of(2027, 2, 3),
                wordNumber = 34,
            )
        composeRule.setScreenshotContent(darkTheme) {
            TodayScreen(
                uiState = state,
                pronouncer = ReadyPronouncer(),
                progress = Progress(xp = 320, streak = 6),
                dailyDone = dailyDone,
            )
        }
    }
}
