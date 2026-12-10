package com.code7.wordoftheworld.data.pack

import com.code7.wordoftheworld.platform.TextFiles
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json

class PackRepository(
    private val bundled: PackSource,
    private val cacheFile: Path,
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

            if (TextFiles.exists(cacheFile) && TextFiles.size(cacheFile) > 0) {
                val cacheJson =
                    try {
                        json.decodeFromString(Pack.serializer(), TextFiles.read(cacheFile))
                    } catch (_: Exception) {
                        null
                    }
                if (cacheJson != null && cacheJson.packVersion >= bundledJson.packVersion) {
                    _pack.value = cacheJson
                    return@withContext true
                }
            }

            _pack.value = bundledJson
            TextFiles.atomicWrite(cacheFile, json.encodeToString(Pack.serializer(), bundledJson))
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
            if (incoming.packVersion <= current.packVersion) return@withContext false
            if (incoming.schedule.isEmpty()) return@withContext false

            _pack.value = incoming
            val written = TextFiles.atomicWrite(cacheFile, rawJson)
            written
        }
}
