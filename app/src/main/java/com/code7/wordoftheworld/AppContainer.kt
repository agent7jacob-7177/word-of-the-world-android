package com.code7.wordoftheworld

import android.content.Context
import com.code7.wordoftheworld.data.pack.AssetPackSource
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.progress.RoomProgressRepository
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.settings.create
import com.code7.wordoftheworld.data.update.PackUpdater
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.data.user.create
import com.code7.wordoftheworld.domain.quiz.ProgressRepository
import com.code7.wordoftheworld.domain.quiz.QuizGenerator
import com.code7.wordoftheworld.domain.quiz.SeededQuizGenerator
import com.code7.wordoftheworld.notify.NotificationScheduler
import com.code7.wordoftheworld.notify.NotificationSync
import com.code7.wordoftheworld.speech.AndroidPronouncer
import com.code7.wordoftheworld.speech.AssetClipPlayer
import com.code7.wordoftheworld.speech.ClipPlayer
import com.code7.wordoftheworld.speech.Pronouncer
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import java.io.File

class AppContainer(
    context: Context,
    bundledPack: PackSource = AssetPackSource(context, "content/pack.json"),
) {
    val json: Json =
        Json {
            ignoreUnknownKeys = true
        }

    val packRepository by lazy {
        PackRepository(bundledPack, Path(File(context.filesDir, "pack-cache.json").path), json)
    }
    val database by lazy { WotwDatabase.create(context) }
    val userRepository by lazy { UserRepository(database.userDao()) }
    val quizGenerator: QuizGenerator by lazy { SeededQuizGenerator() }

    /** Swapped to Room-backed store in #122. */
    val progressRepository: ProgressRepository by lazy { RoomProgressRepository(database.progressDao()) }
    val settingsRepository by lazy { SettingsRepository.create(context) }
    val pronouncer: Pronouncer by lazy { AndroidPronouncer(context) }
    val clipPlayer: ClipPlayer by lazy { AssetClipPlayer(context) }
    val httpClient by lazy { HttpClient(OkHttp) }
    val packUpdater by lazy {
        PackUpdater(
            httpClient,
            packRepository,
            settingsRepository,
            lastCheckFile = Path(File(context.cacheDir, "pack-last-check").path),
        )
    }
    val notificationScheduler by lazy { NotificationScheduler(context) }
    val notificationSync by lazy {
        NotificationSync(
            settingsRepository.notificationsEnabled,
            settingsRepository.notificationTime,
            schedule = { notificationScheduler.schedule(it) },
            cancel = { notificationScheduler.cancel() },
        )
    }
}
