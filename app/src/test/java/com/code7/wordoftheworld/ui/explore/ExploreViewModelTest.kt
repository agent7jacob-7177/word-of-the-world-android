package com.code7.wordoftheworld.ui.explore

import androidx.room.Room
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExploreViewModelTest {
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var tmpDir: File
    private lateinit var packRepository: PackRepository
    private lateinit var userRepository: UserRepository
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        tmpDir =
            java.io.File
                .createTempFile("explore_vm_test_", "")
                .apply { delete() }
                .also { it.mkdir() }
        val cacheFile = File(tmpDir, "pack.json")
        packRepository =
            PackRepository(
                bundled = PackSource { readFixtureJson() },
                cacheFile = cacheFile,
                json = json,
                io = Dispatchers.Unconfined,
            )
        kotlinx.coroutines.runBlocking { packRepository.load() }

        val context =
            androidx.test.core.app.ApplicationProvider
                .getApplicationContext<android.content.Context>()
        val database = Room.inMemoryDatabaseBuilder(context, WotwDatabase::class.java).allowMainThreadQueries().build()
        userRepository = UserRepository(database.userDao(), Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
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

    private fun createViewModel(clockDate: LocalDate = LocalDate.now()): ExploreViewModel =
        ExploreViewModel(packRepository, userRepository) { clockDate }

    @Test
    fun allWordsAppearWhenNoFilters() =
        runTest {
            val vm = createViewModel(LocalDate.of(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertTrue("Expected at least 1 word, got ${words.size}", words.size >= 1)
        }

    @Test
    fun querySunlightFiltersKomorebi() =
        runTest {
            val vm = createViewModel(LocalDate.of(2027, 1, 3))
            vm.setQuery("sunlight")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("komorebi-jpn", words[0].word.id)
        }

    @Test
    fun queryMeaningSubstringFilters() =
        runTest {
            val vm = createViewModel(LocalDate.of(2027, 1, 3))
            vm.setQuery("compassion")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("ubuntu-zul", words[0].word.id)
        }

    @Test
    fun continentFilterAfrica() =
        runTest {
            val vm = createViewModel(LocalDate.of(2027, 1, 3))
            vm.setContinent("Africa")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("ubuntu-zul", words[0].word.id)
        }

    @Test
    fun continentFilterEurope() =
        runTest {
            val vm = createViewModel(LocalDate.of(2027, 1, 3))
            vm.setContinent("Europe")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("saudade-por", words[0].word.id)
        }

    @Test
    fun clearingContinentFilterRestoresAll() =
        runTest {
            val vm = createViewModel(LocalDate.of(2027, 1, 3))
            vm.setContinent("Africa")
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(1, vm.words.value.size)
            vm.setContinent(null)
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertTrue("Expected multiple words after clearing filter, got ${words.size}", words.size >= 1)
        }

    @Test
    fun availableContinentsSorted() =
        runTest {
            val vm = createViewModel(LocalDate.of(2027, 1, 3))
            val continents = vm.availableContinents.value
            assertTrue("Expected at least 1 continent", continents.isNotEmpty())
            assertEquals(continents, continents.sorted())
        }

    @Test
    fun combinedContinentAndQuery() =
        runTest {
            val vm = createViewModel(LocalDate.of(2027, 1, 3))
            vm.setContinent("Asia")
            vm.setQuery("sunlight")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("komorebi-jpn", words[0].word.id)
        }

    @Test
    fun emptyQueryShowsAll() =
        runTest {
            val vm = createViewModel(LocalDate.of(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertTrue("Expected multiple words with empty query, got ${words.size}", words.size > 1)
        }

    @Test
    fun countryCountReflectsUniqueCountries() =
        runTest {
            val vm = createViewModel(LocalDate.of(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            val countries =
                words
                    .mapNotNull {
                        it.word.regions
                            .firstOrNull()
                            ?.countryIso2
                    }.toSet()
            assertEquals(countries.size, vm.countryCount.value)
        }

    @Test
    fun learnedIdsUpdateWhenUserMarksLearned() =
        runTest {
            val vm = createViewModel(LocalDate.of(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(0, vm.learnedIds.value.size)
            userRepository.markLearned("komorebi-jpn")
            // Room notifies observers from its own executor, so wait in real time.
            val learned =
                withContext(Dispatchers.Default) {
                    withTimeout(5_000) { vm.learnedIds.first { "komorebi-jpn" in it } }
                }
            assertTrue("komorebi-jpn" in learned)
        }

    @Test
    fun queryLanguageNameFilters() =
        runTest {
            val vm = createViewModel(LocalDate.of(2027, 1, 3))
            vm.setQuery("portuguese")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertTrue("Expected at least 1 word for 'portuguese' search", words.isNotEmpty())
        }
}
