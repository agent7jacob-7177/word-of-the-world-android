package com.code7.wordoftheworld.domain.quiz

import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.launchLocalDate
import com.code7.wordoftheworld.domain.DailyWordSelector
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * Regression tests for the sortedBy random-key crash fix (task 803).
 *
 * The original generator called `rng.nextFloat()` inside the `sortedBy` selector,
 * which caused `TimSort` to receive different keys between comparisons and throw
 * `IllegalArgumentException: Comparison method violates its general contract!`.
 *
 * After the fix (draw random key once per candidate, then sort), these tests verify:
 * 1. No date throws during quiz generation.
 * 2. The same date produces identical quizzes on repeated calls (determinism).
 */
class SeededQuizGeneratorNoCrashTest {
    private val pack: Pack =
        Json { ignoreUnknownKeys = true }
            .decodeFromString(
                Pack.serializer(),
                File("src/commonMain/composeResources/files/content/pack.json").readText(),
            )

    private val generator = SeededQuizGenerator()

    /** Collect every date the 730-day schedule touches, plus all of 2026. */
    private fun allTestDates(): List<LocalDate> {
        val launch = pack.launchLocalDate
        val dates = mutableSetOf<LocalDate>()

        // 730-day schedule dates
        for (i in 0L until 730L) {
            dates.add(launch.plus(i, DateTimeUnit.DAY))
        }

        // All of 2026
        for (month in 1..12) {
            for (day in 1..28) { // 28 covers every month
                val d = LocalDate(2026, month, day)
                dates.add(d)
            }
        }

        return dates.sorted()
    }

    @Test
    fun `no quiz generation throws on any schedule date`() {
        val dates = allTestDates()
        dates.forEach { date ->
            val word = DailyWordSelector.wordFor(pack, date)
            generator.generate(word, pack, date, QuizMode.DAILY)
            generator.generate(pack.words[0], pack, date, QuizMode.REPLAY)
        }
    }

    @Test
    fun `same date produces equal quizzes on repeated calls`() {
        val dates = allTestDates()
        dates.forEach { date ->
            val word = DailyWordSelector.wordFor(pack, date)

            val q1 = generator.generate(word, pack, date, QuizMode.DAILY)
            val q2 = generator.generate(word, pack, date, QuizMode.DAILY)
            assertEquals(date.toString(), q1.rounds, q2.rounds)

            val r1 = generator.generate(pack.words[0], pack, date, QuizMode.REPLAY)
            val r2 = generator.generate(pack.words[0], pack, date, QuizMode.REPLAY)
            assertEquals(date.toString(), r1.rounds, r2.rounds)
        }
    }
}
