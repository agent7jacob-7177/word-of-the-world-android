package com.code7.wordoftheworld.ui.detail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.speech.Pronouncer
import com.code7.wordoftheworld.testing.MainDispatcherRule
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import com.code7.wordoftheworld.ui.word.WordPageKeys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
class DetailScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule(order = 1)
    val main = MainDispatcherRule()

    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var tmpDir: File
    private lateinit var database: WotwDatabase
    private lateinit var userRepository: UserRepository
    private lateinit var packRepository: PackRepository
    private lateinit var pronouncer: FakePronouncer

    @Before
    fun setUp() {
        tmpDir =
            java.io.File
                .createTempFile("detail_screen_test_", "")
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
                cacheFile = Path(cacheFile.path),
                json = json,
                io = Dispatchers.Unconfined,
            )
        kotlinx.coroutines.runBlocking { packRepository.load() }
        pronouncer = FakePronouncer()
    }

    @After
    fun tearDown() {
        // Stop the ViewModels' database collectors before the database closes.
        main.clearViewModels()
        database.close()
        tmpDir.deleteRecursively()
    }

    private fun readFixtureJson(): String {
        val stream = javaClass.classLoader.getResourceAsStream("pack-fixture.json")
        val isStream =
            stream as? java.io.InputStream
                ?: error("pack-fixture.json not found on classpath")
        val reader = java.io.InputStreamReader(isStream)
        return BufferedReader(reader).use { it.readText() }
    }

    private fun createViewModel(wordId: String = "komorebi-jpn"): DetailViewModel =
        main.track(
            DetailViewModel(
                wordId = wordId,
                packRepository = packRepository,
                userRepository = userRepository,
                pronouncer = pronouncer,
            ),
        )

    @Test
    fun `shows komorebi word`() {
        val vm = createViewModel()
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                DetailScreen(
                    wordId = "komorebi-jpn",
                    onBack = {},
                    viewModel = vm,
                )
            }
        }
        composeTestRule.onNodeWithText("木漏れ日").assertIsDisplayed()
    }

    @Test
    fun `shows origin section title`() {
        val vm = createViewModel()
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                DetailScreen(
                    wordId = "komorebi-jpn",
                    onBack = {},
                    viewModel = vm,
                )
            }
        }
        composeTestRule
            .onNodeWithTag(WordPageKeys.PAGE_TAG)
            .performScrollToNode(hasText("ORIGIN STORY"))
        composeTestRule.onNodeWithText("ORIGIN STORY").assertIsDisplayed()
    }

    @Test
    fun `practice quiz starts a replay of this word`() {
        val vm = createViewModel()
        val played = mutableListOf<Pair<String, QuizMode>>()
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                DetailScreen(
                    wordId = "komorebi-jpn",
                    onBack = {},
                    viewModel = vm,
                    onPlayQuiz = { id, mode -> played += id to mode },
                )
            }
        }
        composeTestRule
            .onNodeWithContentDescription("Play the practice quiz")
            .performScrollTo()
            .performClick()
        assertEquals(listOf("komorebi-jpn" to QuizMode.REPLAY), played)
    }

    @Test
    fun `shows learned chip for a learned word and goes back`() {
        val vm = createViewModel()
        // Room reports changes from its own thread, so wait for the state before composing the page.
        kotlinx.coroutines.runBlocking {
            userRepository.markLearned("komorebi-jpn")
            withTimeout(5_000) { vm.isLearned.first { it } }
        }
        var wentBack = false
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                DetailScreen(wordId = "komorebi-jpn", onBack = { wentBack = true }, viewModel = vm)
            }
        }
        composeTestRule.onNodeWithText("✓ learned").assertExists()
        composeTestRule.onNodeWithText("125 M speakers").assertExists()
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(wentBack)
    }

    @Test
    fun `no pronounce button for a word that is not used in English`() {
        val vm = createViewModel()
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                DetailScreen(wordId = "komorebi-jpn", onBack = {}, viewModel = vm)
            }
        }
        composeTestRule.onNodeWithContentDescription("Pronounce").assertDoesNotExist()
        composeTestRule.onNodeWithText("synthetic voice", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a word used in English has the English voice and a sentence`() {
        val vm = createViewModel("ubuntu-zul")
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                DetailScreen(wordId = "ubuntu-zul", onBack = {}, viewModel = vm)
            }
        }
        composeTestRule.onNodeWithContentDescription("Pronounce").assertExists()
        composeTestRule.onNodeWithText("English pronunciation · synthetic voice").assertExists()
    }

    @Suppress("EmptyFunctionBlock")
    private class FakePronouncer : Pronouncer {
        val readyFlow = MutableStateFlow(false)
        override val ready: kotlinx.coroutines.flow.StateFlow<Boolean> = readyFlow

        override fun warmUp() { }

        override fun isAvailable(iso6393: String): Boolean = true

        override fun speak(
            text: String,
            iso6393: String,
        ) { }

        override fun shutdown() { }
    }
}
