package com.code7.wordoftheworld.ui.favorites

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.WorkManagerTestInitHelper
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FavoritesViewModelTest {
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var tmpDir: File
    private lateinit var database: WotwDatabase
    private lateinit var userRepository: UserRepository
    private lateinit var packRepository: PackRepository
    private lateinit var context: android.content.Context

    @get:Rule
    val main = MainDispatcherRule()

    @Before
    fun setUp() {
        context =
            ApplicationProvider.getApplicationContext<android.content.Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setMinimumLoggingLevel(android.util.Log.DEBUG).build(),
        )
        tmpDir =
            java.io.File
                .createTempFile("fav_vm_test_", "")
                .apply { delete() }
                .also { it.mkdir() }
        database =
            Room
                .inMemoryDatabaseBuilder(context, WotwDatabase::class.java)
                .allowMainThreadQueries()
                // Room on the test scheduler, not its own thread pool: a pool thread would resume
                // viewModelScope on Dispatchers.Main at any time, even while the rule resets it. A standard
                // dispatcher, because Room confines it with limitedParallelism, which Unconfined rejects.
                .setQueryCoroutineContext(StandardTestDispatcher(main.dispatcher.scheduler))
                .build()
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
    }

    /** Room runs on the test scheduler, so once it is idle [condition] holds or never will. */
    private fun TestScope.settled(condition: () -> Boolean) {
        testScheduler.advanceUntilIdle()
        assertTrue(condition())
    }

    @After
    fun tearDown() {
        // test() has cleared the ViewModels, so no collector outlives the database.
        database.close()
        tmpDir.deleteRecursively()
    }

    /** Runs [block], then clears its ViewModels while still inside runTest, before the database closes. */
    private fun test(block: suspend TestScope.() -> Unit) =
        runTest {
            try {
                block()
            } finally {
                main.clearViewModels()
            }
        }

    private fun readFixtureJson(): String {
        val stream = javaClass.classLoader.getResourceAsStream("pack-fixture.json")
        val isStream =
            stream as? java.io.InputStream
                ?: error("pack-fixture.json not found on classpath")
        val reader = java.io.InputStreamReader(isStream)
        return java.io.BufferedReader(reader).use { it.readText() }
    }

    private fun createViewModel(): FavoritesViewModel =
        main.track(
            FavoritesViewModel(
                packRepository = packRepository,
                userRepository = userRepository,
            ),
        )

    @Test
    fun `empty when no favorites`() =
        test {
            val vm = createViewModel()
            assertTrue(vm.favorites.value.isEmpty())
        }

    @Test
    fun `shows favorited word`() =
        test {
            val vm = createViewModel()
            val count = database.userDao().isFavorite("komorebi-jpn").first()
            assertFalse("favorite should not exist yet", count)
            userRepository.toggleFavorite("komorebi-jpn")
            val countAfter = database.userDao().isFavorite("komorebi-jpn").first()
            assertTrue("favorite should exist after toggle", countAfter)
            val favIds = userRepository.favorites.first()
            assertEquals(1, favIds.size)
            assertTrue(favIds.contains("komorebi-jpn"))
            settled { vm.favorites.value.size == 1 }
            assertEquals(
                "komorebi-jpn",
                vm.favorites.value[0]
                    .word.id,
            )
        }

    @Test
    fun `multiple favorites sorted newest first by id`() =
        test {
            val vm = createViewModel()
            userRepository.toggleFavorite("komorebi-jpn")
            userRepository.toggleFavorite("ubuntu-zul")
            userRepository.toggleFavorite("saudade-por")
            val favIds = userRepository.favorites.first()
            assertEquals(3, favIds.size)
            settled { vm.favorites.value.size == 3 }
            val list = vm.favorites.value
            assertEquals("ubuntu-zul", list[0].word.id)
            assertEquals("saudade-por", list[1].word.id)
            assertEquals("komorebi-jpn", list[2].word.id)
        }

    @Test
    fun `word data is complete`() =
        test {
            val vm = createViewModel()
            userRepository.toggleFavorite("komorebi-jpn")
            settled { vm.favorites.value.size == 1 }
            val list = vm.favorites.value
            val entry = list[0]
            assertEquals("木漏れ日", entry.word.word)
            assertEquals("Japanese", entry.word.language.name)
            assertEquals("jpn", entry.word.language.iso6393)
            assertEquals(
                "sunlight filtering",
                entry.word.meaning
                    .lowercase()
                    .take(18),
            )
        }

    @Test
    fun `toggleFavorite removes from list`() =
        test {
            val vm = createViewModel()
            userRepository.toggleFavorite("komorebi-jpn")
            userRepository.favorites.first()
            settled { vm.favorites.value.size == 1 }
            vm.toggleFavorite("komorebi-jpn")
            settled { vm.favorites.value.isEmpty() }
        }

    @Test
    fun `unfavorited word does not appear`() =
        test {
            val vm = createViewModel()
            userRepository.toggleFavorite("komorebi-jpn")
            userRepository.toggleFavorite("ubuntu-zul")
            val favIds = userRepository.favorites.first()
            assertEquals(2, favIds.size)
            settled { vm.favorites.value.size == 2 }
            userRepository.toggleFavorite("komorebi-jpn")
            settled { vm.favorites.value.size == 1 }
            assertEquals(
                "ubuntu-zul",
                vm.favorites.value[0]
                    .word.id,
            )
        }
}
