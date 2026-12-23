package com.code7.wordoftheworld.ui.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.feedback.RecordingTouchFeedback
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Settings > Sound and touch: the two switches, their stored state and the SELECT of switching on. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class SettingsSoundAndTouchTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val viewModelStore = ViewModelStore()
    private val feedback = RecordingTouchFeedback()
    private lateinit var container: AppContainer

    @After
    fun tearDown() {
        viewModelStore.clear()
    }

    private fun show() {
        container = AppContainer(RuntimeEnvironment.getApplication())
        // The DataStore outlives a test in this process: start every test from the defaults.
        runBlocking {
            container.settingsRepository.setSoundsOn(true)
            container.settingsRepository.setVibrationOn(true)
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
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings-sounds-toggle"))
    }

    private fun stored(
        read: () -> kotlinx.coroutines.flow.Flow<Boolean>,
        expected: Boolean,
    ) {
        runBlocking { withTimeout(STORE_TIMEOUT_MS) { read().first { it == expected } } }
    }

    @Test
    fun theSectionHasTwoSwitchesOnAtFirstAndOpeningPlaysNothing() {
        show()
        composeRule.onNodeWithText("Sound and touch", ignoreCase = true).assertExists()
        composeRule.onNodeWithText("Soft sounds as you scroll, play and collect").assertExists()
        composeRule.onNodeWithText("Light taps with each step").assertExists()
        composeRule.onNodeWithTag("settings-sounds-toggle").assertIsOn()
        composeRule.onNodeWithTag("settings-vibration-toggle").assertIsOn()
        composeRule.waitForIdle()
        assertEquals(emptyList<FeedbackEvent>(), feedback.played)
    }

    @Test
    fun eachSwitchIsA48DpTargetWithTheSwitchRole() {
        show()
        listOf("settings-sounds-toggle", "settings-vibration-toggle").forEach { tag ->
            composeRule.onNodeWithTag(tag).assertHeightIsAtLeast(48.dp)
            val role =
                composeRule
                    .onNodeWithTag(tag)
                    .fetchSemanticsNode()
                    .config[SemanticsProperties.Role]
            assertEquals(tag, Role.Switch, role)
        }
    }

    @Test
    fun switchingSoundsOffPlaysNothingAndIsStored() {
        show()
        composeRule.onNodeWithTag("settings-sounds-toggle").performClick()
        stored({ container.settingsRepository.soundsOn }, false)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings-sounds-toggle").assertIsOff()
        assertEquals(emptyList<FeedbackEvent>(), feedback.played)
        stored({ container.settingsRepository.vibrationOn }, true)
    }

    @Test
    fun switchingSoundsBackOnPlaysSelectOnceAndIsStored() {
        show()
        composeRule.onNodeWithTag("settings-sounds-toggle").performClick()
        stored({ container.settingsRepository.soundsOn }, false)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings-sounds-toggle").assertIsOff()
        assertEquals(emptyList<FeedbackEvent>(), feedback.played)
        composeRule.onNodeWithTag("settings-sounds-toggle").performClick()
        stored({ container.settingsRepository.soundsOn }, true)
        composeRule.waitForIdle()
        assertEquals(listOf(FeedbackEvent.SELECT), feedback.played)
    }

    @Test
    fun theVibrationSwitchOffIsSilentAndOnPlaysSelect() {
        show()
        composeRule.onNodeWithTag("settings-vibration-toggle").performClick()
        stored({ container.settingsRepository.vibrationOn }, false)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings-vibration-toggle").assertIsOff()
        assertEquals(emptyList<FeedbackEvent>(), feedback.played)
        composeRule.onNodeWithTag("settings-vibration-toggle").performClick()
        stored({ container.settingsRepository.vibrationOn }, true)
        composeRule.waitForIdle()
        assertEquals(listOf(FeedbackEvent.SELECT), feedback.played)
        stored({ container.settingsRepository.soundsOn }, true)
    }

    private companion object {
        const val STORE_TIMEOUT_MS = 5_000L
    }
}
