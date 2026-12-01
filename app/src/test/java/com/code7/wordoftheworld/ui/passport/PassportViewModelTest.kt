package com.code7.wordoftheworld.ui.passport

import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.domain.quiz.InMemoryProgressRepository
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.QuizOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PassportViewModelTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val progress = InMemoryProgressRepository()
    private val day = LocalDate.parse("2027-01-02")

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        pack: String = checkNotNull(javaClass.classLoader?.getResource("pack-fixture.json")).readText(),
        today: () -> LocalDate = { day },
    ) = PassportViewModel(
        PackRepository(
            PackSource { pack },
            File(tmp.root, "pack.json"),
            Json { ignoreUnknownKeys = true },
            Dispatchers.Unconfined,
        ),
        progress,
        today,
    )

    private suspend fun daily(
        wordId: String,
        country: String,
        date: LocalDate,
    ) = progress.record(QuizOutcome(wordId, country, date, QuizMode.DAILY, correct = 4, total = 4))

    private fun PassportViewModel.ready() = uiState.value as PassportUiState.Ready

    @Test
    fun `no quizzes gives an empty passport`() =
        runTest {
            val state = viewModel().ready()
            assertTrue(state.stamps.isEmpty())
            assertTrue(state.countries.isEmpty())
            assertEquals(3, state.remaining)
            assertEquals(1, state.progress.level)
        }

    @Test
    fun `stamps carry word and country, newest first`() =
        runTest {
            daily("komorebi-jpn", "JP", day.minusDays(1))
            daily("ubuntu-zul", "ZA", day)

            val state = viewModel().ready()

            assertEquals(listOf("ubuntu-zul", "komorebi-jpn"), state.stamps.map { it.wordId })
            val komorebi = state.stamps.last()
            assertEquals("komorebi", komorebi.title)
            assertEquals("Japan", komorebi.country)
            assertEquals(day.minusDays(1), komorebi.date)
            assertEquals(setOf("JP", "ZA"), state.countries)
            assertEquals(1, state.remaining)
            assertEquals(2, state.progress.streak)
        }

    @Test
    fun `new stamp shows up without reopening`() =
        runTest {
            val vm = viewModel()
            daily("komorebi-jpn", "JP", day)
            assertEquals(1, vm.ready().stamps.size)
        }

    @Test
    fun `word missing from the pack keeps its stamp but cannot be opened`() =
        runTest {
            daily("sisu-fin", "FI", day)

            val stamp = viewModel().ready().stamps.single()

            assertEquals("sisu", stamp.title)
            assertEquals("Finland", stamp.country)
            assertNull(stamp.region)
            assertFalse(stamp.canOpen)
        }

    @Test
    fun `invalid country code falls back to the code`() =
        runTest {
            daily("sisu-fin", "??", day)
            assertEquals(
                "??",
                viewModel()
                    .ready()
                    .stamps
                    .single()
                    .country,
            )
        }

    @Test
    fun `unreadable pack still shows progress`() =
        runTest {
            daily("komorebi-jpn", "JP", day)
            val state = viewModel(pack = "not json").ready()
            assertEquals("komorebi", state.stamps.single().title)
            assertEquals(0, state.remaining)
        }

    @Test
    fun `refresh drops a streak missed while the app stayed open`() =
        runTest {
            daily("komorebi-jpn", "JP", day)
            var now = day
            val vm = viewModel { now }
            assertEquals(1, vm.ready().progress.streak)

            now = day.plusDays(2)
            vm.refresh()

            assertEquals(0, vm.ready().progress.streak)
        }
}
