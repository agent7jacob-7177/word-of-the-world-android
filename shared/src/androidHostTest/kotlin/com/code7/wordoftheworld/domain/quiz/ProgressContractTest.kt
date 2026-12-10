package com.code7.wordoftheworld.domain.quiz

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressContractTest {
    private val day = LocalDate(2026, 12, 1)

    private fun outcome(
        id: String,
        date: LocalDate,
        mode: QuizMode = QuizMode.DAILY,
        correct: Int = 4,
    ) = QuizOutcome(id, "JP", date, mode, correct, 4)

    @Test
    fun xpRules() {
        assertEquals(50, XpRules.xpFor(4, 4))
        assertEquals(30, XpRules.xpFor(3, 4))
        assertEquals(1, XpRules.levelFor(99))
        assertEquals(2, XpRules.levelFor(100))
        assertEquals(0.5f, XpRules.levelProgress(150))
    }

    @Test
    fun dailyStampsAndStreakReplayDoesNot() =
        runTest {
            val repo = InMemoryProgressRepository()
            val first = repo.record(outcome("a", day.minus(1, DateTimeUnit.DAY)))
            assertNotNull(first.newStamp)
            val second = repo.record(outcome("b", day))
            assertTrue(second.streakIncreased)
            assertEquals(2, second.progress.streak)
            val replay = repo.record(outcome("c", day, QuizMode.REPLAY, correct = 2))
            assertNull(replay.newStamp)
            assertFalse(replay.streakIncreased)
            assertEquals(20, replay.xpGained)
            assertEquals(
                listOf("b", "a"),
                repo
                    .progress(day)
                    .first()
                    .stamps
                    .map { it.wordId },
            )
            assertTrue(repo.dailyDone(day).first())
        }

    @Test
    fun secondDailySameDayEarnsNothingAndMissedDayBreaksStreak() =
        runTest {
            val repo = InMemoryProgressRepository()
            repo.record(outcome("a", day))
            assertEquals(0, repo.record(outcome("a", day)).xpGained)
            assertEquals(1, repo.progress(day.plus(1, DateTimeUnit.DAY)).first().streak)
            assertEquals(0, repo.progress(day.plus(2, DateTimeUnit.DAY)).first().streak)
        }
}
