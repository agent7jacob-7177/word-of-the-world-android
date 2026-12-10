package com.code7.wordoftheworld.data.pack

import com.code7.wordoftheworld.platform.TextFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path

fun interface PackSource {
    suspend fun read(): String

    companion object {
        fun cached(cacheFile: Path): PackSource = FilePackSource(cacheFile)
    }
}

class FilePackSource(
    private val file: Path,
) : PackSource {
    override suspend fun read(): String =
        withContext(Dispatchers.IO) {
            TextFiles.read(file)
        }
}
