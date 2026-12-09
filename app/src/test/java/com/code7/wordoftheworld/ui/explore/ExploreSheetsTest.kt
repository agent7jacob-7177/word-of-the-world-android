package com.code7.wordoftheworld.ui.explore

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.screenshots.capture
import com.code7.wordoftheworld.screenshots.fixtureWord
import com.code7.wordoftheworld.screenshots.setScreenshotContent
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Goldens and behaviour of the Explore sheets (task 381). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ExploreSheetsTest {
    @get:Rule
    val rule = createComposeRule()

    private val word = fixtureWord("ubuntu-zul")
    private val unlockDate = LocalDate(2027, 1, 10)
    private val teaser = LockedTeaser("ZW", "Zimbabwe", Continent.AFRICA, LocalDate(2027, 2, 23), 12)

    @Test
    fun peekGolden() {
        rule.setScreenshotContent { ExploreSheet(onDismiss = {}) { UnlockedPeek(word, unlockDate) {} } }
        rule.capture("explore_peek")
    }

    @Test
    fun lockedTeaserGolden() {
        rule.setScreenshotContent { ExploreSheet(onDismiss = {}) { LockedTeaserContent(teaser, RING) } }
        rule.capture("explore_locked_teaser")
    }

    @Test
    fun countryDarkGolden() {
        rule.setScreenshotContent(darkTheme = true) {
            ExploreSheet(onDismiss = {}) { CountrySheet(country(unlocked = 5, locked = 25), {}, {}, {}) }
        }
        rule.capture("explore_country_dark")
    }

    @Test
    fun peekOpensTheWordFromTheButtonAndTheCard() {
        val opened = mutableListOf<String>()
        rule.setScreenshotContent { UnlockedPeek(word, unlockDate) { opened += it } }
        rule.onNodeWithText("Open word →").performClick()
        rule.onNodeWithText(word.meaning).performClick()
        assertEquals(listOf(word.id, word.id), opened)
    }

    @Test
    fun peekWithoutDateHasNoUnlockedLine() {
        rule.setScreenshotContent { UnlockedPeek(word, unlockDate = null) {} }
        assertFalse(renderedText().contains("Unlocked"))
    }

    @Test
    fun lockedSurfacesNeverRenderWordLanguageOrMeaning() {
        val secret =
            word.copy(
                word = "SECRETWORD",
                transliteration = "SECRETTRANSLIT",
                meaning = "SECRETMEANING",
                literalMeaning = "SECRETLITERAL",
                language = word.language.copy(name = "SECRETLANGUAGE", nativeName = "SECRETNATIVE"),
            )
        val locked = LockedWordEntry(secret, LocalDate(2027, 2, 23), 12).toTeaser()
        rule.setScreenshotContent {
            ExploreSheet(onDismiss = {}) {
                LockedTeaserContent(locked, RING)
                CountrySheet(
                    CountryWords("ZA", "South Africa", Continent.AFRICA, emptyList(), listOf(locked)),
                    {},
                    {},
                    {},
                )
            }
        }
        val rendered = renderedText()
        assertTrue(rendered.contains("12 days"))
        assertFalse(rendered, rendered.contains("SECRET", ignoreCase = true))
    }

    @Test
    fun teaserForTomorrowSaysTomorrow() {
        rule.setScreenshotContent { LockedTeaserContent(teaser.copy(daysUntil = 1), RING) }
        rule.onNodeWithText("Tomorrow", substring = true).assertExists()
    }

    @Test
    fun countrySheetShowsTwoOfEachAndCountsTheRest() {
        var opened: String? = null
        var tapped: LockedTeaser? = null
        var seeAll = false
        rule.setScreenshotContent {
            CountrySheet(country(unlocked = 5, locked = 25), { opened = it }, { tapped = it }, { seeAll = true })
        }
        rule.onNodeWithText("5 of 30 unlocked · newest first").assertExists()
        rule.onNodeWithText("See all 30 · 3 more unlocked, 23 more locked").performClick()
        rule.onNodeWithText("word0").performClick()
        rule.onNodeWithContentDescription("India, Asia, locked, in 5 days").performClick()
        assertTrue(seeAll)
        assertEquals("id0", opened)
        assertEquals(5, tapped?.daysUntil)
    }

    @Test
    fun countrySheetWithFewWordsHasNoSeeAll() {
        rule.setScreenshotContent { CountrySheet(country(unlocked = 0, locked = 3), {}, {}, {}) }
        assertFalse(renderedText().contains("See all"))
    }

    @Test
    fun tappingTheScrimDismisses() {
        var dismissed = false
        rule.setScreenshotContent {
            ExploreSheet(
                onDismiss = { dismissed = true },
            ) { LockedTeaserContent(teaser, RING) }
        }
        rule.onNodeWithContentDescription("Close sheet").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun ringShowsTheShareOfTheWaitThatIsOver() {
        val launch = LocalDate(2027, 1, 1)
        // Day 42 of the pack, unlocking on day 54 (the design's example).
        assertEquals(42f / 54f, countdownFraction(launch, LocalDate(2027, 2, 23), 12), TOLERANCE)
        assertEquals(0f, countdownFraction(launch, launch.plus(1, DateTimeUnit.DAY), 40), TOLERANCE)
        assertEquals(0f, countdownFraction(launch, launch.minus(1, DateTimeUnit.DAY), 3), TOLERANCE)
    }

    private fun country(
        unlocked: Int,
        locked: Int,
    ) = CountryWords(
        iso = "IN",
        name = "India",
        continent = Continent.ASIA,
        unlocked =
            List(unlocked) {
                WordEntry(
                    word.copy(
                        id = "id$it",
                        word = "word$it",
                        meaning = "meaning $it",
                        continent = Continent.ASIA,
                        language = word.language.copy(name = "Hindi"),
                        regions = word.regions.map { region -> region.copy(countryIso2 = "IN", name = "India") },
                    ),
                )
            },
        locked =
            List(locked) {
                val days = FIRST_WAIT + it * WAIT_STEP
                LockedTeaser("IN", "India", Continent.ASIA, LocalDate(2027, 2, 11).plus(days, DateTimeUnit.DAY), days)
            },
    )

    private fun renderedText(): String {
        fun collect(node: SemanticsNode): List<String> =
            node.config
                .getOrNull(SemanticsProperties.Text)
                .orEmpty()
                .map { it.text } +
                node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                node.children.flatMap(::collect)
        return collect(rule.onRoot(useUnmergedTree = true).fetchSemanticsNode()).joinToString("\n")
    }

    private companion object {
        const val RING = 0.78f
        const val FIRST_WAIT = 5
        const val WAIT_STEP = 30
        const val TOLERANCE = 0.001f
    }
}
