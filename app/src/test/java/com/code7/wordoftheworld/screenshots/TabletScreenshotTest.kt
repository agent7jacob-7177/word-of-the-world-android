package com.code7.wordoftheworld.screenshots

import android.content.Context
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.pack.bundled
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.testing.ViewModelClearingRule
import com.code7.wordoftheworld.ui.explore.AtlasScreen
import com.code7.wordoftheworld.ui.explore.ExploreDetailPane
import com.code7.wordoftheworld.ui.explore.ExploreScreen
import com.code7.wordoftheworld.ui.explore.ExploreViewModel
import com.code7.wordoftheworld.ui.explore.explorePaneFor
import com.code7.wordoftheworld.ui.intro.WelcomeScreen
import com.code7.wordoftheworld.ui.map.MapRepository
import com.code7.wordoftheworld.ui.navigation.navLayoutFor
import com.code7.wordoftheworld.ui.passport.PassportContent
import com.code7.wordoftheworld.ui.passport.readyState
import com.code7.wordoftheworld.ui.quiz.MeaningFixture
import com.code7.wordoftheworld.ui.quiz.QuizContent
import com.code7.wordoftheworld.ui.quiz.playing
import com.code7.wordoftheworld.ui.quiz.results.QuizResultsScreen
import com.code7.wordoftheworld.ui.quiz.results.resultsState
import com.code7.wordoftheworld.ui.quiz.turnAnimationsOff
import com.code7.wordoftheworld.ui.settings.SettingsScreen
import com.code7.wordoftheworld.ui.settings.SettingsViewModel
import com.code7.wordoftheworld.ui.settings.settingsViewModelFactory
import com.code7.wordoftheworld.ui.today.TodayScreen
import com.code7.wordoftheworld.ui.today.TodayViewModel
import com.code7.wordoftheworld.ui.word.WordContent
import com.code7.wordoftheworld.ui.word.WordPageActions
import com.code7.wordoftheworld.ui.word.WordPageHero
import com.code7.wordoftheworld.ui.word.WordPageLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Goldens of the main screens at tablet and iPad sizes (task 846), where content is capped and centred.
 * The subclasses pick the size; mdpi keeps the images small.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class TabletScreenshotTest(
    private val suffix: String,
) {
    @get:Rule
    val rule = createComposeRule()

    @get:Rule
    val tmp = TemporaryFolder()

    // Inner to tmp, so ViewModels are cleared before their files go away.
    @get:Rule(order = 1)
    val viewModels = ViewModelClearingRule()

    private val settingsStore = ViewModelStore()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database =
        Room
            .inMemoryDatabaseBuilder(context, WotwDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @Before
    fun settle() {
        turnAnimationsOff()
        runBlocking { MapRepository().load() }
    }

    @After
    fun tearDown() {
        settingsStore.clear()
        viewModels.clearViewModels()
        database.close()
    }

    @Test
    fun today() =
        shoot("today") {
            TodayScreen(
                uiState =
                    TodayViewModel.TodayUiState.Ready(
                        word = fixtureWord("komorebi-jpn"),
                        isFavorite = false,
                        date = LocalDate(2027, 2, 3),
                    ),
                progress = Progress(xp = 320, streak = 6),
            )
        }

    @Test
    fun word() =
        shoot("word") {
            val word = fixtureWord("komorebi-jpn")
            WordContent(
                word = word,
                onOpenSource = {},
                hero = {
                    WordPageHero(
                        word = word,
                        isFavorite = false,
                        isLearned = true,
                        actions = WordPageActions({}, {}, null, {}, {}),
                        topInset = 28.dp,
                    )
                },
                layout = WordPageLayout(fullBleedHero = true, topInset = 28.dp),
            )
        }

    @Test
    fun exploreMap() {
        val viewModel = exploreViewModel()
        shoot("explore_map") { ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null) }
    }

    @Test
    fun exploreList() {
        val viewModel = exploreViewModel()
        rule.setScreenshotContent { ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null) }
        rule.onNodeWithText("List").performSemanticsAction(SemanticsActions.OnClick)
        capture("explore_list")
    }

    /** Task 1243: a word open beside the list (side panel, landscape) or below it (bottom panel, portrait). */
    @Test
    fun exploreWithWord() = explorePane("explore_word", selected = "komorebi-jpn")

    /** Task 1243: nothing selected yet; the side panel shows its hint (portrait shows no panel). */
    @Test
    fun exploreNoWord() {
        assumeTrue("the empty panel exists only beside the list", suffix == "landscape")
        explorePane("explore_no_word", selected = null)
    }

    private fun explorePane(
        name: String,
        selected: String?,
    ) {
        val viewModel = exploreViewModel()
        rule.setScreenshotContent {
            BoxWithConstraints {
                ExploreDetailPane(
                    pane = explorePaneFor(navLayoutFor(maxWidth.value, maxHeight.value)),
                    selectedWordId = selected,
                    onClearSelection = {},
                    onPlayQuiz = { _, _ -> },
                ) {
                    ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null, selectedWordId = selected)
                }
            }
        }
        // The word page loads its word from the app's pack, which loads off the main thread.
        if (selected != null) {
            rule.waitUntil(WORD_TIMEOUT_MS) {
                rule.onAllNodes(hasText("Practice quiz", substring = true)).fetchSemanticsNodes().isNotEmpty()
            }
        }
        capture(name)
    }

    @Test
    fun atlas() {
        val state = exploreViewModel().uiState.value
        shoot("atlas") { AtlasScreen(state, onBack = {}) }
    }

    @Test
    fun passport() = shoot("passport") { PassportContent(readyState(), onOpenWord = {}, favorites = {}) }

    @Test
    fun settings() {
        val viewModel =
            ViewModelProvider.create(
                settingsStore,
                settingsViewModelFactory(AppContainer(context)),
            )[SettingsViewModel::class]
        shoot("settings") { SettingsScreen(viewModel = viewModel) }
    }

    @Test
    fun welcome() = shoot("welcome") { WelcomeScreen(onStart = {}) }

    @Test
    fun quiz() =
        shoot("quiz") {
            QuizContent(playing(MeaningFixture), onAnswer = {}, onNext = {}, onClose = {}, onOpenPassport = {})
        }

    @Test
    fun results() =
        shoot("results") {
            QuizResultsScreen(resultsState(), onShareStamp = {}, onOpenPassport = {}, onDone = {})
        }

    private fun exploreViewModel(): ExploreViewModel {
        val pack =
            PackRepository(
                bundled = PackSource.bundled(),
                cacheFile = Path(File(tmp.root, "pack.json").path),
                json = Json { ignoreUnknownKeys = true },
                io = Dispatchers.Unconfined,
            )
        runBlocking { pack.load() }
        return viewModels.track(
            ExploreViewModel(
                pack,
                UserRepository(database.userDao(), Dispatchers.Unconfined),
                clock = { LocalDate(2027, 2, 11) },
            ),
        )
    }

    private fun shoot(
        name: String,
        content: @Composable () -> Unit,
    ) {
        rule.setScreenshotContent(content = content)
        capture(name)
    }

    private fun capture(name: String) {
        rule.mainClock.advanceTimeBy(SETTLE_MS)
        rule.capture("tablet_${name}_$suffix")
    }

    private companion object {
        const val SETTLE_MS = 8_000L
        const val WORD_TIMEOUT_MS = 10_000L
    }
}

/** An iPad Pro 13" or a large Android tablet on its side. */
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-mdpi")
class TabletLandscapeScreenshotTest : TabletScreenshotTest("landscape")

/** An 11" iPad held upright. */
@Config(sdk = [35], qualifiers = "w834dp-h1194dp-mdpi")
class TabletPortraitScreenshotTest : TabletScreenshotTest("portrait")
