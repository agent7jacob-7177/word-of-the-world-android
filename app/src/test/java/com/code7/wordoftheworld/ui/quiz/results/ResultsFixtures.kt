package com.code7.wordoftheworld.ui.quiz.results

import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.RecordResult
import com.code7.wordoftheworld.domain.quiz.Stamp
import com.code7.wordoftheworld.ui.word.SampleKomorebi
import kotlinx.datetime.LocalDate

internal fun resultsState(
    word: Word = SampleKomorebi,
    mode: QuizMode = QuizMode.DAILY,
    correct: Int = 4,
    stamped: Boolean = mode == QuizMode.DAILY,
    leveledUp: Boolean = false,
): QuizResultsState {
    val stamp = Stamp(word.id, word.regions.first().countryIso2, LocalDate.parse("2026-11-30"))
    return QuizResultsState(
        word = word,
        mode = mode,
        correct = correct,
        total = 4,
        record =
            RecordResult(
                xpGained = if (correct == 4) 50 else correct * 10,
                progress = Progress(xp = 250, streak = 6, stamps = listOf(stamp)),
                streakIncreased = mode == QuizMode.DAILY,
                newStamp = stamp.takeIf { stamped },
                leveledUp = leveledUp,
            ),
    )
}
