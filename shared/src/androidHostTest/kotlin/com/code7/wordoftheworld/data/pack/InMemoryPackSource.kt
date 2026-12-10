package com.code7.wordoftheworld.data.pack

import java.io.File

/** PackSource that reads from a file on disk; used in tests. */
class InMemoryPackSource(
    private val file: File,
) : PackSource {
    override suspend fun read(): String = file.readText()
}
