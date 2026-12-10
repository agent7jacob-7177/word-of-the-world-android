package com.code7.wordoftheworld.data.progress

import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.domain.quiz.ProgressRepository
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.QuizOutcome
import com.code7.wordoftheworld.domain.quiz.RecordResult
import com.code7.wordoftheworld.domain.quiz.Stamp
import com.code7.wordoftheworld.domain.quiz.XpRules
import com.code7.wordoftheworld.platform.currentTimeMillis
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format
import kotlinx.datetime.format.DateTimeFormat
import kotlinx.datetime.minus

class RoomProgressRepository(
    private val dao: ProgressDao,
    private val clock: () -> Long = { currentTimeMillis() },
) : ProgressRepository {
    /** Stored `quiz_results.date` format, `yyyy-MM-dd` (the same bytes earlier versions wrote). */
    private val isoDate: DateTimeFormat<LocalDate> = LocalDate.Formats.ISO

    override fun progress(today: LocalDate): Flow<Progress> =
        dao.allResults().map { rows ->
            compute(rows, today)
        }

    override fun dailyDone(date: LocalDate): Flow<Boolean> = dao.dailyCountForDate(date.format(isoDate)).map { it > 0 }

    override suspend fun record(outcome: QuizOutcome): RecordResult {
        val rows = dao.allResults().first()
        val before = compute(rows, outcome.date)

        val repeatDaily =
            outcome.mode == QuizMode.DAILY &&
                rows.any {
                    it.mode == QuizMode.DAILY.name && it.date == outcome.date.format(isoDate)
                }
        val xp = if (repeatDaily) 0 else XpRules.xpFor(outcome.correct, outcome.total)

        val entity =
            QuizResultEntity(
                wordId = outcome.wordId,
                countryIso2 = outcome.countryIso2,
                date = outcome.date.format(isoDate),
                mode = outcome.mode.name,
                correct = outcome.correct,
                total = outcome.total,
                xp = xp,
                completedAt = clock(),
            )
        dao.insert(entity)

        val after = compute(dao.allResults().first(), outcome.date)
        return RecordResult(
            xpGained = xp,
            progress = after,
            streakIncreased = after.streak > before.streak,
            newStamp = after.stamps.firstOrNull { s -> before.stamps.none { it.wordId == s.wordId } },
            leveledUp = after.level > before.level,
        )
    }

    private fun compute(
        rows: List<QuizResultEntity>,
        today: LocalDate,
    ): Progress {
        val dailyDays =
            rows
                .filter { it.mode == QuizMode.DAILY.name }
                .map { it.date }
                .toSet()
        var day = if (today.format(isoDate) in dailyDays) today else today.minus(1, DateTimeUnit.DAY)
        var streak = 0
        while (day.format(isoDate) in dailyDays) {
            streak++
            day = day.minus(1, DateTimeUnit.DAY)
        }
        val stamps =
            rows
                .filter { it.mode == QuizMode.DAILY.name }
                .distinctBy { it.wordId }
                .map { Stamp(it.wordId, it.countryIso2, LocalDate.parse(it.date)) }
                .reversed()
        return Progress(xp = rows.sumOf { it.xp }, streak = streak, stamps = stamps)
    }
}
