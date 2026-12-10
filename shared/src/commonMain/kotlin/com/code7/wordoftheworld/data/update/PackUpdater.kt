package com.code7.wordoftheworld.data.update

import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.platform.TextFiles
import com.code7.wordoftheworld.platform.currentTimeMillis
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import kotlin.time.Duration.Companion.hours

/** Downloads a newer content pack, if one has been published, and installs it into [packRepository]. */
class PackUpdater(
    private val client: HttpClient,
    private val packRepository: PackRepository,
    private val settings: SettingsRepository,
    private val url: String = DEFAULT_URL,
    private val clock: () -> Long = ::currentTimeMillis,
    private val lastCheckFile: Path,
) {
    sealed interface Result {
        data object Updated : Result

        data object NotModified : Result

        data object Skipped : Result

        data class Failed(
            val reason: String,
        ) : Result
    }

    /**
     * Checks the server at most once every 24 hours unless [force] is set. A check counts once the
     * server answers with 200 or 304, so network and HTTP errors are retried on the next call.
     * Failures are returned as [Result.Failed]; only coroutine cancellation is thrown.
     */
    suspend fun checkForUpdate(force: Boolean = false): Result =
        withContext(Dispatchers.IO) {
            try {
                if (!force && checkedRecently()) Result.Skipped else fetch()
            } catch (e: CancellationException) {
                throw e
            } catch (expected: Exception) {
                Result.Failed(expected.message ?: expected::class.simpleName.orEmpty())
            }
        }

    private suspend fun fetch(): Result {
        val etag = settings.packEtag.first()
        val response =
            client.get(url) {
                if (etag != null) header(HttpHeaders.IfNoneMatch, etag)
            }
        return when (response.status) {
            HttpStatusCode.NotModified -> {
                recordCheck()
                Result.NotModified
            }

            HttpStatusCode.OK -> {
                install(response)
            }

            else -> {
                Result.Failed("HTTP ${response.status.value}")
            }
        }
    }

    private suspend fun install(response: HttpResponse): Result {
        val body = response.bodyAsText()
        recordCheck()
        if (!packRepository.install(body)) return Result.Failed("rejected")
        // Saved only after a successful install, so a rejected body is never reported as "not modified".
        settings.setPackEtag(response.headers[HttpHeaders.ETag])
        return Result.Updated
    }

    private fun checkedRecently(): Boolean {
        val lastCheck =
            lastCheckFile
                .takeIf { TextFiles.exists(it) }
                ?.let { TextFiles.read(it) }
                ?.trim()
                ?.toLongOrNull() ?: return false
        // A negative age means the device clock moved backwards; check again rather than wait.
        return clock() - lastCheck in 0 until CHECK_INTERVAL_MILLIS
    }

    /** Best effort: if the timestamp can't be written, the next call simply checks again. */
    private fun recordCheck() {
        runCatching { TextFiles.write(lastCheckFile, clock().toString()) }
    }

    companion object {
        const val DEFAULT_URL = "https://agent7jacob-7177.github.io/word-of-the-world-android/content/v1/pack.json"
        private val CHECK_INTERVAL_MILLIS = 24.hours.inWholeMilliseconds
    }
}
