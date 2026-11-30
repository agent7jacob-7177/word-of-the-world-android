package com.code7.wordoftheworld.data.pack

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

fun interface PackSource {
    suspend fun read(): String

    companion object {
        fun bundled(context: Context): PackSource = AssetPackSource(context, "content/pack.json")

        fun cached(cacheFile: File): PackSource = FilePackSource(cacheFile)
    }
}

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

class FilePackSource(
    private val file: File,
) : PackSource {
    override suspend fun read(): String =
        withContext(Dispatchers.IO) {
            file.readText()
        }
}
