package com.code7.wordoftheworld.domain.quiz

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** A passport stamp: earned once per word, by its DAILY quiz. */
data class Stamp(
    val wordId: String,
    val countryIso2: String,
    val date: LocalDate,
)

data class Progress(
    val xp: Int = 0,
    /** Consecutive days, ending today or yesterday, with a finished DAILY quiz. 0 if broken. */
    val streak: Int = 0,
    /** Newest first. */
    val stamps: List<Stamp> = emptyList(),
) {
    val level: Int get() = XpRules.levelFor(xp)
    val levelProgress: Float get() = XpRules.levelProgress(xp)
}

/** Returned by [ProgressRepository.record] so the results screen can animate what changed. */
data class RecordResult(
    val xpGained: Int,
    val progress: Progress,
    val streakIncreased: Boolean,
    /** Non-null when this quiz earned a new stamp (DAILY, first time for the word). */
    val newStamp: Stamp?,
    val leveledUp: Boolean,
)

interface ProgressRepository {
    /** Streak is evaluated against [today] so it drops to 0 after a missed day. */
    fun progress(today: LocalDate): Flow<Progress>

    /** True once the DAILY quiz for [date] has been finished. */
    fun dailyDone(date: LocalDate): Flow<Boolean>

    /**
     * Rules: XP from [XpRules.xpFor] for every quiz. DAILY: stamps the word once (first time only) and
     * counts [QuizOutcome.date] towards the streak; a second DAILY on the same date earns XP 0.
     * REPLAY: XP only, no stamp, no streak.
     */
    suspend fun record(outcome: QuizOutcome): RecordResult
}

/** Placeholder until the Room-backed store lands (#122); also a handy fake for tests. */
class InMemoryProgressRepository : ProgressRepository {
    private data class Entry(
        val outcome: QuizOutcome,
        val xp: Int,
    )

    private val entries = MutableStateFlow<List<Entry>>(emptyList())

    override fun progress(today: LocalDate): Flow<Progress> = entries.map { compute(it, today) }

    override fun dailyDone(date: LocalDate): Flow<Boolean> =
        entries.map { list -> list.any { it.outcome.mode == QuizMode.DAILY && it.outcome.date == date } }

    override suspend fun record(outcome: QuizOutcome): RecordResult {
        val before = compute(entries.value, outcome.date)
        val repeatDaily =
            outcome.mode == QuizMode.DAILY &&
                entries.value.any { it.outcome.mode == QuizMode.DAILY && it.outcome.date == outcome.date }
        val xp = if (repeatDaily) 0 else XpRules.xpFor(outcome.correct, outcome.total)
        entries.value = entries.value + Entry(outcome, xp)
        val after = compute(entries.value, outcome.date)
        return RecordResult(
            xpGained = xp,
            progress = after,
            streakIncreased = after.streak > before.streak,
            newStamp = after.stamps.firstOrNull()?.takeIf { s -> before.stamps.none { it.wordId == s.wordId } },
            leveledUp = after.level > before.level,
        )
    }

    private fun compute(
        list: List<Entry>,
        today: LocalDate,
    ): Progress {
        val dailyDays = list.filter { it.outcome.mode == QuizMode.DAILY }.map { it.outcome.date }.toSet()
        var day = if (today in dailyDays) today else today.minus(1, DateTimeUnit.DAY)
        var streak = 0
        while (day in dailyDays) {
            streak++
            day = day.minus(1, DateTimeUnit.DAY)
        }
        val stamps =
            list
                .filter { it.outcome.mode == QuizMode.DAILY }
                .distinctBy { it.outcome.wordId }
                .map { Stamp(it.outcome.wordId, it.outcome.countryIso2, it.outcome.date) }
                .reversed()
        return Progress(xp = list.sumOf { it.xp }, streak = streak, stamps = stamps)
    }
}
