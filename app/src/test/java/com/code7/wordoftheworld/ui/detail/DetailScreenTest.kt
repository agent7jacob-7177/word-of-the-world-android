package com.code7.wordoftheworld.ui.detail

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.speech.Pronouncer
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
class DetailScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var tmpDir: File
    private lateinit var database: WotwDatabase
    private lateinit var userRepository: UserRepository
    private lateinit var packRepository: PackRepository
    private lateinit var pronouncer: FakePronouncer

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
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
                cacheFile = cacheFile,
                json = json,
                io = Dispatchers.Unconfined,
            )
        kotlinx.coroutines.runBlocking { packRepository.load() }
        pronouncer = FakePronouncer()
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
        return BufferedReader(reader).use { it.readText() }
    }

    private fun createViewModel(): DetailViewModel =
        DetailViewModel(
            wordId = "komorebi-jpn",
            packRepository = packRepository,
            userRepository = userRepository,
            pronouncer = pronouncer,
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
            .onNode(hasScrollAction())
            .performScrollToNode(hasText("Origin"))
        composeTestRule.onNodeWithText("Origin").assertIsDisplayed()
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
