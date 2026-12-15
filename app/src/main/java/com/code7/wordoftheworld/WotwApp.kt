package com.code7.wordoftheworld

import android.app.Application
import androidx.annotation.VisibleForTesting
import com.code7.wordoftheworld.notify.NotificationScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class WotwApp :
    Application(),
    AppContainerOwner {
    override lateinit var container: AppContainer

    /** The app's background work: the notification settings sync, the pack load and the update check. */
    @VisibleForTesting(otherwise = VisibleForTesting.PRIVATE)
    internal val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, createReminders = ::NotificationScheduler)
        container.notificationSync.start(applicationScope)
        applicationScope.launch {
            container.packRepository.load()
            container.packUpdater.checkForUpdate()
        }
    }

    /**
     * Never called on a device; Robolectric calls it after every test. The settings DataStore is one per process, so
     * the settings collector started in [onCreate] would otherwise stay subscribed to it and keep this app's container
     * and decoded pack (about 4 MB) for the rest of the test run (task 1280).
     */
    override fun onTerminate() {
        applicationScope.cancel()
        super.onTerminate()
    }
}
