package com.code7.wordoftheworld.notify

import android.content.Context
import androidx.annotation.WorkerThread
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class NotificationScheduler(
    context: Context,
    private val workManager: WorkManager = WorkManager.getInstance(context),
    private val zone: () -> TimeZone = { TimeZone.currentSystemDefault() },
    private val clock: () -> Instant = { Clock.System.now() },
) : DailyReminders {
    /**
     * Schedules the daily notification at [time]. Does nothing if it is already scheduled for the same time and zone.
     *
     * [ExistingPeriodicWorkPolicy.UPDATE] keeps the original enqueue time, so an initial delay alone would not move
     * existing work: the next run is set explicitly as well. Skipping unchanged schedules matters because this runs on
     * every app start, including the one that WorkManager triggers to run a due notification, which must not be
     * pushed to the next day. Blocks while reading the current work.
     */
    @WorkerThread
    override fun schedule(time: LocalTime) {
        val now = clock()
        val zone = zone()
        val scheduleTag = "$UNIQUE_WORK_NAME@$time@${zone.id}"
        val alreadyScheduled =
            workManager
                .getWorkInfosForUniqueWork(UNIQUE_WORK_NAME)
                .get()
                .any { !it.state.isFinished && scheduleTag in it.tags }
        if (alreadyScheduled) return

        val delay = initialDelay(now, zone, time)
        val request =
            PeriodicWorkRequestBuilder<DailyWordWorker>(PERIOD_HOURS, TimeUnit.HOURS)
                .setInitialDelay(delay.inWholeMilliseconds, TimeUnit.MILLISECONDS)
                .setNextScheduleTimeOverride((now + delay).toEpochMilliseconds())
                .addTag(scheduleTag)
                .build()
        workManager.enqueueUniquePeriodicWork(UNIQUE_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    override fun cancel() {
        workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "daily-word"
        private const val PERIOD_HOURS = 24L

        /** Time from [now] until the next occurrence of [time] in [zone]; never zero. */
        fun initialDelay(
            now: Instant,
            zone: TimeZone,
            time: LocalTime,
        ): Duration {
            val date = now.toLocalDateTime(zone).date
            val today = LocalDateTime(date, time).toInstant(zone)
            val next =
                if (today > now) {
                    today
                } else {
                    LocalDateTime(date.plus(1, DateTimeUnit.DAY), time).toInstant(zone)
                }
            return next - now
        }
    }
}
