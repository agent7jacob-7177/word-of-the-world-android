package com.code7.wordoftheworld.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.domain.quiz.ProgressRepository
import com.code7.wordoftheworld.domain.quiz.Quiz
import com.code7.wordoftheworld.domain.quiz.QuizGenerator
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.QuizOutcome
import com.code7.wordoftheworld.domain.quiz.QuizRound
import com.code7.wordoftheworld.domain.quiz.XpRules
import com.code7.wordoftheworld.ui.quiz.results.QuizResultsState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** What the user did in the current round. */
sealed interface Answer {
    /** An option picked in the Meaning, Where or LanguageFamily round. */
    data class Option(
        val index: Int,
    ) : Answer

    /** The side picked in Fact or fiction. */
    data class Fact(
        val saidTrue: Boolean,
    ) : Answer

    /** Piece indices in the order the user placed them in Build the word. */
    data class Order(
        val order: List<Int>,
    ) : Answer
}

data class AnswerState(
    val answer: Answer,
    val correct: Boolean,
)

sealed interface QuizUiState {
    data object Loading : QuizUiState

    data object Error : QuizUiState

    data class Playing(
        val quiz: Quiz,
        val roundIndex: Int,
        val answered: AnswerState?,
        val xpSoFar: Int,
        val correctSoFar: Int,
    ) : QuizUiState {
        val round: QuizRound get() = quiz.rounds[roundIndex]
    }

    data class Finished(
        val results: QuizResultsState,
    ) : QuizUiState
}

/** True if [answer] solves this round; null if it is not an answer to this kind of round. */
internal fun QuizRound.grade(answer: Answer): Boolean? =
    when (this) {
        is QuizRound.Meaning -> {
            gradeOption(answer, correctIndex)
        }

        is QuizRound.WhereInWorld -> {
            gradeOption(answer, correctIndex)
        }

        is QuizRound.LanguageFamily -> {
            gradeOption(answer, correctIndex)
        }

        is QuizRound.FactOrFiction -> {
            (answer as? Answer.Fact)?.let { it.saidTrue == isTrue }
        }

        // Compared by content, so two identical pieces may be swapped.
        is QuizRound.BuildTheWord -> {
            (answer as? Answer.Order)
                ?.takeIf { it.order.sorted() == pieces.indices.toList() }
                ?.let { placed -> placed.order.map(pieces::get) == pieces }
        }
    }

private fun gradeOption(
    answer: Answer,
    correctIndex: Int,
): Boolean? = (answer as? Answer.Option)?.let { it.index == correctIndex }

class QuizViewModel(
    private val wordId: String,
    private val mode: QuizMode,
    private val packRepository: PackRepository,
    private val generator: QuizGenerator,
    private val progress: ProgressRepository,
    private val today: () -> LocalDate,
) : ViewModel() {
    private val state = MutableStateFlow<QuizUiState>(QuizUiState.Loading)
    val uiState: StateFlow<QuizUiState> = state.asStateFlow()

    private var recording = false

    init {
        viewModelScope.launch { start() }
    }

    private suspend fun start() {
        if (packRepository.pack.value == null) packRepository.load()
        val pack = packRepository.pack.value
        val word = pack?.words?.find { it.id == wordId }
        state.value =
            if (word == null || word.regions.isEmpty()) {
                QuizUiState.Error
            } else {
                val quiz = generator.generate(word, pack, today(), mode)
                QuizUiState.Playing(quiz, roundIndex = 0, answered = null, xpSoFar = 0, correctSoFar = 0)
            }
    }

    /** Grades the current round. Only the first answer of a round counts. */
    fun answer(answer: Answer) {
        val playing = (state.value as? QuizUiState.Playing)?.takeIf { it.answered == null } ?: return
        val correct = playing.round.grade(answer) ?: return
        val points = if (correct) 1 else 0
        state.value =
            playing.copy(
                answered = AnswerState(answer, correct),
                xpSoFar = playing.xpSoFar + points * XpRules.PER_CORRECT,
                correctSoFar = playing.correctSoFar + points,
            )
    }

    /** Moves past an answered round; after the last one the quiz is recorded, exactly once. */
    fun next() {
        val playing = state.value as? QuizUiState.Playing ?: return
        if (playing.answered == null) return
        if (playing.roundIndex < playing.quiz.rounds.lastIndex) {
            state.value = playing.copy(roundIndex = playing.roundIndex + 1, answered = null)
        } else if (!recording) {
            recording = true
            viewModelScope.launch { finish(playing) }
        }
    }

    private suspend fun finish(playing: QuizUiState.Playing) {
        val quiz = playing.quiz
        val total = quiz.rounds.size
        val record =
            progress.record(
                QuizOutcome(
                    wordId = quiz.word.id,
                    countryIso2 =
                        quiz.word.regions
                            .first()
                            .countryIso2,
                    date = quiz.date,
                    mode = quiz.mode,
                    correct = playing.correctSoFar,
                    total = total,
                ),
            )
        state.value =
            QuizUiState.Finished(
                QuizResultsState(quiz.word, quiz.mode, playing.correctSoFar, total, record),
            )
    }
}
