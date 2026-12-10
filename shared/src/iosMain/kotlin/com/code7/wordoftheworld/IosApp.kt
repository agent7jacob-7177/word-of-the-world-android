package com.code7.wordoftheworld

import androidx.compose.runtime.Composable
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.settings.create
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.data.user.create
import com.code7.wordoftheworld.notify.IosBackgroundRefresh
import com.code7.wordoftheworld.notify.IosDailyReminders
import com.code7.wordoftheworld.platform.IosPaths
import com.code7.wordoftheworld.speech.IosClipPlayer
import com.code7.wordoftheworld.speech.IosPronouncer
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The iOS counterpart of Android's `WotwApp`: owns the container and the app-wide background work. */
object IosApp {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false

    val container: AppContainer by lazy {
        AppContainer(
            object : PlatformServices {
                override val filesDir: String = IosPaths.filesDir
                override val cacheDir: String = IosPaths.cacheDir

                override fun database() = WotwDatabase.create()

                override fun settings() = SettingsRepository.create()

                override fun pronouncer() = IosPronouncer()

                override fun clipPlayer() = IosClipPlayer()

                override fun httpClient() = HttpClient(Darwin)

                override fun reminders() = IosDailyReminders(container.packRepository, scope)
            },
        )
    }

    /** Loads the pack, checks for an update and keeps the reminders in sync; safe to call more than once. */
    fun start() {
        if (started) return
        started = true
        container.notificationSync.start(scope)
        IosBackgroundRefresh.scheduleNext()
        scope.launch {
            container.packRepository.load()
            container.packUpdater.checkForUpdate()
        }
    }

    /** For screenshot launches straight into a screen: the welcome counts as seen. */
    fun skipWelcome() {
        scope.launch { container.settingsRepository.setWelcomeSeen() }
    }
}

@Composable
actual fun appContainer(): AppContainer = IosApp.container

@Composable
actual fun appContainerOrNull(): AppContainer? = IosApp.container
