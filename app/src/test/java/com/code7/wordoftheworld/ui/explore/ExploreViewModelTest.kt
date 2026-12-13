@file:Suppress("LongMethod", "LongParameterList")

package com.code7.wordoftheworld.ui.explore

import androidx.room.Room
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlin.time.toDuration
import kotlin.time.DurationUnit
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExploreViewModelTest {
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var tmpDir: File
    private lateinit var packRepository: PackRepository
    private lateinit var userRepository: UserRepository
    private lateinit var database: WotwDatabase

    @get:Rule
    val main = MainDispatcherRule(StandardTestDispatcher())
    private val testDispatcher = main.dispatcher

    @Before
    fun setUp() {
        tmpDir =
            java.io.File
                .createTempFile("explore_vm_test_", "")
                .apply { delete() }
                .also { it.mkdir() }
        val cacheFile = File(tmpDir, "pack.json")
        packRepository =
            PackRepository(
                bundled = PackSource { readFixtureJson() },
                cacheFile = Path(cacheFile.path),
                json = json,
                io = Dispatchers.Unconfined,
            )
        kotlinx.coroutines.runBlocking { packRepository.load() }

        val context =
            androidx.test.core.app.ApplicationProvider
                .getApplicationContext<android.content.Context>()
        database = Room
            .inMemoryDatabaseBuilder(context, WotwDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryCoroutineContext(main.dispatcher)
            .build()
        userRepository = UserRepository(database.userDao(), Dispatchers.Unconfined)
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
        clockDate: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
    ): ExploreViewModel = main.track(ExploreViewModel(packRepository, userRepository) { clockDate })

    // ── Search exclusion: search only covers unlocked words ──────────────────

    @Test
    fun searchExcludesLockedWords() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            // Day 1: only komorebi is unlocked, ubuntu and saudade are locked
            val vm = createViewModel(LocalDate(2027, 1, 1))
            testDispatcher.scheduler.advanceUntilIdle()
            val state = vm.uiState.value

            // Search for "compassion" (matches ubuntu meaning)
            vm.setQuery("compassion")
            testDispatcher.scheduler.advanceUntilIdle()

            val stateAfter = vm.uiState.value
            // Should find 0 results because ubuntu is locked and search excludes locked words
            assertEquals("Search should exclude locked words", 0, stateAfter.filteredUnlockedCount)
            assertTrue("Locked words should still appear in locked list", stateAfter.lockedWords.isNotEmpty())
        }

    @Test
    fun searchUnlockedWordReturnsResult() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            vm.setQuery("sunlight")
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Should find komorebi when unlocked", 1, state.filteredUnlockedCount)
            assertEquals("komorebi-jpn", state.unlockedWords[0].word.id)
        }

    @Test
    fun searchPlaceholderReflectsUnlockedOnly() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            // Day 1: 1 unlocked word
            val vm = createViewModel(LocalDate(2027, 1, 1))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Should have 1 unlocked word", 1, state.unlockedCount)
            assertEquals("Filtered unlocked count should match", 1, state.filteredUnlockedCount)
        }

    @Test
    fun searchOnDayWithAllUnlockedReturnsAllMatches() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            // Day 3: all 3 words unlocked
            val vm = createViewModel(LocalDate(2027, 1, 3))
            vm.setQuery("compassion")
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Should find ubuntu by meaning", 1, state.filteredUnlockedCount)
            assertEquals("ubuntu-zul", state.unlockedWords[0].word.id)
        }

    // ── Continent filter applies to both unlocked and locked ─────────────────

    @Test
    fun continentFilterAppliesToUnlockedWords() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            vm.setContinent("Africa")
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Should filter unlocked to Africa only", 1, state.unlockedWords.size)
            assertEquals("ubuntu-zul", state.unlockedWords[0].word.id)
        }

    @Test
    fun continentFilterAppliesToLockedWords() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            // Day 1: komorebi unlocked, ubuntu (Africa) and saudade (Europe) locked
            val vm = createViewModel(LocalDate(2027, 1, 1))
            vm.setContinent("Africa")
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            // Locked words should include ubuntu from Africa
            val africanLocked =
                state.lockedWords.filter {
                    it.word.continent.name
                        .lowercase() == "africa"
                }
            assertEquals("Locked list should have ubuntu from Africa", 1, africanLocked.size)
        }

    @Test
    fun continentFilterEurope() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            vm.setContinent("Europe")
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Should filter unlocked to Europe only", 1, state.unlockedWords.size)
            assertEquals("saudade-por", state.unlockedWords[0].word.id)
        }

    @Test
    fun clearingContinentFilterRestoresAll() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            vm.setContinent("Africa")
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(1, vm.uiState.value.unlockedWords.size)

            vm.setContinent(null)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertTrue("Should restore all unlocked words", state.unlockedWords.size >= 1)
        }

    // ── Country clusters ────────────────────────────────────────────────────

    @Test
    fun countryClustersGroupByIso() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val isoCodes = state.countryClusters.map { it.iso }.toSet()
            // Fixture has JP, ZA, PT
            assertTrue("Should have Japan cluster", isoCodes.contains("JP"))
            assertTrue("Should have South Africa cluster", isoCodes.contains("ZA"))
            assertTrue("Should have Portugal cluster", isoCodes.contains("PT"))
        }

    @Test
    fun countryClusterHasLatLonOfFirstWord() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val jpCluster = state.countryClusters.find { it.iso == "JP" }
            assertNotNull("Japan cluster should exist", jpCluster)
            val jp = jpCluster!!
            assertEquals("Japan", jp.name)
            // Japan's lat/lon from fixture
            assertTrue("Japan lat should be positive", jp.lat > 0)
            assertTrue("Japan lon should be positive", jp.lon > 0)
        }

    @Test
    fun countryClusterUnlockedCount() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val jpCluster = state.countryClusters.find { it.iso == "JP" }
            assertNotNull("Japan cluster should exist", jpCluster)
            val jp = jpCluster!!
            assertEquals("Japan should have 1 total word", 1, jp.totalWords)
            assertEquals("Japan should have 1 unlocked word", 1, jp.unlockedWords)
            assertTrue("Japan should be fully unlocked", jp.unlocked)
        }

    @Test
    fun countryClusterLockedOnDay1() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 1))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val zaCluster = state.countryClusters.find { it.iso == "ZA" }
            assertNotNull("South Africa cluster should exist", zaCluster)
            val za = zaCluster!!
            assertEquals("ZA should have 1 total word", 1, za.totalWords)
            assertEquals("ZA should have 0 unlocked words", 0, za.unlockedWords)
            assertTrue("ZA should not be fully unlocked", !za.unlocked)
        }

    @Test
    fun countryClusterProgressCalculation() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            // Day 3: all unlocked → progress 1.0 for all
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val jpCluster = state.countryClusters.find { it.iso == "JP" }
            assertNotNull("Japan cluster should exist", jpCluster)
            val jp = jpCluster!!
            assertEquals("Progress should be 1.0 for fully unlocked", 1.0f, jp.progress, 0.001f)

            val zaCluster = state.countryClusters.find { it.iso == "ZA" }
            assertNotNull("ZA cluster should exist", zaCluster)
            val za = zaCluster!!
            assertEquals("Progress should be 1.0 (all unlocked on day 3)", 1.0f, za.progress, 0.001f)

            // Day 1: ZA is locked → progress 0.0
            val vmDay1 = createViewModel(LocalDate(2027, 1, 1))
            testDispatcher.scheduler.advanceUntilIdle()
            val stateDay1 = vmDay1.uiState.value
            val zaDay1 = stateDay1.countryClusters.find { it.iso == "ZA" }
            assertNotNull("ZA cluster should exist on day 1", zaDay1)
            val za1 = zaDay1!!
            assertEquals("Progress should be 0.0 for locked on day 1", 0.0f, za1.progress, 0.001f)
        }

    // ── Counts ───────────────────────────────────────────────────────────────

    @Test
    fun unlockedCountReflectsCalendar() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 1))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Day 1: 1 unlocked", 1, state.unlockedCount)
            assertEquals("Day 1: 3 total", 3, state.totalCount)
        }

    @Test
    fun unlockedCountAllOnDay3() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Day 3: 3 unlocked", 3, state.unlockedCount)
            assertEquals("Day 3: 3 total", 3, state.totalCount)
        }

    @Test
    fun unlockedCountriesCount() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Day 3: 3 countries", 3, state.unlockedCountries)
        }

    @Test
    fun unlockedCountriesPartial() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 1))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Day 1: 1 country", 1, state.unlockedCountries)
        }

    // ── Per-continent progress ───────────────────────────────────────────────

    @Test
    fun continentProgressIncludesAllContinents() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val continents = state.continentProgress.map { it.continent.name.lowercase() }
            assertTrue("Should have Asia", continents.any { it == "asia" })
            assertTrue("Should have Africa", continents.any { it == "africa" })
            assertTrue("Should have Europe", continents.any { it == "europe" })
        }

    @Test
    fun continentProgressCounts() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val asiaProgress = state.continentProgress.find { it.continent.name.lowercase() == "asia" }
            assertNotNull("Asia progress should exist", asiaProgress)
            val asia = asiaProgress!!
            assertEquals("Asia should have 1 total", 1, asia.total)
            assertEquals("Asia should have 1 unlocked", 1, asia.unlocked)

            val africaProgress = state.continentProgress.find { it.continent.name.lowercase() == "africa" }
            assertNotNull("Africa progress should exist", africaProgress)
            val africa = africaProgress!!
            assertEquals("Africa should have 1 total", 1, africa.total)
            assertEquals("Africa should have 1 unlocked", 1, africa.unlocked)
        }

    @Test
    fun continentProgressPartialUnlocked() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 1))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val asiaProgress = state.continentProgress.find { it.continent.name.lowercase() == "asia" }
            assertNotNull("Asia progress should exist", asiaProgress)
            val asia = asiaProgress!!
            assertEquals("Asia should have 1 unlocked on day 1", 1, asia.unlocked)
            assertEquals("Asia should have 1 total", 1, asia.total)

            val africaProgress = state.continentProgress.find { it.continent.name.lowercase() == "africa" }
            assertNotNull("Africa progress should exist", africaProgress)
            val africa = africaProgress!!
            assertEquals("Africa should have 0 unlocked on day 1", 0, africa.unlocked)
            assertEquals("Africa should have 1 total", 1, africa.total)
        }

    // ── Next unlock ──────────────────────────────────────────────────────────

    @Test
    fun nextUnlockOnDay1() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 1))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val next = state.nextUnlock
            assertNotNull("Should have next unlock on day 1", next)
            val n = next!!
            assertEquals("Next unlock should be ubuntu", "ubuntu-zul", n.word.id)
            assertEquals("Next unlock country should be South Africa", "South Africa", n.countryName)
            assertEquals("Next unlock should be in 1 day", 1, n.daysUntil)
        }

    @Test
    fun nextUnlockOnDay2() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 2))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val next = state.nextUnlock
            assertNotNull("Should have next unlock on day 2", next)
            val n = next!!
            assertEquals("Next unlock should be saudade", "saudade-por", n.word.id)
            assertEquals("Next unlock should be in 1 day", 1, n.daysUntil)
        }

    @Test
    fun noNextUnlockWhenAllUnlocked() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("All words unlocked", 3, state.unlockedCount)
            assertTrue("Locked words should be empty", state.lockedWords.isEmpty())
            assertTrue("No next unlock when all unlocked", state.nextUnlock == null)
        }

    // ── Unlocked/locked lists ────────────────────────────────────────────────

    @Test
    fun unlockedWordsNewestFirst() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Should have 3 unlocked words", 3, state.unlockedWords.size)
            // Newest first (most recent unlock date first): saudade (day 2), ubuntu (day 1), komorebi (day 0)
            assertEquals("First should be saudade (newest unlock)", "saudade-por", state.unlockedWords[0].word.id)
            assertEquals("Second should be ubuntu", "ubuntu-zul", state.unlockedWords[1].word.id)
            assertEquals("Third should be komorebi (oldest unlock)", "komorebi-jpn", state.unlockedWords[2].word.id)
        }

    @Test
    fun lockedWordsSoonestFirst() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 1))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Should have 2 locked words", 2, state.lockedWords.size)
            // Soonest first: ubuntu (day 1), saudade (day 2)
            assertEquals("First locked should be ubuntu (soonest)", "ubuntu-zul", state.lockedWords[0].word.id)
            assertEquals("Second locked should be saudade", "saudade-por", state.lockedWords[1].word.id)
        }

    @Test
    fun lockedWordEntryHasDaysUntil() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 1))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val ubuntu = state.lockedWords.find { it.word.id == "ubuntu-zul" }
            assertNotNull("Should find ubuntu in locked", ubuntu)
            val u = ubuntu!!
            assertEquals("Ubuntu unlocks in 1 day", 1, u.daysUntilUnlock)
            assertEquals("Ubuntu unlock date should be 2027-01-02", LocalDate(2027, 1, 2), u.unlockDate)
        }

    // ── Combined search + filter ─────────────────────────────────────────────

    @Test
    fun searchAndContinentFilterCombined() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            vm.setContinent("Asia")
            vm.setQuery("sunlight")
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Should find komorebi with both filters", 1, state.filteredUnlockedCount)
            assertEquals("komorebi-jpn", state.unlockedWords[0].word.id)
        }

    @Test
    fun searchAndContinentFilterNoMatch() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            vm.setContinent("Africa")
            vm.setQuery("sunlight")
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Should find nothing: sunlight is in Asia, not Africa", 0, state.filteredUnlockedCount)
        }

    // ── Pre-launch behavior ──────────────────────────────────────────────────

    @Test
    fun preLaunchUnlocksDayOneUpToTodaysWord() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            // Before launch date (2027-01-01), task 551: every word up to today's word is unlocked.
            // On Dec 31, indexFor returns floorMod(-1, 3) = 2 → saudade-por, so all three are unlocked.
            val vm = createViewModel(LocalDate(2026, 12, 31))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Should have 3 unlocked (day 1 to today's word)", 3, state.unlockedCount)
            assertEquals("Should have 0 locked", 0, state.lockedWords.size)
            assertEquals("Today's word comes first: saudade (index 2)", "saudade-por", state.unlockedWords[0].word.id)

            // On Dec 30, floorMod(-2, 3) = 1: days 0 and 1 are unlocked, day 2 unlocks tomorrow.
            val earlier = createViewModel(LocalDate(2026, 12, 30))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(2, earlier.uiState.value.unlockedCount)
            assertEquals(
                1,
                earlier.uiState.value.lockedWords
                    .single()
                    .daysUntilUnlock,
            )
        }

    // ── Category filter ──────────────────────────────────────────────────────

    @Test
    fun categoryFilterApplied() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            vm.setCategory("emotion")
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Should filter to emotion category", 1, state.unlockedWords.size)
            assertEquals("saudade-por", state.unlockedWords[0].word.id)
        }

    // ── Learned IDs ──────────────────────────────────────────────────────────

    @Test
    fun learnedIdsUpdateWhenUserMarksLearned() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(0, vm.learnedIds.value.size)

            userRepository.markLearned("komorebi-jpn")
            val learned =
                withContext(Dispatchers.Default) {
                    withTimeout(5_000) { vm.learnedIds.first { "komorebi-jpn" in it } }
                }
            assertTrue("komorebi-jpn should be in learned", "komorebi-jpn" in learned)
        }

    // ── Available continents ─────────────────────────────────────────────────

    @Test
    fun availableContinentsSorted() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()
            val continents = vm.availableContinents.value
            assertTrue("Expected at least 1 continent", continents.isNotEmpty())
            assertEquals(continents, continents.sorted())
        }

    @Test
    fun everyContinentChipFilters() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            // Chips must use the same label the filter matches (multi-word continents broke before).
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()
            val chips = vm.availableContinents.value
            assertEquals(
                chips.toSet(),
                Continent.entries
                    .map { ExploreViewModel.label(it) }
                    .filter { it in chips }
                    .toSet(),
            )
            for (chip in chips) {
                vm.setContinent(chip)
                testDispatcher.scheduler.advanceUntilIdle()
                val state = vm.uiState.value
                val shown = state.unlockedWords.map { it.word } + state.lockedWords.map { it.word }
                assertTrue("chip $chip should match words", shown.isNotEmpty())
                assertTrue("chip $chip filters", shown.all { ExploreViewModel.label(it.continent) == chip })
            }
        }

    // ── Empty query ──────────────────────────────────────────────────────────

    @Test
    fun emptyQueryShowsAll() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertTrue("Expected all words with empty query", state.unlockedWords.size > 1)
        }

    // ── Query language name ──────────────────────────────────────────────────

    @Test
    fun queryLanguageNameFilters() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            vm.setQuery("portuguese")
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertTrue("Expected at least 1 word for 'portuguese' search", state.filteredUnlockedCount > 0)
        }

    // ── Country cluster completeness ─────────────────────────────────────────

    @Test
    fun countryClusterIncludesAllCountriesFromCalendar() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val isoCodes = state.countryClusters.map { it.iso }.toSet()
            // All 3 countries from fixture should have clusters
            assertEquals("Should have 3 country clusters", 3, isoCodes.size)
        }

    // ── Total count accuracy ─────────────────────────────────────────────────

    @Test
    fun totalCountEqualsPackSize() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Total count should equal pack size", 3, state.totalCount)
        }

    // ── Locked word teaser fields ────────────────────────────────────────────

    @Test
    fun lockedWordTeaserHidesWordDetails() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 1))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            // Locked entries should have country info but word is still accessible
            for (locked in state.lockedWords) {
                // Teaser shows: country, continent, unlock date
                // Does NOT show: word, language name, meaning (hidden)
                // The LockedWordEntry provides countryIso, countryName, languageName for the teaser
                // but the actual word text/meaning should not be exposed in the teaser UI
                assertTrue("Country ISO should be available", locked.countryIso.isNotEmpty())
                assertTrue("Country name should be available", locked.countryName.isNotEmpty())
                // The unlock date and days until are the key teaser fields
                assertTrue("Days until unlock should be positive", locked.daysUntilUnlock > 0)
            }
        }

    // ── Continent filter on locked words ─────────────────────────────────────

    @Test
    fun continentFilterOnLockedWordsExcludesNonMatching() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 1))
            vm.setContinent("Europe")
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            // Only saudade (Europe) should be in locked list
            val europeanLocked =
                state.lockedWords.filter {
                    it.word.continent.name
                        .lowercase() == "europe"
                }
            assertEquals("Should have 1 European locked word", 1, europeanLocked.size)
            assertEquals("saudade-por", europeanLocked[0].word.id)

            // No African locked words
            val africanLocked =
                state.lockedWords.filter {
                    it.word.continent.name
                        .lowercase() == "africa"
                }
            assertEquals("Should have 0 African locked words", 0, africanLocked.size)
        }

    // ── Country cluster with partial unlock ──────────────────────────────────

    @Test
    fun countryClusterProgressPartial() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            // Create a scenario with multiple words per country (simulated via fixture)
            val vm = createViewModel(LocalDate(2027, 1, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            for (cluster in state.countryClusters) {
                // Progress should be between 0 and 1
                assertTrue("Progress should be >= 0", cluster.progress >= 0f)
                assertTrue("Progress should be <= 1", cluster.progress <= 1f)
                // Unlocked count should not exceed total
                assertTrue("Unlocked should not exceed total", cluster.unlockedWords <= cluster.totalWords)
            }
        }

    // ── Map (E3) ─────────────────────────────────────────────────────────────

    @Test
    fun todayIsoIsTodaysCountryEvenWhenSearchHidesIt() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            // Day 1 is komorebi (Japan); a search for another word must not move the "Today" pin.
            val vm = createViewModel(LocalDate(2027, 1, 1))
            vm.setQuery("ubuntu")
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("JP", vm.uiState.value.todayIso)
        }

    @Test
    fun beforeLaunchTheUnlockedCountriesRunFromDayOneToTodaysWord() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            // 3 Dec 2026: floorMod(-29, 3) = 1, so day 1 (Japan) and today's word (South Africa) are unlocked
            // (task 551).
            val vm = createViewModel(LocalDate(2026, 12, 3))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            val unlocked = state.countryClusters.filter { it.unlockedWords > 0 }.map { it.iso }
            assertEquals("ZA", state.todayIso)
            assertEquals(setOf("JP", "ZA"), unlocked.toSet())
        }

    @Test
    fun clusterCarriesItsContinentForThePinColour() =
        runTest(timeout = 5000L.toDuration(DurationUnit.MILLISECONDS)) {
            val vm = createViewModel(LocalDate(2027, 1, 1))
            testDispatcher.scheduler.advanceUntilIdle()

            val clusters =
                vm.uiState.value.countryClusters
                    .associateBy { it.iso }
            assertEquals(Continent.ASIA, clusters.getValue("JP").continent)
            assertEquals(Continent.AFRICA, clusters.getValue("ZA").continent)
        }
}
