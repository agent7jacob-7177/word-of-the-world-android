package com.code7.wordoftheworld.data.pack

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun PackSource.Companion.bundled(context: Context): PackSource = AssetPackSource(context, "content/pack.json")

class AssetPackSource(
    private val context: Context,
    private val path: String,
) : PackSource {
    override suspend fun read(): String =
        withContext(Dispatchers.IO) {
            context.assets
                .open(path)
                .bufferedReader()
                .readText()
        }
}
