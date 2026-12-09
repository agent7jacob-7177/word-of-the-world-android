package com.code7.wordoftheworld

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.ui.passport.StampsPageKeys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Clock

/**
 * End-to-end smoke tests on a real device/emulator against the bundled pack (no network).
 * Waits poll the semantics tree (never assert inside waitUntil, which throws on the first
 * poll) and scroll lazy lists, so they hold on slow CI emulators and small screens.
 * Content is not hard-coded: the word of the day changes daily.
 */
@RunWith(AndroidJUnit4::class)
class SmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun str(id: Int) = composeRule.activity.getString(id)

    /** A fresh install opens on the welcome screen; go past it into the app. */
    @Before
    fun dismissWelcome() {
        val app = hasText(str(R.string.tab_today))
        val start = hasText(str(R.string.intro_start))
        composeRule.waitUntil(WELCOME_TIMEOUT) {
            composeRule.onAllNodes(app or start).fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodes(start).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNode(start).performClick()
        }
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        try {
            composeRule.waitUntil(TIMEOUT) {
                composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (e: ComposeTimeoutException) {
            throw AssertionError(
                "Timed out waiting for ${matcher.description}\n" + composeRule.onRoot().printToString(),
                e,
            )
        }
    }

    private fun waitGone(matcher: SemanticsMatcher) =
        composeRule.waitUntil(TIMEOUT) {
            composeRule.onAllNodes(matcher).fetchSemanticsNodes().isEmpty()
        }

    /** Scrolls whichever scrollable container holds [matcher] until it is composed. */
    private fun scrollTo(matcher: SemanticsMatcher) {
        waitFor(hasScrollToNodeAction())
        val containers = composeRule.onAllNodes(hasScrollToNodeAction())
        repeat(containers.fetchSemanticsNodes().size) { i ->
            if (runCatching { containers[i].performScrollToNode(matcher) }.isSuccess) return
        }
        fail("No scrollable container contains $matcher")
    }

    /** Scrolls [matcher] into view first: on small screens the hero's buttons are below the fold. */
    private fun tap(matcher: SemanticsMatcher) {
        scrollTo(matcher)
        composeRule.onAllNodes(matcher).onFirst().performClick()
    }

    private fun tab(id: Int) = composeRule.onAllNodes(hasText(str(id))).onFirst()

    private fun pressBack() {
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
    }

    private fun hasClickLabel(id: Int): SemanticsMatcher {
        val label = str(id)
        return SemanticsMatcher("click label '$label'") {
            it.config.getOrNull(SemanticsActions.OnClick)?.label == label
        }
    }

    private val openWord get() = hasClickLabel(R.string.a11y_open_word)

    private val add get() = hasContentDescription(str(R.string.add_favorite))
    private val remove get() = hasContentDescription(str(R.string.remove_favorite))

    @Test
    fun bottomBarShowsAllTabs() {
        listOf(R.string.tab_today, R.string.tab_explore, R.string.tab_passport, R.string.tab_settings)
            .forEach { waitFor(hasText(str(it))) }
    }

    @Test
    fun todayShowsWordWithFavouriteButton() {
        waitFor(add or remove)
    }

    @Test
    fun exploreSearchAndDetailShowsOrigin() {
        tab(R.string.tab_explore).performClick()
        waitFor(hasSetTextAction())
        composeRule.onNode(hasSetTextAction()).performTextInput("a")
        waitFor(openWord)
        composeRule.onAllNodes(openWord).onFirst().performClick()

        // The section heading is shown in capitals; the "Origin" tab above it must not match.
        val origin = hasText(str(R.string.section_origin_story), ignoreCase = true)
        scrollTo(origin)
        composeRule.onAllNodes(origin).onFirst().assertIsDisplayed()

        pressBack()
        waitFor(hasSetTextAction())
    }

    @Test
    fun toggleFavoriteAndCheckFavoritesList() {
        waitFor(add or remove)
        if (composeRule.onAllNodes(remove).fetchSemanticsNodes().isNotEmpty()) {
            tap(remove)
        }
        waitFor(add)
        tap(add)
        waitFor(remove)

        tab(R.string.tab_passport).performClick()
        tab(R.string.passport_tab_favorites).performClick()
        waitFor(openWord)

        tab(R.string.tab_today).performClick()
        waitFor(remove)
        tap(remove)
        waitFor(add)

        tab(R.string.tab_passport).performClick()
        tab(R.string.passport_tab_favorites).performClick()
        waitGone(openWord)
    }

    @Test
    fun settingsShowsAboutAndLicences() {
        tab(R.string.tab_settings).performClick()
        listOf(R.string.settings_about, R.string.settings_license_content, R.string.settings_report_problem)
            .forEach {
                val row = hasText(str(it), ignoreCase = true)
                scrollTo(row)
                composeRule.onAllNodes(row).onFirst().assertIsDisplayed()
            }
    }

    /**
     * Plays today's quiz with taps alone, whatever word and rounds today brings. Any answer will do: finishing
     * is what earns the stamp. Earlier results on this device are cleared first, as the quiz can be played
     * for a stamp only once a day.
     */
    @Test
    fun dailyQuizEarnsAStampInThePassport() {
        val container = (composeRule.activity.application as WotwApp).container
        runBlocking(Dispatchers.IO) { container.database.clearAllTables() }
        // The end of the page unlocks the quiz.
        scrollTo(hasText(str(R.string.sources_license_fmt).substringBefore("%"), substring = true))
        val play = hasContentDescription(str(R.string.today_quiz_play_description))
        waitFor(play)
        composeRule.onNode(play).performClick()

        val firstOption = hasDescription(R.string.quiz_option_description, "A", "")
        answer(firstOption)
        answer(hasDescription(R.string.quiz_country_description, 1, ""))
        answer(hasContentDescription(str(R.string.quiz_answer_fact)))
        answerLastRound(firstOption)

        waitFor(hasText(str(R.string.results_kicker_daily), ignoreCase = true))
        waitFor(hasContentDescription(str(R.string.results_stamp_description).substringBefore("%"), substring = true))
        composeRule.onNode(hasText(str(R.string.results_see_passport))).performClick()

        val stamped =
            runBlocking {
                container.progressRepository.progress(Clock.System.todayIn(TimeZone.currentSystemDefault())).first()
            }.stamps.single()
        val word = checkNotNull(container.packRepository.pack.value).words.first { it.id == stamped.wordId }
        val title = word.transliteration.ifBlank { word.word }
        val stamp = hasContentDescription("$title, ", substring = true) and hasClickLabel(R.string.passport_open_word)
        waitFor(hasTestTag(StampsPageKeys.GRID_TAG))
        composeRule.onNodeWithTag(StampsPageKeys.GRID_TAG).performScrollToNode(stamp)
        composeRule.onNode(stamp).assertIsDisplayed()
    }

    /** Build the word or, for a word with a short history, Language family. */
    private fun answerLastRound(firstOption: SemanticsMatcher) {
        val tile = endsWithDescription(R.string.quiz_tile_pool_description)
        waitFor(firstOption or tile)
        if (composeRule.onAllNodes(firstOption).fetchSemanticsNodes().isNotEmpty()) {
            answer(firstOption)
            return
        }
        // A placed tile changes its description, so the first one left is always the next one to place.
        repeat(composeRule.onAllNodes(tile).fetchSemanticsNodes().size) {
            composeRule
                .onAllNodes(tile)
                .onFirst()
                .performScrollTo()
                .performClick()
        }
        continueQuiz()
    }

    private fun answer(choice: SemanticsMatcher) {
        waitFor(choice)
        composeRule.onNode(choice).performScrollTo().performClick()
        continueQuiz()
    }

    /** Leaves the round; the sheet must be gone before the next one is looked at. */
    private fun continueQuiz() {
        val next = hasText(str(R.string.quiz_continue))
        waitFor(next)
        composeRule.onNode(next).performClick()
        waitGone(next)
    }

    private fun hasDescription(
        id: Int,
        vararg args: Any,
    ): SemanticsMatcher = hasContentDescription(composeRule.activity.getString(id, *args), substring = true)

    /** Matches what comes after the last argument of the description [id], which takes two. */
    private fun endsWithDescription(id: Int): SemanticsMatcher =
        hasContentDescription(composeRule.activity.getString(id, MARK, MARK).substringAfterLast(MARK), substring = true)

    private companion object {
        const val MARK = "|"
        const val TIMEOUT = 20_000L
        const val WELCOME_TIMEOUT = 10_000L
    }
}
