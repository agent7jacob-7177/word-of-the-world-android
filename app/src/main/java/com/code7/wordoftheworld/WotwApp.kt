package com.code7.wordoftheworld

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WotwApp : Application() {
    lateinit var container: AppContainer

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationSync.start(applicationScope)
        applicationScope.launch {
            container.packRepository.load()
            container.packUpdater.checkForUpdate()
        }
    }
}
