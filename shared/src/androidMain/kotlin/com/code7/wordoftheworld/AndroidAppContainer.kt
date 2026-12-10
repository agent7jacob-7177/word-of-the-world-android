package com.code7.wordoftheworld

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.pack.bundled
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.settings.create
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.data.user.create
import com.code7.wordoftheworld.notify.DailyReminders
import com.code7.wordoftheworld.speech.AndroidPronouncer
import com.code7.wordoftheworld.speech.AssetClipPlayer
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

/** The Android container: app-private files, framework SQLite, TextToSpeech, OkHttp. */
fun AppContainer(
    context: Context,
    bundledPack: PackSource = PackSource.bundled(),
    createReminders: (Context) -> DailyReminders = { DailyReminders.None },
): AppContainer {
    val app = context.applicationContext
    val services =
        object : PlatformServices {
            override val filesDir: String = app.filesDir.path
            override val cacheDir: String = app.cacheDir.path

            override fun database() = WotwDatabase.create(app)

            override fun settings() = SettingsRepository.create(app)

            override fun pronouncer() = AndroidPronouncer(app)

            override fun clipPlayer() = AssetClipPlayer(app)

            override fun httpClient() = HttpClient(OkHttp)

            override fun reminders() = createReminders(app)
        }
    return AppContainer(services, bundledPack)
}

@Composable
actual fun appContainer(): AppContainer = (LocalContext.current.applicationContext as AppContainerOwner).container

@Composable
actual fun appContainerOrNull(): AppContainer? =
    (LocalContext.current.applicationContext as? AppContainerOwner)?.container
