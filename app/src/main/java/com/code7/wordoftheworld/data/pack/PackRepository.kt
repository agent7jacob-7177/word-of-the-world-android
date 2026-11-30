package com.code7.wordoftheworld.data.pack

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class PackRepository(
    private val bundled: PackSource,
    private val cacheFile: File,
    private val json: Json,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val _pack = MutableStateFlow<Pack?>(null)
    val pack: StateFlow<Pack?> = _pack.asStateFlow()

    suspend fun load(): Boolean =
        withContext(io) {
            val bundledJson =
                try {
                    json.decodeFromString(Pack.serializer(), bundled.read())
                } catch (_: Exception) {
                    return@withContext false
                }

            if (cacheFile.exists() && cacheFile.length() > 0) {
                val cacheJson =
                    try {
                        json.decodeFromString(Pack.serializer(), cacheFile.readText())
                    } catch (_: Exception) {
                        null
                    }
                if (cacheJson != null && cacheJson.pack_version >= bundledJson.pack_version) {
                    _pack.value = cacheJson
                    return@withContext true
                }
            }

            _pack.value = bundledJson
            atomicWrite(cacheFile, json.encodeToString(Pack.serializer(), bundledJson))
            true
        }

    suspend fun install(rawJson: String): Boolean =
        withContext(io) {
            val incoming =
                try {
                    json.decodeFromString(Pack.serializer(), rawJson)
                } catch (_: Exception) {
                    return@withContext false
                }

            val current = _pack.value ?: return@withContext false
            if (incoming.pack_version <= current.pack_version) return@withContext false
            if (incoming.schedule.isEmpty()) return@withContext false

            _pack.value = incoming
            val written = atomicWrite(cacheFile, rawJson)
            written
        }

    private fun atomicWrite(
        file: File,
        content: String,
    ): Boolean {
        val tmp = File(file.absolutePath + ".tmp")
        try {
            tmp.writeText(content)
            return tmp.renameTo(file)
        } catch (_: Exception) {
            tmp.delete()
            return false
        }
    }
}
