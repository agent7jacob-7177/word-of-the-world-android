package com.code7.wordoftheworld

import android.content.Context
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.user.UserRepository
import com.code7.wordoftheworld.data.user.WotwDatabase
import com.code7.wordoftheworld.speech.AndroidPronouncer
import com.code7.wordoftheworld.speech.Pronouncer
import kotlinx.serialization.json.Json

class AppContainer(
    @Suppress("UnusedPrivateProperty") context: Context,
) {
    val json: Json =
        Json {
            ignoreUnknownKeys = true
        }

    val database by lazy { WotwDatabase.create(context) }
    val userRepository by lazy { UserRepository(database.userDao()) }
    val settingsRepository by lazy { SettingsRepository.create(context) }
    val pronouncer: Pronouncer by lazy { AndroidPronouncer(context) }
}
