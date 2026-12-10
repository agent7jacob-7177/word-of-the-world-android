package com.code7.wordoftheworld.data.progress

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.domain.quiz.QuizMode
import com.code7.wordoftheworld.domain.quiz.QuizOutcome
import com.code7.wordoftheworld.domain.quiz.RecordResult
import com.code7.wordoftheworld.domain.quiz.Stamp
import com.code7.wordoftheworld.domain.quiz.XpRules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomProgressRepositoryTest {
    private lateinit var database: WotwDatabase
    private lateinit var repository: RoomProgressRepository
    private var tick = 0L

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database =
            Room
                .inMemoryDatabaseBuilder(context, WotwDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        tick = 0
        repository =
            RoomProgressRepository(
                dao = database.progressDao(),
                clock = { ++tick * 1000L },
            )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun outcome(
        id: String,
        date: LocalDate,
        mode: QuizMode = QuizMode.DAILY,
        correct: Int = 4,
    ) = QuizOutcome(id, "JP", date, mode, correct, 4)

    // ── XpRules ──────────────────────────────────────────────────────

    @Test
    fun xpRules() {
        assertEquals(50, XpRules.xpFor(4, 4))
        assertEquals(30, XpRules.xpFor(3, 4))
        assertEquals(1, XpRules.levelFor(99))
        assertEquals(2, XpRules.levelFor(100))
        assertEquals(0.5f, XpRules.levelProgress(150))
    }

    // ── Daily stamps and streak ──────────────────────────────────────

    @Test
    fun dailyStampsAndStreakReplayDoesNot() =
        runTest {
            val day = LocalDate(2026, 12, 1)
            val first = repository.record(outcome("a", day.minus(1, DateTimeUnit.DAY)))
            assertNotNull(first.newStamp)
            val second = repository.record(outcome("b", day))
            assertTrue(second.streakIncreased)
            assertEquals(2, second.progress.streak)
            val replay = repository.record(outcome("c", day, QuizMode.REPLAY, correct = 2))
            assertNull(replay.newStamp)
            assertEquals(20, replay.xpGained)
            assertEquals(
                listOf("b", "a"),
                repository
                    .progress(day)
                    .first()
                    .stamps
                    .map { it.wordId },
            )
            assertTrue(repository.dailyDone(day).first())
        }

    // ── Second daily same day earns nothing, missed day breaks streak ─

    @Test
    fun secondDailySameDayEarnsNothingAndMissedDayBreaksStreak() =
        runTest {
            val day = LocalDate(2026, 12, 1)
            repository.record(outcome("a", day))
            assertEquals(0, repository.record(outcome("a", day)).xpGained)
            assertEquals(1, repository.progress(day.plus(1, DateTimeUnit.DAY)).first().streak)
            assertEquals(0, repository.progress(day.plus(2, DateTimeUnit.DAY)).first().streak)
        }

    // ── Streak across DST change ─────────────────────────────────────

    @Test
    fun streakAcrossDSTChange() =
        runTest {
            // 2026-03-07 (Sat), 2026-03-08 (Sun), 2026-03-09 (Mon)
            // US DST spring forward is second Sunday of March → 2026-03-08
            val repo =
                RoomProgressRepository(
                    dao = database.progressDao(),
                    clock = { 0L },
                )
            val d1 = LocalDate(2026, 3, 7)
            val d2 = LocalDate(2026, 3, 8)
            val d3 = LocalDate(2026, 3, 9)
            repo.record(outcome("a", d1))
            repo.record(outcome("b", d2))
            val r3 = repo.record(outcome("c", d3))
            assertEquals(3, r3.progress.streak)
        }

    // ── Replay never stamps ──────────────────────────────────────────

    @Test
    fun replayNeverStamps() =
        runTest {
            val day = LocalDate(2026, 12, 1)
            repository.record(outcome("a", day, QuizMode.REPLAY, correct = 4))
            val day2 = day.plus(1, DateTimeUnit.DAY)
            repository.record(outcome("b", day2, QuizMode.REPLAY, correct = 4))
            val p = repository.progress(day2).first()
            assertEquals(0, p.streak)
            assertTrue(p.stamps.isEmpty())
            assertEquals(100, p.xp)
        }

    // ── Stamps newest first ──────────────────────────────────────────

    @Test
    fun stampsNewestFirst() =
        runTest {
            val day = LocalDate(2026, 12, 1)
            repository.record(outcome("z", day))
            repository.record(outcome("a", day.plus(1, DateTimeUnit.DAY)))
            repository.record(outcome("m", day.plus(2, DateTimeUnit.DAY)))
            val p = repository.progress(day.plus(2, DateTimeUnit.DAY)).first()
            assertEquals(listOf("m", "a", "z"), p.stamps.map { it.wordId })
        }

    // ── DAO: all results ordered by id ───────────────────────────────

    @Test
    fun daoAllResultsOrderedById() =
        runTest {
            val dao = database.progressDao()
            dao.insert(
                QuizResultEntity(
                    wordId = "a",
                    countryIso2 = "US",
                    date = "2026-01-01",
                    mode = "DAILY",
                    correct = 4,
                    total = 4,
                    xp = 50,
                    completedAt = 1000,
                ),
            )
            dao.insert(
                QuizResultEntity(
                    wordId = "b",
                    countryIso2 = "JP",
                    date = "2026-01-02",
                    mode = "REPLAY",
                    correct = 2,
                    total = 4,
                    xp = 20,
                    completedAt = 2000,
                ),
            )
            val all = dao.allResults().first()
            assertEquals(2, all.size)
            assertEquals("a", all[0].wordId)
            assertEquals("b", all[1].wordId)
        }

    // ── DAO: daily count ─────────────────────────────────────────────

    @Test
    fun daoDailyCountForDate() =
        runTest {
            val dao = database.progressDao()
            dao.insert(
                QuizResultEntity(
                    wordId = "a",
                    countryIso2 = "US",
                    date = "2026-01-01",
                    mode = "DAILY",
                    correct = 4,
                    total = 4,
                    xp = 50,
                    completedAt = 1000,
                ),
            )
            dao.insert(
                QuizResultEntity(
                    wordId = "b",
                    countryIso2 = "JP",
                    date = "2026-01-01",
                    mode = "DAILY",
                    correct = 3,
                    total = 4,
                    xp = 30,
                    completedAt = 2000,
                ),
            )
            dao.insert(
                QuizResultEntity(
                    wordId = "c",
                    countryIso2 = "FR",
                    date = "2026-01-02",
                    mode = "REPLAY",
                    correct = 1,
                    total = 4,
                    xp = 10,
                    completedAt = 3000,
                ),
            )
            assertEquals(2, dao.dailyCountForDate("2026-01-01").first())
            assertEquals(0, dao.dailyCountForDate("2026-01-02").first())
        }

    // ── DAO -> progress ──

    @Test
    fun daoRowFeedsProgress() =
        runTest {
            val dao = database.progressDao()
            dao.insert(
                QuizResultEntity(
                    wordId = "test",
                    countryIso2 = "US",
                    date = "2026-01-01",
                    mode = "DAILY",
                    correct = 4,
                    total = 4,
                    xp = 50,
                    completedAt = 0,
                ),
            )
            val p = repository.progress(LocalDate(2026, 1, 1)).first()
            assertEquals(50, p.xp)
            assertEquals(1, p.streak)
        }

    /**
     * `quiz_results.date` is a `yyyy-MM-dd` string. Rows written by the java.time version (ISO_LOCAL_DATE) must still
     * be read, and new rows must be written in exactly the same form.
     */
    @Test
    fun storedDateFormatUnchanged() =
        runTest {
            val dao = database.progressDao()
            dao.insert(
                QuizResultEntity(
                    wordId = "old",
                    countryIso2 = "JP",
                    date = "2028-02-29",
                    mode = "DAILY",
                    correct = 4,
                    total = 4,
                    xp = 50,
                    completedAt = 0,
                ),
            )
            assertTrue(repository.dailyDone(LocalDate(2028, 2, 29)).first())
            val old = repository.progress(LocalDate(2028, 3, 1)).first()
            assertEquals(LocalDate(2028, 2, 29), old.stamps.single().date)
            assertEquals(1, old.streak)

            repository.record(outcome("new", LocalDate(2028, 3, 1)))
            assertEquals(listOf("2028-02-29", "2028-03-01"), dao.allResults().first().map { it.date })
            assertEquals(2, repository.progress(LocalDate(2028, 3, 1)).first().streak)
        }
}
