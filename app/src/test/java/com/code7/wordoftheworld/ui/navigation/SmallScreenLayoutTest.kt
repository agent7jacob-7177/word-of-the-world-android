package com.code7.wordoftheworld.ui.navigation

import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.pack.bundled
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.testing.MainDispatcherRule
import com.code7.wordoftheworld.ui.explore.AtlasScreen
import com.code7.wordoftheworld.ui.explore.ExploreScreen
import com.code7.wordoftheworld.ui.explore.ExploreViewModel
import com.code7.wordoftheworld.ui.settings.SettingsScreen
import com.code7.wordoftheworld.ui.settings.SettingsViewModel
import com.code7.wordoftheworld.ui.settings.settingsViewModelFactory
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import com.code7.wordoftheworld.ui.today.TodayViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Small-screen and large-font checks on a 320x640dp phone (task 413). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-mdpi")
class SmallScreenLayoutTest {
    @get:Rule(order = 0)
    val tmp = TemporaryFolder()

    @get:Rule(order = 1)
    val main = MainDispatcherRule()

    @get:Rule(order = 2)
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val database =
        Room
            .inMemoryDatabaseBuilder(context, WotwDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @After
    fun tearDown() {
        main.clearViewModels()
        database.close()
    }

    @Test
    fun tabLabelsStayOnOneLineAtNormalFont() = assertTabLabelsFit()

    @Test
    @Config(fontScale = 2f)
    fun tabLabelsStayOnOneLineAtDoubleFont() = assertTabLabelsFit()

    @Test
    fun settingsPadsForTheStatusBarOnce() {
        val viewModel = settingsViewModel()
        inAppScaffold { SettingsScreen(viewModel = viewModel) }

        assertBelowStatusBarOnly("Settings", TOP_APP_BAR_HEIGHT)
    }

    @Test
    @Config(fontScale = 2f)
    fun settingsPadsForTheStatusBarOnceAtDoubleFont() {
        val viewModel = settingsViewModel()
        inAppScaffold { SettingsScreen(viewModel = viewModel) }

        assertBelowStatusBarOnly("Settings", TOP_APP_BAR_HEIGHT)
    }

    @Test
    fun atlasPadsForTheStatusBarOnce() {
        val viewModel = exploreViewModel(LocalDate(2027, 2, 11))
        val state = viewModel.uiState.value
        inAppScaffold { AtlasScreen(uiState = state, onBack = {}) }

        assertBelowStatusBarOnly("Your atlas", ATLAS_BAR_HEIGHT)
    }

    @Test
    fun beforeLaunchTheNextUnlockRowSaysTheUnlockedWordsAreAPreview() {
        val viewModel = exploreViewModel(PRE_LAUNCH)
        val next = viewModel.uiState.value.nextUnlock!!
        assertTrue(next.beforeLaunch)
        // Task 551: every word up to today's (day 702 on 3 Dec 2026) is unlocked, and the next one is tomorrow's.
        assertEquals(702, viewModel.uiState.value.unlockedCount)
        assertEquals(PRE_LAUNCH.plus(1, DateTimeUnit.DAY), next.unlockDate)

        rule.setContent { WordOfTheWorldTheme { ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null) } }
        rule.onNodeWithText("Preview until launch", substring = true).assertExists()
    }

    @Test
    fun afterLaunchTheNextUnlockRowHasNoPreviewNote() {
        val viewModel = exploreViewModel(LocalDate(2027, 2, 11))
        assertFalse(
            viewModel.uiState.value.nextUnlock!!
                .beforeLaunch,
        )

        rule.setContent { WordOfTheWorldTheme { ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null) } }
        rule.onNodeWithText("Unlocks tomorrow", substring = true).assertExists()
        rule.onNodeWithText("Until launch", substring = true).assertDoesNotExist()
    }

    private fun assertTabLabelsFit() {
        rule.setContent {
            WordOfTheWorldTheme { WotwNavHost(todayUiState = TodayViewModel.TodayUiState.Loading) }
        }
        for (label in listOf("Today", "Explore", "Passport", "Settings")) {
            val node = rule.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
            val layouts = mutableListOf<TextLayoutResult>()
            node.config
                .getOrNull(SemanticsActions.GetTextLayoutResult)
                ?.action
                ?.invoke(layouts)
            val layout = layouts.single()
            assertEquals("$label wraps", 1, layout.lineCount)
            // A word broken over two lines shows up as a clipped second line under maxLines = 1.
            assertFalse("$label is cut off", layout.didOverflowHeight || layout.isLineEllipsized(0))
        }
    }

    /** The app's own Scaffold, as in [WotwNavHost], with a made-up status bar (Robolectric has none). */
    private fun inAppScaffold(content: @Composable () -> Unit) {
        rule.setContent {
            WordOfTheWorldTheme {
                Scaffold { padding -> Box(Modifier.padding(padding)) { content() } }
            }
        }
        val root = rule.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
        rule.runOnUiThread { fakeStatusBar(root) }
        rule.waitForIdle()
    }

    private fun fakeStatusBar(view: View) {
        val px = (STATUS_BAR.value * view.resources.displayMetrics.density).toInt()
        val insets =
            WindowInsetsCompat
                .Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, px, 0, 0))
                .setVisible(WindowInsetsCompat.Type.statusBars(), true)
                .build()
        ViewCompat.dispatchApplyWindowInsets(view, insets)
    }

    /** The title sits in the bar right under the status bar, not one status bar lower. */
    private fun assertBelowStatusBarOnly(
        title: String,
        barHeight: Float,
    ) {
        val top =
            with(rule.density) {
                rule
                    .onNodeWithText(title, useUnmergedTree = true)
                    .fetchSemanticsNode()
                    .positionInRoot.y
                    .toDp()
                    .value
            }
        assertTrue("$title at ${top}dp is above the status bar", top >= STATUS_BAR.value)
        // The title is centred in its bar, so it starts within the bar's top half; padded twice, it would not.
        assertTrue("$title at ${top}dp is padded twice", top < STATUS_BAR.value + barHeight / 2)
    }

    private fun settingsViewModel(): SettingsViewModel =
        main.track(
            ViewModelProvider.create(
                androidx.lifecycle.ViewModelStore(),
                settingsViewModelFactory(AppContainer(ApplicationProvider.getApplicationContext<Context>())),
            )[SettingsViewModel::class],
        )

    private fun exploreViewModel(today: LocalDate): ExploreViewModel {
        val pack =
            PackRepository(
                bundled = PackSource.bundled(),
                cacheFile = Path(File(tmp.root, "pack.json").path),
                json = Json { ignoreUnknownKeys = true },
                io = Dispatchers.Unconfined,
            )
        runBlocking { pack.load() }
        return main.track(
            ExploreViewModel(pack, UserRepository(database.userDao(), Dispatchers.Unconfined), clock = { today }),
        )
    }

    private companion object {
        val STATUS_BAR = 40.dp
        const val TOP_APP_BAR_HEIGHT = 64f
        const val ATLAS_BAR_HEIGHT = 56f
        val PRE_LAUNCH: LocalDate = LocalDate(2026, 12, 3)
    }
}
