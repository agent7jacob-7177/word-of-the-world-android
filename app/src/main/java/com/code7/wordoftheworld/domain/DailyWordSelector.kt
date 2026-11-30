package com.code7.wordoftheworld.domain

import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.data.pack.launchLocalDate
import java.time.LocalDate
import java.time.temporal.ChronoUnit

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
}
