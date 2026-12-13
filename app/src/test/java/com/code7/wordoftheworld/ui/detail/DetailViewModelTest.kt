package com.code7.wordoftheworld.ui.detail

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.domain.Voice
import com.code7.wordoftheworld.speech.ClipPlayer
import com.code7.wordoftheworld.speech.Pronouncer
import com.code7.wordoftheworld.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlin.time.toDuration
import kotlin.time.DurationUnit
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DetailViewModelTest {
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var tmpDir: File
    private lateinit var database: WotwDatabase
    private lateinit var userRepository: UserRepository
    private lateinit var packRepository: PackRepository
    private lateinit var pronouncer: FakePronouncer

    @get:Rule
    val main = MainDispatcherRule(StandardTestDispatcher())
    private val testDispatcher = main.dispatcher

    @Before
    fun setUp() {
        val context =
            ApplicationProvider.getApplicationContext<android.content.Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setMinimumLoggingLevel(android.util.Log.DEBUG).build(),
        )
        tmpDir =
            java.io.File
                .createTempFile("detail_vm_test_", "")
                .apply { delete() }
                .also { it.mkdir() }
        database = Room
            .inMemoryDatabaseBuilder(context, WotwDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryCoroutineContext(main.dispatcher)
            .build()
        userRepository = UserRepository(database.userDao(), Dispatchers.Unconfined)
        pronouncer = FakePronouncer()
        val cacheFile = File(tmpDir, "pack.json")
        packRepository =
            PackRepository(
                bundled = PackSource { readFixtureJson() },
                cacheFile = Path(cacheFile.path),
                json = json,
                io = Dispatchers.Unconfined,
            )
        kotlinx.coroutines.runBlocking { packRepository.load() }
    }

    /** Room delivers invalidations on its own executor: advance the test dispatcher until idle. */
    private fun awaitTrue(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (!condition() && System.currentTimeMillis() < deadline) {
            main.dispatcher.scheduler.advanceUntilIdle()
        }
        assertTrue(condition())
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
        return java.io.BufferedReader(reader).use { it.readText() }
    }

    private fun createViewModel(
        wordId: String,
        clips: ClipPlayer = ClipPlayer.None,
    ): DetailViewModel =
        main.track(
            DetailViewModel(
                wordId = wordId,
                packRepository = packRepository,
                userRepository = userRepository,
                pronouncer = pronouncer,
                clips = clips,
            ),
        )

    @Test
    fun `bundled clip is chosen over the English voice`() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            pronouncer.available = false
            val clips = FakeClipPlayer(setOf("audio/saudade-por.ogg"))
            val vm = createViewModel("saudade-por", clips)
            testDispatcher.scheduler.advanceUntilIdle()
            val voice = vm.voice.value
            assertTrue(voice is Voice.Recording)
            assertEquals("MedK1", (voice as Voice.Recording).audio.author)
            vm.pronounce()
            assertEquals(listOf("audio/saudade-por.ogg"), clips.played)
            assertEquals("", pronouncer.lastText)
        }

    @Test
    fun `a word used in English is spoken by the English voice`() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            // Task 553: no clip, but ubuntu is used in English, so the English voice says the English spelling.
            pronouncer.available = false
            val clips = FakeClipPlayer(setOf("audio/saudade-por.ogg"))
            val vm = createViewModel("ubuntu-zul", clips)
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(Voice.English("ubuntu"), vm.voice.value)
            vm.pronounce()
            assertEquals("ubuntu", pronouncer.lastText)
            assertEquals("eng", pronouncer.lastIso)
            assertTrue(clips.played.isEmpty())
        }

    @Test
    fun `the English voice stands in when the clip is not in the APK`() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel("saudade-por", FakeClipPlayer(emptySet()))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(Voice.English("saudade"), vm.voice.value)
        }

    @Test
    fun `no voice and nothing said for a word with no clip that is not used in English`() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            pronouncer.readyFlow.value = true
            pronouncer.available = true
            val clips = FakeClipPlayer(setOf("audio/saudade-por.ogg"))
            val vm = createViewModel("komorebi-jpn", clips)
            testDispatcher.scheduler.advanceUntilIdle()
            assertNull(vm.voice.value)
            vm.pronounce()
            assertTrue(clips.played.isEmpty())
            assertEquals("", pronouncer.lastText)
        }

    private class FakeClipPlayer(
        private val bundled: Set<String>,
    ) : ClipPlayer {
        val played = mutableListOf<String>()

        override fun has(file: String): Boolean = file in bundled

        override fun play(file: String) {
            played += file
        }

        override fun release() = Unit
    }

    @Test
    fun `loading state when word not found`() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel("nonexistent-word")
            testDispatcher.scheduler.advanceUntilIdle()
            val state = vm.uiState.value
            assertEquals(DetailUiState.NotFound, state)
        }

    @Test
    fun `ready state when word exists`() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val pack = packRepository.pack.value
            println("DEBUG: pack = ${pack != null}")
            if (pack != null) {
                println("DEBUG: pack.words = ${pack.words.size}")
                pack.words.forEach { println("DEBUG: word id = ${it.id}") }
            }
            val vm = createViewModel("komorebi-jpn")
            testDispatcher.scheduler.advanceUntilIdle()
            val word = vm.word.value
            println("DEBUG: vm.word = ${word?.id}")
            val isFav = vm.isFavorite.value
            println("DEBUG: vm.isFavorite = $isFav")
            val state = vm.uiState.value
            println("DEBUG: vm.uiState = $state")
            assertNotNull(state)
            if (state is DetailUiState.Ready) {
                assertEquals("komorebi-jpn", state.word.id)
                assertEquals("木漏れ日", state.word.word)
                assertEquals("Sunlight filtering through the leaves of trees on a summer day", state.word.meaning)
            } else {
                throw AssertionError("Expected Ready state but got $state")
            }
        }

    @Test
    fun `isFavorite starts false`() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel("komorebi-jpn")
            testDispatcher.scheduler.advanceUntilIdle()
            assertFalse(vm.isFavorite.value)
        }

    @Test
    fun `toggleFavorite updates isFavorite`() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel("komorebi-jpn")
            testDispatcher.scheduler.advanceUntilIdle()
            assertFalse(vm.isFavorite.value)
            vm.toggleFavorite()
            awaitTrue { vm.isFavorite.value }
            vm.toggleFavorite()
            awaitTrue { !vm.isFavorite.value }
        }

    @Test
    fun `markLearned records learning`() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel("komorebi-jpn")
            testDispatcher.scheduler.advanceUntilIdle()
            vm.markLearned()
            awaitTrue { runBlocking { userRepository.learned.first() }.contains("komorebi-jpn") }
        }

    @Test
    fun `pronouncerReady reflects pronouncer state`() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel("komorebi-jpn")
            testDispatcher.scheduler.advanceUntilIdle()
            assertFalse(vm.pronouncerReady.value)
            (vm.pronouncer as FakePronouncer).readyFlow.value = true
            assertTrue(vm.pronouncerReady.value)
        }

    @Test
    fun `word is null for nonexistent id`() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel("missing-word")
            assertNull(vm.word.value)
        }

    @Test
    fun `shows komorebi word`() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel("komorebi-jpn")
            testDispatcher.scheduler.advanceUntilIdle()
            val word = vm.word.value
            assertNotNull(word)
            assertEquals("komorebi", word!!.transliteration)
            assertEquals("jpn", word.language.iso6393)
            assertEquals(2, word.facts.size)
        }

    @Suppress("EmptyFunctionBlock")
    private class FakePronouncer : Pronouncer {
        var readyFlow = MutableStateFlow(false)
        var wasWarmedUp = false
        var lastText = ""
        var lastIso = ""
        var available = true

        override val ready: kotlinx.coroutines.flow.StateFlow<Boolean> = readyFlow

        override fun warmUp() {
            wasWarmedUp = true
        }

        override fun isAvailable(iso6393: String): Boolean = available

        override fun speak(
            text: String,
            iso6393: String,
        ) {
            lastText = text
            lastIso = iso6393
        }

        override fun shutdown() { }
    }
}
