package com.code7.wordoftheworld.ui.explore

import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExploreViewModelTest {
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var tmpDir: File
    private lateinit var packRepository: PackRepository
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

    /** Create a ViewModel with a fixed clock pointing at a specific date. */
    private fun createViewModel(clockDate: String = "2027-01-03"): ExploreViewModel {
        val clock = { LocalDate.parse(clockDate) }
        return ExploreViewModel(packRepository, clock)
    }

    @Test
    fun `only past_and_today_words_appear`() =
        runTest {
            // 2027-01-03 is 2 days after launch (2027-01-01), so we should get 3 words
            val vm = createViewModel("2027-01-03")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(3, words.size)
            // Newest first: saudade-por, ubuntu-zul, komorebi-jpn
            assertEquals("saudade-por", words[0].word.id)
            assertEquals("ubuntu-zul", words[1].word.id)
            assertEquals("komorebi-jpn", words[2].word.id)
        }

    @Test
    fun `no_future_words_appear`() =
        runTest {
            // 2027-01-01 is launch day, only today's word (komorebi-jpn)
            val vm = createViewModel("2027-01-01")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("komorebi-jpn", words[0].word.id)
        }

    @Test
    fun `query_sunlight_filters_komorebi`() =
        runTest {
            val vm = createViewModel("2027-01-03")
            vm.setQuery("sunlight")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("komorebi-jpn", words[0].word.id)
        }

    @Test
    fun `query_meaning_substring_filters`() =
        runTest {
            val vm = createViewModel("2027-01-03")
            vm.setQuery("compassion")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("ubuntu-zul", words[0].word.id)
        }

    @Test
    fun `accent_insensitive_query`() =
        runTest {
            // Test the normalize function directly with accented characters
            val normalized = ExploreViewModel.normalize("cafun\u00e9")
            assertEquals("cafune", normalized)
            // Also test with the Portuguese word "saudade" which has no accent issues
            val vm = createViewModel("2027-01-03")
            vm.setQuery("saudade")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("saudade-por", words[0].word.id)
        }

    @Test
    fun `continent_filter_africa`() =
        runTest {
            val vm = createViewModel("2027-01-03")
            vm.setContinent("Africa")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("ubuntu-zul", words[0].word.id)
        }

    @Test
    fun `continent_filter_europe`() =
        runTest {
            val vm = createViewModel("2027-01-03")
            vm.setContinent("Europe")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("saudade-por", words[0].word.id)
        }

    @Test
    fun `category_filter_nature`() =
        runTest {
            val vm = createViewModel("2027-01-03")
            vm.setCategory("nature")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("komorebi-jpn", words[0].word.id)
        }

    @Test
    fun `clearing_continent_filter_restores_all`() =
        runTest {
            val vm = createViewModel("2027-01-03")
            vm.setContinent("Africa")
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(1, vm.words.value.size)
            vm.setContinent(null)
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(3, vm.words.value.size)
        }

    @Test
    fun `clearing_category_filter_restores_all`() =
        runTest {
            val vm = createViewModel("2027-01-03")
            vm.setCategory("emotion")
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(1, vm.words.value.size)
            vm.setCategory(null)
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(3, vm.words.value.size)
        }

    @Test
    fun `available_continents_sorted`() =
        runTest {
            val vm = createViewModel("2027-01-03")
            val continents = vm.availableContinents.value
            assertEquals(3, continents.size)
            assertEquals("Africa", continents[0])
            assertEquals("Asia", continents[1])
            assertEquals("Europe", continents[2])
        }

    @Test
    fun `available_categories_sorted`() =
        runTest {
            val vm = createViewModel("2027-01-03")
            val categories = vm.availableCategories.value
            assertEquals(3, categories.size)
            assertEquals("emotion", categories[0])
            assertEquals("nature", categories[1])
            assertEquals("philosophy", categories[2])
        }

    @Test
    fun `combined_continent_and_query`() =
        runTest {
            val vm = createViewModel("2027-01-03")
            vm.setContinent("Asia")
            vm.setQuery("sunlight")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(1, words.size)
            assertEquals("komorebi-jpn", words[0].word.id)
        }

    @Test
    fun `empty_query_shows_all`() =
        runTest {
            val vm = createViewModel("2027-01-03")
            vm.setQuery("")
            testDispatcher.scheduler.advanceUntilIdle()
            val words = vm.words.value
            assertEquals(3, words.size)
        }

    @Test
    fun `normalize_handles_combining_diacritics`() =
        runTest {
            // Test with an accented word - e.g. "café" should normalize to "cafe"
            val normalized = ExploreViewModel.normalize("caf\u00e9")
            assertEquals("cafe", normalized)
            // Test with "résumé"
            val normalized2 = ExploreViewModel.normalize("r\u00e9sum\u00e9")
            assertEquals("resume", normalized2)
        }
}
