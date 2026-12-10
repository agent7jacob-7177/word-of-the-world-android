package com.code7.wordoftheworld.ui.explore

import android.content.Context
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.pack.bundled
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.testing.ViewModelClearingRule
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w320dp-h640dp-mdpi")
class ExploreCoachMarkTest {
    @get:Rule
    val rule = createComposeRule()

    @get:Rule
    val tmp = TemporaryFolder()

    // Inner to tmp, so ViewModels are cleared before their files go away.
    @get:Rule(order = 1)
    val viewModels = ViewModelClearingRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val database =
        Room
            .inMemoryDatabaseBuilder(context, WotwDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    private val settings by lazy {
        SettingsRepository(
            PreferenceDataStoreFactory.create { File(tmp.root, "coach.preferences_pb") },
            Dispatchers.Unconfined,
        )
    }

    private val viewModel by lazy {
        val pack =
            PackRepository(
                bundled = PackSource.bundled(),
                cacheFile = Path(File(tmp.root, "pack.json").path),
                json = Json { ignoreUnknownKeys = true },
                io = Dispatchers.Unconfined,
            )
        runBlocking { pack.load() }
        viewModels.track(
            ExploreViewModel(pack, UserRepository(database.userDao(), Dispatchers.Unconfined)) {
                LocalDate(2027, 1, 1)
            },
        )
    }

    private val visit = mutableIntStateOf(0)

    @After
    fun tearDown() {
        // Stop the ViewModel's database collectors before the database closes.
        viewModels.clearViewModels()
        database.close()
    }

    private fun show() {
        rule.setContent {
            WordOfTheWorldTheme {
                key(visit.intValue) { ExploreScreen(onOpen = {}, viewModel = viewModel, settings = settings) }
            }
        }
    }

    private fun waitForMarks(count: Int) =
        rule.waitUntil(TIMEOUT) {
            rule
                .onAllNodes(
                    androidx.compose.ui.test
                        .hasTestTag(EXPLORE_COACH_TAG),
                ).fetchSemanticsNodes()
                .size == count
        }

    @Test
    fun gotItPersistsAndTheMarkStaysAway() {
        show()
        waitForMarks(1)
        rule.onNodeWithText("Every pin is one of the 730 words.").assertIsDisplayed()

        rule.onNodeWithText("Got it").performScrollTo().performClick()
        waitForMarks(0)
        assertTrue(runBlocking { settings.exploreCoachSeen.first() })

        // A new visit to the screen.
        visit.intValue++
        rule.waitForIdle()
        rule.onNodeWithTag(EXPLORE_COACH_TAG).assertDoesNotExist()
    }

    @Test
    fun searchingHidesTheMarkWithoutMarkingItSeen() {
        show()
        waitForMarks(1)

        viewModel.setQuery("a")
        waitForMarks(0)
        assertTrue(runBlocking { !settings.exploreCoachSeen.first() })

        viewModel.setQuery("")
        waitForMarks(1)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi", fontScale = 2f)
    fun gotItCanBeReachedAtTheLargestFont() {
        show()
        waitForMarks(1)

        rule
            .onNodeWithText("Got it")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        waitForMarks(0)
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
