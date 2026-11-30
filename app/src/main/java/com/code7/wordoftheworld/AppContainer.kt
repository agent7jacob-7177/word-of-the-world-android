package com.code7.wordoftheworld

import android.content.Context
import kotlinx.serialization.json.Json

class AppContainer(
    @Suppress("UnusedPrivateProperty") context: Context,
) {
    val json: Json =
        Json {
            ignoreUnknownKeys = true
        }
}
