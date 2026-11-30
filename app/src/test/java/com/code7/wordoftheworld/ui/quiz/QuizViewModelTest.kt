package com.code7.wordoftheworld.ui.quiz

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.QuizOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class QuizViewModelTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val dispatcher = StandardTestDispatcher()
    private val progress = RecordingProgress()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        mode: QuizMode = QuizMode.DAILY,
        wordId: String = FixtureIds.WORD_ID,
    ): QuizViewModel {
        val vm =
            QuizViewModel(
                wordId = wordId,
                mode = mode,
                packRepository = fixturePackRepository(tmp.root, dispatcher),
                generator = FakeQuizGenerator(),
                progress = progress,
                today = { Today },
            )
        dispatcher.scheduler.advanceUntilIdle()
        return vm
    }

    private fun QuizViewModel.playing() = uiState.value as QuizUiState.Playing

    private fun QuizViewModel.play(answers: List<Answer>) {
        answers.forEach {
            answer(it)
            next()
        }
        dispatcher.scheduler.advanceUntilIdle()
    }

    private fun QuizViewModel.finished() = (uiState.value as QuizUiState.Finished).results

    @Test
    fun `starts loading and then plays the first round`() {
        val vm =
            QuizViewModel(
                FixtureIds.WORD_ID,
                QuizMode.DAILY,
                fixturePackRepository(tmp.root, dispatcher),
                FakeQuizGenerator(),
                progress,
            ) { Today }
        assertEquals(QuizUiState.Loading, vm.uiState.value)

        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, vm.playing().roundIndex)
        assertNull(vm.playing().answered)
    }

    @Test
    fun `unknown word is an error`() {
        assertEquals(QuizUiState.Error, viewModel(wordId = "missing").uiState.value)
    }

    @Test
    fun `perfect quiz is recorded exactly once and finishes`() =
        runTest(dispatcher) {
            val vm = viewModel()

            vm.play(RightAnswers)
            vm.next()
            vm.answer(Answer.Option(0))
            dispatcher.scheduler.advanceUntilIdle()

            assertEquals(listOf(QuizOutcome(FixtureIds.WORD_ID, "JP", Today, QuizMode.DAILY, 4, 4)), progress.outcomes)
            val results = vm.finished()
            assertEquals(4, results.correct)
            assertEquals(4, results.total)
            assertEquals(50, results.record.xpGained)
            assertEquals(FixtureIds.WORD_ID, results.record.newStamp?.wordId)
        }

    @Test
    fun `pressing continue twice on the last round records once`() {
        val vm = viewModel()
        vm.play(RightAnswers.dropLast(1))
        vm.answer(RightAnswers.last())

        vm.next()
        vm.next()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, progress.outcomes.size)
    }

    @Test
    fun `wrong answers are counted`() {
        val vm = viewModel()

        vm.play(listOf(Answer.Option(0), Answer.Option(1), Answer.Fact(false), Answer.Order(listOf(2, 1, 0))))

        assertEquals(1, vm.finished().correct)
        assertEquals(1, progress.outcomes.single().correct)
    }

    @Test
    fun `xp and score follow each answer`() {
        val vm = viewModel()

        vm.answer(Answer.Option(1))
        assertEquals(10, vm.playing().xpSoFar)
        assertEquals(1, vm.playing().correctSoFar)
        assertTrue(vm.playing().answered!!.correct)

        vm.next()
        vm.answer(Answer.Option(0))
        assertEquals(10, vm.playing().xpSoFar)
        assertEquals(1, vm.playing().correctSoFar)
    }

    @Test
    fun `only the first answer of a round counts`() {
        val vm = viewModel()

        vm.answer(Answer.Option(0))
        vm.answer(Answer.Option(1))

        assertEquals(AnswerState(Answer.Option(0), false), vm.playing().answered)
    }

    @Test
    fun `cannot skip a round or answer with the wrong kind`() {
        val vm = viewModel()

        vm.next()
        vm.answer(Answer.Fact(true))

        assertEquals(0, vm.playing().roundIndex)
        assertNull(vm.playing().answered)
    }

    @Test
    fun `replay passes its mode through and earns no stamp`() {
        val vm = viewModel(QuizMode.REPLAY)
        assertEquals(QuizMode.REPLAY, vm.playing().quiz.mode)

        vm.play(RightAnswers)

        assertEquals(QuizMode.REPLAY, progress.outcomes.single().mode)
        assertEquals(QuizMode.REPLAY, vm.finished().mode)
        assertNull(vm.finished().record.newStamp)
    }

    @Test
    fun `grading covers family, identical pieces and incomplete orders`() {
        assertEquals(true, FamilyFixture.grade(Answer.Option(0)))
        assertEquals(false, FamilyFixture.grade(Answer.Option(1)))
        assertNull(BuildFixture.grade(Answer.Order(listOf(0, 1))))
        val twins = BuildFixture.copy(pieces = listOf(BuildFixture.pieces[0], BuildFixture.pieces[0]))
        assertEquals(true, twins.grade(Answer.Order(listOf(1, 0))))
    }
}
