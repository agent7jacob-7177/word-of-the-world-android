package com.code7.wordoftheworld.ui.quiz.results

import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.RecordResult

/** Everything the results screen shows; built by the quiz ViewModel after [RecordResult] comes back. */
data class QuizResultsState(
    val word: Word,
    val mode: QuizMode,
    val correct: Int,
    val total: Int,
    val record: RecordResult,
)
