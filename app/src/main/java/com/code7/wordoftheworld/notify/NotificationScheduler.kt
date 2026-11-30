package com.code7.wordoftheworld.notify

import android.content.Context
import androidx.annotation.WorkerThread
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class NotificationScheduler(
    context: Context,
    private val workManager: WorkManager = WorkManager.getInstance(context),
    private val clock: () -> ZonedDateTime = { ZonedDateTime.now() },
) {
    /**
     * Schedules the daily notification at [time]. Does nothing if it is already scheduled for the same time and zone.
     *
     * [ExistingPeriodicWorkPolicy.UPDATE] keeps the original enqueue time, so an initial delay alone would not move
     * existing work: the next run is set explicitly as well. Skipping unchanged schedules matters because this runs on
     * every app start, including the one that WorkManager triggers to run a due notification, which must not be
     * pushed to the next day. Blocks while reading the current work.
     */
    @WorkerThread
    fun schedule(time: LocalTime) {
        val now = clock()
        val scheduleTag = "$UNIQUE_WORK_NAME@$time@${now.zone.id}"
        val alreadyScheduled =
            workManager
                .getWorkInfosForUniqueWork(UNIQUE_WORK_NAME)
                .get()
                .any { !it.state.isFinished && scheduleTag in it.tags }
        if (alreadyScheduled) return

        val delay = initialDelay(now, time)
        val request =
            PeriodicWorkRequestBuilder<DailyWordWorker>(PERIOD_HOURS, TimeUnit.HOURS)
                .setInitialDelay(delay)
                .setNextScheduleTimeOverride(now.toInstant().plus(delay).toEpochMilli())
                .addTag(scheduleTag)
                .build()
        workManager.enqueueUniquePeriodicWork(UNIQUE_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancel() {
        workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "daily-word"
        private const val PERIOD_HOURS = 24L

        /** Time from [now] until the next occurrence of [time] in the zone of [now]; never zero. */
        fun initialDelay(
            now: ZonedDateTime,
            time: LocalTime,
        ): Duration {
            val today = ZonedDateTime.of(now.toLocalDate(), time, now.zone)
            val next =
                if (today.isAfter(now)) {
                    today
                } else {
                    ZonedDateTime.of(now.toLocalDate().plusDays(1), time, now.zone)
                }
            return Duration.between(now, next)
        }
    }
}
