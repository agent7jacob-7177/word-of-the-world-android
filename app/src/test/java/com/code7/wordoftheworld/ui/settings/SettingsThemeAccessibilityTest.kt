package com.code7.wordoftheworld.ui.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.data.settings.ThemeMode
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.feedback.RecordingTouchFeedback
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Settings > Theme: choosing a theme updates selection semantics for screen readers. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class SettingsThemeAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val viewModelStore = ViewModelStore()
    private val feedback = RecordingTouchFeedback()
    private lateinit var container: AppContainer

    @After
    fun tearDown() {
        viewModelStore.clear()
    }

    @Test
    fun choosingDarkSelectsDarkAndDeselectsOthers() {
        container = AppContainer(RuntimeEnvironment.getApplication())
        runBlocking {
            container.settingsRepository.setThemeMode(ThemeMode.SYSTEM)
        }
        val viewModel =
            ViewModelProvider.create(viewModelStore, settingsViewModelFactory(container))[SettingsViewModel::class]
        composeRule.setContent {
            WordOfTheWorldTheme {
                CompositionLocalProvider(LocalTouchFeedback provides feedback) {
                    SettingsScreen(viewModel = viewModel)
                }
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings-theme-dark"))
        composeRule.onNodeWithTag("settings-theme-dark").performClick()
        runBlocking {
            withTimeout(3_000L) {
                container.settingsRepository.themeMode.first { it == ThemeMode.DARK }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings-theme-dark").assertIsSelected()
        composeRule.onNodeWithTag("settings-theme-light").assertIsNotSelected()
        composeRule.onNodeWithTag("settings-theme-system").assertIsNotSelected()
    }
}
