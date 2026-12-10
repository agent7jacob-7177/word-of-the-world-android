package com.code7.wordoftheworld.ui

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.pack.launchLocalDate
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.domain.DailyWordSelector
import com.code7.wordoftheworld.testing.MainDispatcherRule
import com.code7.wordoftheworld.ui.explore.ExploreViewModel
import com.code7.wordoftheworld.ui.explore.Milestone
import com.code7.wordoftheworld.ui.today.TodayViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Year 1 users continue into year 2 (task 165): the bundled pack schedules 730 words, so day 366
 * (2028-01-01) shows the first year-2 word instead of wrapping back to day 1, and nothing unlocked in
 * year 1 locks again. Fixed clocks on the real bundled pack.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class YearTwoTransitionTest {
    @get:Rule
    val main = MainDispatcherRule()

    private lateinit var database: WotwDatabase
    private lateinit var packRepository: PackRepository

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), WotwDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        packRepository =
            PackRepository(
                bundled =
                    PackSource {
                        File(
                            "../shared/src/commonMain/composeResources/files/content/pack.json",
                        ).readText()
                    },
                cacheFile = Path(File("build/tmp/year-two-no-cache.json").path),
                json = Json { ignoreUnknownKeys = true },
                io = Dispatchers.Unconfined,
            )
        runBlocking { packRepository.load() }
    }

    @After
    fun tearDown() {
        main.clearViewModels()
        database.close()
    }

    private val pack get() = packRepository.pack.value!!

    /** Day 1 is the launch date. */
    private fun day(n: Long): LocalDate = pack.launchLocalDate.plus(n - 1, DateTimeUnit.DAY)

    @Test
    fun theBundledScheduleHasTwoYears() {
        assertEquals(730, pack.schedule.size)
        assertEquals(LocalDate(2027, 12, 31), day(365))
        assertEquals(LocalDate(2028, 1, 1), day(366))
    }

    @Test
    fun day366ShowsTheFirstYearTwoWordAndDay731WrapsToDay1() {
        assertEquals(LAST_YEAR_ONE, DailyWordSelector.wordFor(pack, day(365)).id)
        assertEquals(FIRST_YEAR_TWO, DailyWordSelector.wordFor(pack, day(366)).id)
        assertEquals(LAST_YEAR_TWO, DailyWordSelector.wordFor(pack, day(730)).id)
        assertEquals(pack.schedule.first(), DailyWordSelector.wordFor(pack, day(731)).id)
    }

    @Test
    fun yearOneStaysUnlockedAndYearTwoUnlocksOneADay() {
        val lastDay = DailyWordSelector.calendar(pack, day(365))
        assertEquals(365, lastDay.count { it.unlocked })
        assertTrue(lastDay.take(365).all { it.unlocked })
        assertFalse(lastDay[365].unlocked)

        val firstDay = DailyWordSelector.calendar(pack, day(366))
        assertEquals(366, firstDay.count { it.unlocked })
        assertTrue(firstDay[365].unlocked)
        assertEquals(day(366), firstDay[365].unlockDate)
        assertFalse(firstDay[366].unlocked)

        assertEquals(FIRST_YEAR_TWO, DailyWordSelector.pastWords(pack, day(366)).first().id)
        assertEquals(366, DailyWordSelector.pastWords(pack, day(366)).size)
    }

    @Test
    fun todayCountsOnPastDay365() {
        fun ready(n: Long): TodayViewModel.TodayUiState.Ready {
            val vm =
                main.track(
                    TodayViewModel(packRepository, UserRepository(database.userDao(), Dispatchers.Unconfined)) {
                        day(n)
                    },
                )
            return vm.uiState.value as TodayViewModel.TodayUiState.Ready
        }

        assertEquals(LAST_YEAR_ONE, ready(365).word.id)
        assertEquals(FIRST_YEAR_TWO, ready(366).word.id)
    }

    @Test
    fun exploreKeepsCountingInsteadOfSayingComplete() {
        fun state(n: Long) =
            main
                .track(
                    ExploreViewModel(packRepository, UserRepository(database.userDao(), Dispatchers.Unconfined)) {
                        day(n)
                    },
                ).uiState.value

        val last = state(365)
        assertEquals(365, last.unlockedCount)
        assertEquals(730, last.totalCount)
        assertFalse(last.complete)
        assertEquals(FIRST_YEAR_TWO, last.nextUnlock?.word?.id)
        assertEquals(1, last.nextUnlock?.daysUntil)
        assertEquals(Milestone(400, day(400)), last.nextMilestone)

        val first = state(366)
        assertEquals(366, first.unlockedCount)
        assertEquals(FIRST_YEAR_TWO, first.todayId)
        assertFalse(first.complete)

        assertTrue(state(730).complete)
    }

    private companion object {
        const val LAST_YEAR_ONE = "ahimsa-san"
        const val FIRST_YEAR_TWO = "choykhona-tgk"
        const val LAST_YEAR_TWO = "yollotl-nci"
    }
}
