package com.code7.wordoftheworld.ui.today

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.testing.MainDispatcherRule
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.io.files.Path
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TodayViewModelTest {
    private val fixtureJson =
        File(javaClass.classLoader.getResource("pack-fixture.json")!!.file).readText()
    private val fixtureSource =
        PackSource { fixtureJson }
    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    private lateinit var packRepository: PackRepository
    private lateinit var fakeUserDao: FakeUserDao

    @get:org.junit.Rule
    val tmp = org.junit.rules.TemporaryFolder()

    @get:org.junit.Rule(order = 1)
    val main = MainDispatcherRule(StandardTestDispatcher())

    private val testDispatcher = main.dispatcher

    @Before
    fun setUp() {
        fakeUserDao = FakeUserDao()
        packRepository =
            PackRepository(fixtureSource, Path(java.io.File(tmp.root, "pack.json").path), json, testDispatcher)
    }

    @Test
    fun `ready word for 2027-01-02 is ubuntu-zul`() =
        runTest {
            // Load pack directly (not in ViewModel init)
            val loaded = packRepository.load()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals("Pack should load", true, loaded)
            val pack = packRepository.pack.value
            assertEquals("Pack should have value", true, pack != null)
            assertEquals("Pack should have 3 words", 3, pack!!.words.size)

            // Create ViewModel with already-loaded pack
            val clock = { LocalDate.parse("2027-01-02") }
            val vm =
                main.track(
                    TodayViewModel(
                        packRepository,
                        UserRepository(fakeUserDao, testDispatcher),
                        clock,
                    ),
                )
            // Advance all coroutines including init block
            testDispatcher.scheduler.advanceUntilIdle()

            // Check state
            val state = vm.uiState.value
            assertEquals(
                "Expected Ready state but got: $state",
                TodayViewModel.TodayUiState.Ready::class,
                state::class,
            )
            if (state is TodayViewModel.TodayUiState.Ready) {
                assertEquals("ubuntu-zul", state.word.id)
            }
        }

    @Test
    fun `toggleFavorite flips isFavorite`() =
        runTest {
            val loaded = packRepository.load()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(true, loaded)

            // Set isFavorite to false so toggleFavorite will insert
            fakeUserDao.setFavoriteResult(false)

            val clock = { LocalDate.parse("2027-01-01") }
            val vm =
                main.track(
                    TodayViewModel(
                        packRepository,
                        UserRepository(fakeUserDao, testDispatcher),
                        clock,
                    ),
                )
            testDispatcher.scheduler.advanceUntilIdle()
            val state1 = vm.uiState.value
            assertEquals(
                TodayViewModel.TodayUiState.Ready::class,
                state1::class,
            )
            if (state1 is TodayViewModel.TodayUiState.Ready) {
                assertEquals(false, state1.isFavorite)
                vm.toggleFavorite()
                testDispatcher.scheduler.advanceUntilIdle()
                val state2 = vm.uiState.value
                if (state2 is TodayViewModel.TodayUiState.Ready) {
                    assertEquals(true, state2.isFavorite)
                    // Now set isFavorite to true so toggleFavorite will delete
                    fakeUserDao.setFavoriteResult(true)
                    vm.toggleFavorite()
                    testDispatcher.scheduler.advanceUntilIdle()
                    val state3 = vm.uiState.value
                    if (state3 is TodayViewModel.TodayUiState.Ready) {
                        assertEquals(false, state3.isFavorite)
                    }
                }
            }
        }

    @Test
    fun `favorites emitting before pack finishes loading sets isFavorite true`() =
        runTest {
            val delayedPackSource =
                PackSource {
                    kotlinx.coroutines.delay(100)
                    fixtureJson
                }
            val delayedPackRepo =
                PackRepository(delayedPackSource, Path(File(tmp.root, "delayed-pack.json").path), json, testDispatcher)
            val clock = { LocalDate.parse("2027-01-02") }
            val userRepo = UserRepository(fakeUserDao, testDispatcher)

            // Pre-populate favorites while pack is still loading
            fakeUserDao.setFavoriteResult(false)

            val vm =
                main.track(
                    TodayViewModel(
                        delayedPackRepo,
                        userRepo,
                        clock,
                    ),
                )
            testDispatcher.scheduler.runCurrent()
            userRepo.toggleFavorite("ubuntu-zul")
            testDispatcher.scheduler.advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals(TodayViewModel.TodayUiState.Ready::class, state::class)
            if (state is TodayViewModel.TodayUiState.Ready) {
                assertEquals("ubuntu-zul", state.word.id)
                assertEquals(true, state.isFavorite)
            }
        }
}
