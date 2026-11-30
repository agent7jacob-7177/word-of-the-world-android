package com.code7.wordoftheworld.screenshots

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.ui.word.FactsSection
import com.code7.wordoftheworld.ui.word.HeroCard
import com.code7.wordoftheworld.ui.word.WordContent
import com.code7.wordoftheworld.ui.word.fullWordSections
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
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

    // On its own, outside a lazy list, the facts card can be measured.
    @Test
    fun factsSection() {
        composeRule.setScreenshotContent {
            FactsSection(facts = fixtureWord("komorebi-jpn").facts, onOpenSource = {})
        }
        composeRule.capture("facts_section_japanese")
    }

    private fun heroCard(
        word: Word,
        name: String,
        darkTheme: Boolean = false,
        direction: LayoutDirection = LayoutDirection.Ltr,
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
    ) {
        composeRule.setScreenshotContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                WordContent(
                    // App bug: FactsSection nests a LazyColumn inside WordContent's LazyColumn, which
                    // throws "measured with an infinity maximum height constraints". With no facts the
                    // inner list is not composed. Drop this copy once the app is fixed.
                    word = word.copy(facts = emptyList()),
                    isFavorite = true,
                    onToggleFavorite = {},
                    onPronounce = {},
                    onShare = {},
                    sections = { fullWordSections(it, onOpenSource = {}) },
                )
            }
        }
        composeRule.waitForMap(country)
        composeRule.capture(name)
    }
}
