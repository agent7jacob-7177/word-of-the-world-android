package com.code7.wordoftheworld.notify

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

// A plain Application keeps WotwApp's own NotificationSync from touching the test WorkManager.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = Application::class)
class NotificationSchedulerTest {
    private lateinit var context: Context
    private lateinit var workManager: WorkManager

    // A future date, so that the delayed work never becomes due during the test.
    private var now =
        ZonedDateTime
            .now(ZoneId.of("UTC"))
            .plusDays(2)
            .truncatedTo(ChronoUnit.DAYS)
            .withHour(6)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val configuration =
            Configuration
                .Builder()
                .setMinimumLoggingLevel(Log.DEBUG)
                .setExecutor(SynchronousExecutor())
                .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, configuration)
        workManager = WorkManager.getInstance(context)
    }

    private fun scheduler() = NotificationScheduler(context, workManager) { now }

    private fun work(): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWork(NotificationScheduler.UNIQUE_WORK_NAME).get()

    private fun millisAt(hour: Int): Long = now.withHour(hour).toInstant().toEpochMilli()

    @Test
    fun scheduleEnqueuesDailyWorkAtTheChosenTime() {
        scheduler().schedule(LocalTime.of(8, 0))

        val info = work().single()
        assertEquals(WorkInfo.State.ENQUEUED, info.state)
        assertEquals(24 * 60 * 60 * 1000L, info.periodicityInfo?.repeatIntervalMillis)
        assertEquals(millisAt(8), info.nextScheduleTimeMillis)
    }

    @Test
    fun changingTheTimeMovesTheExistingWork() {
        scheduler().schedule(LocalTime.of(8, 0))
        val first = work().single()

        scheduler().schedule(LocalTime.of(20, 0))

        val updated = work().single()
        assertEquals(first.id, updated.id)
        assertEquals(millisAt(20), updated.nextScheduleTimeMillis)
    }

    @Test
    fun reschedulingTheSameTimeLeavesADueRunAlone() {
        scheduler().schedule(LocalTime.of(8, 0))
        val dueAt = millisAt(8)

        // The app starts again just after the run became due.
        now = now.withHour(8).withMinute(5)
        scheduler().schedule(LocalTime.of(8, 0))

        assertEquals(dueAt, work().single().nextScheduleTimeMillis)
    }

    @Test
    fun cancelRemovesTheWork() {
        scheduler().schedule(LocalTime.of(8, 0))

        scheduler().cancel()

        assertEquals(WorkInfo.State.CANCELLED, work().single().state)
    }

    @Test
    fun scheduleAfterCancelEnqueuesAgain() {
        scheduler().schedule(LocalTime.of(8, 0))
        scheduler().cancel()

        scheduler().schedule(LocalTime.of(8, 0))

        assertEquals(WorkInfo.State.ENQUEUED, work().single().state)
    }
}
