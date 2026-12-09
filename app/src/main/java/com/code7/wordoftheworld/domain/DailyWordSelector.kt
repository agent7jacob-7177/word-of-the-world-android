package com.code7.wordoftheworld.domain

import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.data.pack.launchLocalDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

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
     * Uses [daysUntil] and [floorMod] so the index wraps
     * correctly into negative offsets (days before launch).
     */
    fun indexFor(
        launch: LocalDate,
        today: LocalDate,
        size: Int,
    ): Int = floorMod(launch.daysUntil(today), size)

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
     * Returns the unlocked words, newest (today's) first: the same set [calendar] marks unlocked.
     *
     * At most the schedule size. Before launch the schedule wraps, so this is today's word back to day 1.
     */
    fun pastWords(
        pack: Pack,
        today: LocalDate,
    ): List<Word> {
        val size = pack.schedule.size
        val todayIdx = indexFor(pack.launchLocalDate, today, size)
        val byDay = calendar(pack, today)
        val count = if (byDay.all { it.unlocked }) size else todayIdx + 1
        return (0 until count).map { i -> byDay[(todayIdx - i + size) % size].word }
    }

    /**
     * Returns the full explore calendar for [pack] as of [today], in calendar order (index 0 first).
     *
     * The rule (task 551): every word from day 1 up to and including today's word is unlocked, where today's word is
     * the one Today shows, `schedule[indexFor(launch, today, size)]`. Unlocking depends only on the pack's launch date
     * and the calendar date; there is no install or first-run date, so reinstalling changes nothing.
     * - From launch: day index d unlocks on launch + d. After the last scheduled day (730 with two years) all are
     *   unlocked.
     * - Before launch the schedule wraps (negative days count from the end), so today's word sits near the end and
     *   every word up to it is unlocked as a preview. A locked word's [ScheduledWord.unlockDate] is then the day
     *   Today will show it (today + its distance from today's word). Unlocked words keep launch + d, which is still
     *   in the future, so the UI shows no date for them. On launch day the calendar starts again from day 1.
     */
    fun calendar(
        pack: Pack,
        today: LocalDate,
    ): List<ScheduledWord> {
        val launch = pack.launchLocalDate
        val size = pack.schedule.size
        val byId = pack.words.associateBy { it.id }
        val daysSinceLaunch = launch.daysUntil(today)
        val todayIdx = indexFor(launch, today, size)
        val beforeLaunch = daysSinceLaunch < 0

        return pack.schedule.mapIndexed { dayIndex, id ->
            val word = byId[id] ?: throw IllegalArgumentException("schedule id '$id' not found in words")
            val unlocked = daysSinceLaunch >= size || dayIndex <= todayIdx
            val unlockDate =
                if (beforeLaunch && !unlocked) {
                    today.plus(dayIndex - todayIdx, DateTimeUnit.DAY)
                } else {
                    launch.plus(dayIndex, DateTimeUnit.DAY)
                }
            ScheduledWord(word, dayIndex, unlockDate, unlocked)
        }
    }
}
