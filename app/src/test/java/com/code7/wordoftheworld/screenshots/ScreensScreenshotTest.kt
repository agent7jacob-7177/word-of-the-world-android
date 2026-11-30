package com.code7.wordoftheworld.screenshots

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.speech.Pronouncer
import com.code7.wordoftheworld.ui.map.WorldMap
import com.code7.wordoftheworld.ui.settings.SettingsScreen
import com.code7.wordoftheworld.ui.settings.SettingsViewModel
import com.code7.wordoftheworld.ui.settings.settingsViewModelFactory
import com.code7.wordoftheworld.ui.today.TodayScreen
import com.code7.wordoftheworld.ui.today.TodayViewModel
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
            SettingsScreen(onNavigateUp = {}, viewModel = viewModel)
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

    private fun today(name: String) {
        val state = TodayViewModel.TodayUiState.Ready(fixtureWord("komorebi-jpn"), isFavorite = false)
        composeRule.setScreenshotContent {
            TodayScreen(uiState = state, pronouncer = ReadyPronouncer())
        }
        composeRule.waitForMap("Japan")
        composeRule.capture(name)
    }
}
