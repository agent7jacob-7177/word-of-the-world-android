package com.code7.wordoftheworld

import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.pack.bundled
import com.code7.wordoftheworld.data.progress.RoomProgressRepository
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.update.PackUpdater
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.domain.quiz.ProgressRepository
import com.code7.wordoftheworld.domain.quiz.QuizGenerator
import com.code7.wordoftheworld.domain.quiz.SeededQuizGenerator
import com.code7.wordoftheworld.notify.DailyReminders
import com.code7.wordoftheworld.notify.NotificationSync
import com.code7.wordoftheworld.speech.ClipPlayer
import com.code7.wordoftheworld.speech.Pronouncer
import io.ktor.client.HttpClient
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json

/** What the shared app needs from the platform; the container calls each factory at most once, on first use. */
interface PlatformServices {
    /** Directory for files that must survive (Android `filesDir`). */
    val filesDir: String

    /** Directory for files the system may purge (Android `cacheDir`). */
    val cacheDir: String

    fun database(): WotwDatabase

    fun settings(): SettingsRepository

    fun pronouncer(): Pronouncer

    fun clipPlayer(): ClipPlayer

    fun httpClient(): HttpClient

    fun reminders(): DailyReminders
}

class AppContainer(
    platform: PlatformServices,
    bundledPack: PackSource = PackSource.bundled(),
) {
    val json: Json =
        Json {
            ignoreUnknownKeys = true
        }

    val packRepository by lazy {
        PackRepository(bundledPack, Path(platform.filesDir, "pack-cache.json"), json)
    }
    val database by lazy { platform.database() }
    val userRepository by lazy { UserRepository(database.userDao()) }
    val quizGenerator: QuizGenerator by lazy { SeededQuizGenerator() }

    /** Swapped to Room-backed store in #122. */
    val progressRepository: ProgressRepository by lazy { RoomProgressRepository(database.progressDao()) }
    val settingsRepository by lazy { platform.settings() }
    val pronouncer: Pronouncer by lazy { platform.pronouncer() }
    val clipPlayer: ClipPlayer by lazy { platform.clipPlayer() }
    val httpClient by lazy { platform.httpClient() }
    val packUpdater by lazy {
        PackUpdater(
            httpClient,
            packRepository,
            settingsRepository,
            lastCheckFile = Path(platform.cacheDir, "pack-last-check"),
        )
    }
    val reminders by lazy { platform.reminders() }
    val notificationSync by lazy {
        NotificationSync(
            settingsRepository.notificationsEnabled,
            settingsRepository.notificationTime,
            schedule = { reminders.schedule(it) },
            cancel = { reminders.cancel() },
        )
    }
}
