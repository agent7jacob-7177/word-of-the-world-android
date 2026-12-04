package com.code7.wordoftheworld.ui.word

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.domain.Voice
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private object Copy {
    const val NO_VOICE = "No voice for Japanese on this phone."
    const val INSTALL = "Install a voice"
}

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class ListenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    private fun installTtsSettings() {
        val component = ComponentName("com.android.settings", "com.android.settings.TextToSpeechSettings")
        shadowOf(app.packageManager).apply {
            addActivityIfNotPresent(component)
            addIntentFilterForActivity(
                component,
                IntentFilter(VoiceSettings.ACTION).apply { addCategory(Intent.CATEGORY_DEFAULT) },
            )
        }
    }

    private fun setHero(
        voice: Voice,
        onPronounce: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                HeroCard(
                    word = SampleKomorebi,
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPronounce = onPronounce,
                    onShare = {},
                    voice = voice,
                )
            }
        }
    }

    @Test
    fun missingVoiceStillShowsTheButtonAndExplainsOnTap() {
        var pronounced = 0
        setHero(Voice.Missing) { pronounced++ }
        composeTestRule.onNodeWithText(Copy.NO_VOICE).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Pronounce").assertHasClickAction().performClick()
        composeTestRule.onNodeWithText(Copy.NO_VOICE).assertExists()
        assertEquals(0, pronounced)
        // No wave animation: nothing is being said.
        composeTestRule.onNodeWithTag(SoundWaveTags.IDLE, useUnmergedTree = true).assertExists()
    }

    @Test
    fun installActionOpensTextToSpeechSettings() {
        installTtsSettings()
        setHero(Voice.Missing)
        composeTestRule.onNodeWithContentDescription("Pronounce").performClick()
        composeTestRule.onNodeWithText(Copy.INSTALL).assertHasClickAction().performClick()
        val started = shadowOf(app).nextStartedActivity
        assertEquals(VoiceSettings.ACTION, started?.action)
    }

    @Test
    fun noInstallActionWhenNothingHandlesTheSettingsScreen() {
        setHero(Voice.Missing)
        composeTestRule.onNodeWithContentDescription("Pronounce").performClick()
        composeTestRule.onNodeWithText(Copy.NO_VOICE).assertExists()
        composeTestRule.onNodeWithText(Copy.INSTALL).assertDoesNotExist()
    }

    @Test
    fun aVoiceSpeaksInsteadOfShowingTheMessage() {
        var pronounced = 0
        setHero(Voice.Synthetic) { pronounced++ }
        composeTestRule.onNodeWithContentDescription("Pronounce").performClick()
        assertEquals(1, pronounced)
        composeTestRule.onNodeWithText(Copy.NO_VOICE).assertDoesNotExist()
    }

    @Test
    fun wordPageButtonExplainsTheMissingVoiceToo() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WordPageHero(
                    word = SampleKomorebi,
                    isFavorite = false,
                    isLearned = false,
                    actions = WordPageActions({}, {}, {}, {}, {}, Voice.Missing),
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Pronounce").performClick()
        composeTestRule.onNodeWithText(Copy.NO_VOICE).assertExists()
    }

    @Test
    fun launcherResolvesOnlyWhenSettingsExist() {
        assertNull(voiceSettingsLauncher(app))
        installTtsSettings()
        val launch = voiceSettingsLauncher(app)
        assertNotNull(launch)
        launch?.invoke()
        val started = shadowOf(app).nextStartedActivity
        assertEquals(VoiceSettings.ACTION, started?.action)
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, started!!.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
