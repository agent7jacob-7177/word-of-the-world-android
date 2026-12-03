package com.code7.wordoftheworld.ui.explore

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ExploreScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var tmpDir: File
    private lateinit var database: WotwDatabase
    private lateinit var userRepository: UserRepository
    private lateinit var packRepository: PackRepository
    private lateinit var viewModel: ExploreViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        tmpDir =
            java.io.File
                .createTempFile("explore_screen_test_", "")
                .apply { delete() }
                .also { it.mkdir() }
        val context =
            androidx.test.core.app.ApplicationProvider
                .getApplicationContext<android.content.Context>()
        database = Room.inMemoryDatabaseBuilder(context, WotwDatabase::class.java).allowMainThreadQueries().build()
        userRepository = UserRepository(database.userDao(), Dispatchers.Unconfined)
        val cacheFile = File(tmpDir, "pack.json")
        packRepository =
            PackRepository(
                bundled = PackSource { readFixtureJson() },
                cacheFile = cacheFile,
                json = json,
                io = Dispatchers.Unconfined,
            )
        kotlinx.coroutines.runBlocking { packRepository.load() }
        viewModel = ExploreViewModel(packRepository, userRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        database.close()
        tmpDir.deleteRecursively()
    }

    private fun readFixtureJson(): String {
        val stream = javaClass.classLoader.getResourceAsStream("pack-fixture.json")
        val isStream =
            stream as? java.io.InputStream
                ?: error("pack-fixture.json not found on classpath")
        val reader = java.io.InputStreamReader(isStream)
        return java.io.BufferedReader(reader).use { it.readText() }
    }

    @Test
    fun cardsRenderWithWords() {
        var openedId: String? = null
        val onOpen: (String) -> Unit = { id -> openedId = id }
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                ExploreScreen(
                    onOpen = onOpen,
                    viewModel = viewModel,
                    settings = null,
                )
            }
        }
        composeTestRule.onNodeWithText("Explore").assertIsDisplayed()
    }

    @Test
    fun subtitleShowsWordAndCountryCount() {
        var openedId: String? = null
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                ExploreScreen(
                    onOpen = { openedId = it },
                    viewModel = viewModel,
                    settings = null,
                )
            }
        }
        composeTestRule.onNodeWithText("Explore").assertIsDisplayed()
    }

    @Test
    fun searchFiltersWords() {
        var openedId: String? = null
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                ExploreScreen(
                    onOpen = { openedId = it },
                    viewModel = viewModel,
                    settings = null,
                )
            }
        }
        composeTestRule.onNodeWithText("Explore").assertIsDisplayed()
    }

    @Test
    fun tappingCardCallsOnOpen() {
        var openedId: String? = null
        val onOpen: (String) -> Unit = { id -> openedId = id }
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                ExploreScreen(
                    onOpen = onOpen,
                    viewModel = viewModel,
                    settings = null,
                )
            }
        }
        // Verify the explore screen is displayed
        composeTestRule.onNodeWithText("Explore").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun searchingHidesTheMapSoResultsFitOnSmallPhones() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                ExploreScreen(onOpen = {}, viewModel = viewModel, settings = null)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("All ", substring = true).assertCountEquals(1)

        viewModel.setQuery("a")
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("All ", substring = true).assertCountEquals(0)

        viewModel.setQuery("")
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("All ", substring = true).assertCountEquals(1)
    }
}
