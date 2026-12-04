package com.code7.wordoftheworld.screenshots

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.Voice
import com.code7.wordoftheworld.ui.word.FactsSection
import com.code7.wordoftheworld.ui.word.HeroCard
import com.code7.wordoftheworld.ui.word.VoiceSettings
import com.code7.wordoftheworld.ui.word.WordContent
import com.code7.wordoftheworld.ui.word.WordPageActions
import com.code7.wordoftheworld.ui.word.WordPageHero
import com.code7.wordoftheworld.ui.word.WordPageLayout
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Tall enough for the lazy list to compose every section of a word.
private const val TALL = "w411dp-h2400dp-xhdpi"
private const val PHONE = "w411dp-h891dp-xxhdpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = PHONE)
class WordScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun heroCardLatinLight() = heroCard(fixtureWord("saudade-por"), "hero_latin_light")

    @Test
    fun heroCardLatinDark() = heroCard(fixtureWord("saudade-por"), "hero_latin_dark", darkTheme = true)

    @Test
    fun heroCardJapaneseLight() = heroCard(fixtureWord("komorebi-jpn"), "hero_japanese_light")

    @Test
    fun heroCardJapaneseDark() = heroCard(fixtureWord("komorebi-jpn"), "hero_japanese_dark", darkTheme = true)

    @Test
    @Config(qualifiers = "ar-$PHONE")
    fun heroCardArabicRtl() = heroCard(ArabicWord, "hero_arabic_rtl_light", direction = LayoutDirection.Rtl)

    @Test
    fun heroCardDevanagari() = heroCard(HindiWord, "hero_devanagari_light")

    @Test
    fun heroCardThai() = heroCard(ThaiWord, "hero_thai_light")

    @Test
    @Config(qualifiers = TALL)
    fun wordContentLatin() = wordContent(fixtureWord("saudade-por"), "Portugal", "word_latin")

    @Test
    @Config(qualifiers = TALL)
    fun wordContentJapanese() = wordContent(fixtureWord("komorebi-jpn"), "Japan", "word_japanese")

    @Test
    @Config(qualifiers = "ar-$TALL")
    fun wordContentArabicRtl() = wordContent(ArabicWord, "Egypt", "word_arabic_rtl", LayoutDirection.Rtl)

    @Test
    @Config(qualifiers = TALL)
    fun wordContentDevanagari() = wordContent(HindiWord, "India", "word_devanagari")

    @Test
    @Config(qualifiers = TALL)
    fun wordContentThai() = wordContent(ThaiWord, "Thailand", "word_thai")

    @Test
    fun wordPagePhone() {
        composeRule.setScreenshotContent { WordPage(fixtureWord("komorebi-jpn"), topInset = 28.dp) }
        composeRule.capture("word_phone")
    }

    @Test
    fun wordPageRecordingLight() = wordPageRecording("word_phone_recording_light", darkTheme = false)

    @Test
    fun wordPageRecordingDark() = wordPageRecording("word_phone_recording_dark", darkTheme = true)

    @Test
    fun heroCardRecordingLight() =
        heroCard(recorded(), "hero_recording_light", voice = Voice.Recording(recorded().audio!!))

    @Test
    fun heroCardRecordingDark() =
        heroCard(recorded(), "hero_recording_dark", darkTheme = true, voice = Voice.Recording(recorded().audio!!))

    /** No recording and no installed voice: the tapped Listen button explains and offers the TTS settings. */
    @Test
    fun heroCardNoVoice() = noVoice("hero_no_voice_light", darkTheme = false)

    @Test
    fun heroCardNoVoiceDark() = noVoice("hero_no_voice_dark", darkTheme = true)

    /** The CI emulator's size at the largest font: the message wraps inside the hero. */
    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi", fontScale = 2f)
    fun heroCardNoVoiceSmallLargeFont() = noVoice("hero_no_voice_small_large_font", darkTheme = false)

    /** Without a settings screen to open, the message has no action. */
    @Test
    fun wordPageNoVoiceNoSettings() {
        composeRule.setScreenshotContent {
            WordPage(fixtureWord("komorebi-jpn"), topInset = 28.dp, voice = Voice.Missing)
        }
        composeRule.onNodeWithContentDescription("Pronounce").performClick()
        composeRule.capture("word_phone_no_voice")
    }

    private fun noVoice(
        name: String,
        darkTheme: Boolean,
    ) {
        val component = ComponentName("com.android.settings", "com.android.settings.TextToSpeechSettings")
        shadowOf(ApplicationProvider.getApplicationContext<Application>().packageManager).apply {
            addActivityIfNotPresent(component)
            addIntentFilterForActivity(
                component,
                IntentFilter(VoiceSettings.ACTION).apply { addCategory(Intent.CATEGORY_DEFAULT) },
            )
        }
        composeRule.setScreenshotContent(darkTheme) {
            // Scrolls like the Today list, so the message can be brought into view on a short screen.
            Column(Modifier.verticalScroll(rememberScrollState())) {
                HeroCard(
                    word = fixtureWord("komorebi-jpn"),
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPronounce = {},
                    onShare = {},
                    modifier = Modifier.padding(16.dp),
                    voice = Voice.Missing,
                )
            }
        }
        composeRule.onNodeWithContentDescription("Pronounce").performClick()
        composeRule.onNodeWithText("Install a voice").performScrollTo().assertIsDisplayed()
        composeRule.capture(name)
    }

    /** saudade-por carries a bundled clip in the fixture. */
    private fun recorded(): Word = fixtureWord("saudade-por")

    private fun wordPageRecording(
        name: String,
        darkTheme: Boolean,
    ) {
        val word = recorded()
        composeRule.setScreenshotContent(darkTheme) {
            WordPage(word, topInset = 28.dp, voice = Voice.Recording(word.audio!!))
        }
        composeRule.capture(name)
    }

    @Test
    @Config(qualifiers = TALL)
    fun wordContentJapaneseDark() =
        wordContent(fixtureWord("komorebi-jpn"), "Japan", "word_japanese_dark", darkTheme = true)

    @Test
    fun factsSection() {
        composeRule.setScreenshotContent {
            FactsSection(facts = fixtureWord("komorebi-jpn").facts, onOpenSource = {})
        }
        composeRule.capture("facts_section_japanese")
    }

    @Composable
    private fun WordPage(
        word: Word,
        topInset: Dp = 0.dp,
        voice: Voice = Voice.Synthetic,
    ) {
        WordContent(
            word = word,
            onOpenSource = {},
            hero = {
                WordPageHero(
                    word = word,
                    isFavorite = true,
                    isLearned = true,
                    actions = WordPageActions({}, {}, {}, {}, {}, voice),
                    topInset = topInset,
                )
            },
            layout = WordPageLayout(fullBleedHero = true, topInset = topInset),
        )
    }

    private fun heroCard(
        word: Word,
        name: String,
        darkTheme: Boolean = false,
        direction: LayoutDirection = LayoutDirection.Ltr,
        voice: Voice = Voice.Synthetic,
    ) {
        composeRule.setScreenshotContent(darkTheme) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                HeroCard(
                    word = word,
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPronounce = {},
                    onShare = {},
                    modifier = Modifier.padding(16.dp),
                    voice = voice,
                )
            }
        }
        composeRule.capture(name)
    }

    private fun wordContent(
        word: Word,
        country: String,
        name: String,
        direction: LayoutDirection = LayoutDirection.Ltr,
        darkTheme: Boolean = false,
    ) {
        composeRule.setScreenshotContent(darkTheme) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                WordPage(word)
            }
        }
        composeRule.waitForMap(country)
        composeRule.capture(name)
    }
}
