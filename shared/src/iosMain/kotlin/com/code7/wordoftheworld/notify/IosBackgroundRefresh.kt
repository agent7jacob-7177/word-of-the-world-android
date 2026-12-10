package com.code7.wordoftheworld.notify

import com.code7.wordoftheworld.IosApp
import com.code7.wordoftheworld.platform.AppLog
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import platform.BackgroundTasks.BGAppRefreshTask
import platform.BackgroundTasks.BGAppRefreshTaskRequest
import platform.BackgroundTasks.BGTask
import platform.BackgroundTasks.BGTaskScheduler
import platform.Foundation.NSDate
import platform.Foundation.dateWithTimeIntervalSinceNow

/**
 * The daily background job on iOS (Android: `DailyWordWorker` on WorkManager). iOS cannot run code when a
 * notification fires, so [IosDailyReminders] books the next days' notifications up front; this
 * BGAppRefreshTask keeps that queue topped up and fetches a newer content pack while the app is not opened.
 * The Xcode app lists [TASK_ID] under `BGTaskSchedulerPermittedIdentifiers`, enables the `fetch` background
 * mode and calls [registerBackgroundRefresh] before it finishes launching.
 */
object IosBackgroundRefresh {
    const val TASK_ID = "com.code7.wordoftheworld.refresh"

    /** Once a day at the earliest, like the Android worker; iOS picks the actual time. */
    private const val PERIOD_SECONDS = 24 * 60 * 60.0

    private const val TAG = "IosBackgroundRefresh"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Asks iOS for the next run, replacing a pending request (refresh tasks are one-shot). */
    @OptIn(ExperimentalForeignApi::class)
    fun scheduleNext() {
        val request = BGAppRefreshTaskRequest(identifier = TASK_ID)
        request.earliestBeginDate = NSDate.dateWithTimeIntervalSinceNow(PERIOD_SECONDS)
        // Fails on the simulator and when Background App Refresh is off; the next app start tries again.
        if (!BGTaskScheduler.sharedScheduler.submitTaskRequest(request, error = null)) {
            AppLog.w(TAG, "Background refresh not available")
        }
    }

    internal fun run(task: BGTask) {
        IosApp.start()
        scheduleNext()
        val job =
            scope.launch {
                val ok = runCatching { refresh() }.onFailure { AppLog.w(TAG, "Refresh failed", it) }.isSuccess
                task.setTaskCompletedWithSuccess(ok)
            }
        task.expirationHandler = {
            job.cancel()
            task.setTaskCompletedWithSuccess(false)
        }
    }

    private suspend fun refresh() {
        val container = IosApp.container
        if (container.packRepository.pack.value == null) container.packRepository.load()
        container.packUpdater.checkForUpdate()
        val settings = container.settingsRepository
        // Re-booking moves the 30-day window forward, so notifications never run out.
        if (settings.notificationsEnabled.first()) {
            (container.reminders as? IosDailyReminders)?.book(settings.notificationTime.first())
        }
    }
}

/** Call from the app delegate's `didFinishLaunching` (BGTaskScheduler requires it before launch ends). */
fun registerBackgroundRefresh() {
    BGTaskScheduler.sharedScheduler.registerForTaskWithIdentifier(
        IosBackgroundRefresh.TASK_ID,
        usingQueue = null,
    ) { task -> (task as? BGAppRefreshTask)?.let(IosBackgroundRefresh::run) }
}
