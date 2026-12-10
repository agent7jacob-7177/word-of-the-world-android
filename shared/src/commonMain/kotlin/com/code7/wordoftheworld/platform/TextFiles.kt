package com.code7.wordoftheworld.platform

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

/** Small text-file helpers over kotlinx-io, replacing `java.io.File` in shared code. */
internal object TextFiles {
    fun exists(path: Path): Boolean = SystemFileSystem.exists(path)

    fun size(path: Path): Long = SystemFileSystem.metadataOrNull(path)?.size ?: 0L

    fun read(path: Path): String = SystemFileSystem.source(path).buffered().use { it.readString() }

    fun write(
        path: Path,
        content: String,
    ) {
        SystemFileSystem.sink(path).buffered().use { it.writeString(content) }
    }

    fun delete(path: Path) {
        SystemFileSystem.delete(path, mustExist = false)
    }

    /** Writes [content] to a sibling temp file and renames it over [path]; false if either step fails. */
    fun atomicWrite(
        path: Path,
        content: String,
    ): Boolean {
        val tmp = Path("$path.tmp")
        return try {
            write(tmp, content)
            SystemFileSystem.atomicMove(tmp, path)
            true
        } catch (_: Exception) {
            runCatching { delete(tmp) }
            false
        }
    }
}
