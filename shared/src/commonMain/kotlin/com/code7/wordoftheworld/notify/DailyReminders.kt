package com.code7.wordoftheworld.notify

import kotlinx.datetime.LocalTime

/** Schedules the daily word notification (WorkManager on Android, local notifications on iOS). */
interface DailyReminders {
    /** Replaces any existing schedule with one notification a day at [time]. May block. */
    fun schedule(time: LocalTime)

    fun cancel()

    /** For tests and builds without notifications. */
    object None : DailyReminders {
        override fun schedule(time: LocalTime) = Unit

        override fun cancel() = Unit
    }
}
