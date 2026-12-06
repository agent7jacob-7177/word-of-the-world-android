package com.code7.wordoftheworld.domain

import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.data.pack.launchLocalDate
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * A scheduled entry in the explore calendar.
 *
 * @property word the word for this schedule slot
 * @property dayIndex the index in the pack schedule (0-based)
 * @property unlockDate the date when this word becomes unlocked
 * @property unlocked whether this word is already unlocked as of today
 */
data class ScheduledWord(
    val word: Word,
    val dayIndex: Int,
    val unlockDate: LocalDate,
    val unlocked: Boolean,
)

object DailyWordSelector {
    private fun floorMod(
        a: Int,
        b: Int,
    ): Int = ((a % b) + b) % b

    /**
     * Returns the schedule index for [today] given [launch] date and [size].
     *
     * Uses [ChronoUnit.DAYS.between] and [floorMod] so the index wraps
     * correctly into negative offsets (days before launch).
     */
    fun indexFor(
        launch: LocalDate,
        today: LocalDate,
        size: Int,
    ): Int = floorMod(ChronoUnit.DAYS.between(launch, today).toInt(), size)

    /**
     * Returns the [Word] that should be shown on [today] for [pack].
     */
    fun wordFor(
        pack: Pack,
        today: LocalDate,
    ): Word {
        val idx = indexFor(pack.launchLocalDate, today, pack.schedule.size)
        val scheduleId = pack.schedule[idx]
        return pack.words.find { it.id == scheduleId }
            ?: throw IllegalArgumentException("schedule id '$scheduleId' not found in words")
    }

    /**
     * Returns the past words from [today] back to [launch], newest first.
     *
     * Capped at [size] entries.  If [today] is before [launch] only
     * today's word is returned (the schedule entry for that day).
     */
    fun pastWords(
        pack: Pack,
        today: LocalDate,
    ): List<Word> {
        val launch = pack.launchLocalDate
        val size = pack.schedule.size
        val todayIdx = indexFor(launch, today, size)

        // Build the schedule-to-word map once
        val scheduleMap =
            pack.schedule
                .mapIndexed { idx, id ->
                    idx to (
                        pack.words.find { it.id == id }
                            ?: throw IllegalArgumentException("schedule id '$id' not found in words")
                    )
                }.toMap()

        if (today.isBefore(launch)) {
            // Before launch: only today's scheduled word
            return listOf(scheduleMap[todayIdx]!!)
        }

        val daysSinceLaunch = ChronoUnit.DAYS.between(launch, today).toInt()
        val count = minOf(daysSinceLaunch + 1, size)

        val result = mutableListOf<Word>()
        for (i in 0 until count) {
            val dayIdx = (todayIdx - i % size + size) % size
            result.add(scheduleMap[dayIdx]!!)
        }

        return result
    }

    /**
     * Returns the full explore calendar for [pack] as of [today].
     *
     * Each entry contains the word, its day index, the unlock date
     * (launchDate + dayIndex), and whether it is unlocked.
     *
     * After the last scheduled day (the schedule size: 730 with two years) all words are unlocked.
     * Words are returned in calendar order (index 0 first).
     */
    fun calendar(
        pack: Pack,
        today: LocalDate,
    ): List<ScheduledWord> {
        val launch = pack.launchLocalDate
        val size = pack.schedule.size

        // Build the schedule-to-word map once
        val scheduleMap =
            pack.schedule
                .mapIndexed { idx, id ->
                    idx to (
                        pack.words.find { it.id == id }
                            ?: throw IllegalArgumentException("schedule id '$id' not found in words")
                    )
                }.toMap()

        val daysSinceLaunch = ChronoUnit.DAYS.between(launch, today).toInt()
        val allUnlocked = daysSinceLaunch >= size
        // Before launch only today's word is unlocked (PLAN.md section 10, decision 6; agent07 review fix).
        val preLaunchToday = if (today.isBefore(launch)) indexFor(launch, today, size) else null

        val result = mutableListOf<ScheduledWord>()
        for (dayIndex in 0 until size) {
            val word = scheduleMap[dayIndex]!!
            val unlockDate = launch.plusDays(dayIndex.toLong())
            val unlocked = allUnlocked || today >= unlockDate || dayIndex == preLaunchToday
            result.add(ScheduledWord(word, dayIndex, unlockDate, unlocked))
        }

        return result
    }
}
