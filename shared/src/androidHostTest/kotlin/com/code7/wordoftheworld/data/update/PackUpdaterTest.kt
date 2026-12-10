package com.code7.wordoftheworld.data.update

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.data.pack.PackSource
import com.code7.wordoftheworld.data.settings.SettingsRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class PackUpdaterTest {
    @Rule
    @JvmField
    val temporaryFolder = TemporaryFolder()

    private val fixture: String =
        checkNotNull(javaClass.classLoader?.getResource("pack-fixture.json")).readText()

    private lateinit var packRepository: PackRepository
    private lateinit var settings: SettingsRepository
    private lateinit var lastCheckFile: File
    private var now = TimeUnit.DAYS.toMillis(20_000)
    private val requests = mutableListOf<HttpRequestData>()

    @Before
    fun setUp() {
        val root = temporaryFolder.root
        packRepository =
            PackRepository(
                PackSource { fixture },
                Path(File(root, "pack-cache.json").path),
                Json {
                    ignoreUnknownKeys =
                        true
                },
            )
        settings =
            SettingsRepository(
                PreferenceDataStoreFactory.createWithPath(
                    produceFile = { File(root, "settings.preferences_pb").toOkioPath() },
                ),
            )
        lastCheckFile = File(root, "pack-last-check")
    }

    private fun packWithVersion(version: Int): String =
        fixture.replace("\"pack_version\": 1,", "\"pack_version\": $version,")

    private fun updater(handler: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): PackUpdater {
        val engine =
            MockEngine { request ->
                requests += request
                handler(request)
            }
        return PackUpdater(HttpClient(engine), packRepository, settings, clock = {
            now
        }, lastCheckFile = Path(lastCheckFile.path))
    }

    private fun MockRequestHandleScope.ok(
        body: String,
        etag: String = "\"v2\"",
    ): HttpResponseData = respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ETag, etag))

    @Test
    fun `newer pack is installed, emitted and its etag saved`() =
        runTest {
            packRepository.load()

            val result = updater { ok(packWithVersion(2)) }.checkForUpdate()

            assertEquals(PackUpdater.Result.Updated, result)
            assertEquals(2, packRepository.pack.value?.packVersion)
            assertEquals("\"v2\"", settings.packEtag.first())
            assertEquals(PackUpdater.DEFAULT_URL, requests.single().url.toString())
            assertNull(requests.single().headers[HttpHeaders.IfNoneMatch])
        }

    @Test
    fun `not modified sends the stored etag`() =
        runTest {
            packRepository.load()
            settings.setPackEtag("\"v1\"")

            val result = updater { respond("", HttpStatusCode.NotModified) }.checkForUpdate()

            assertEquals(PackUpdater.Result.NotModified, result)
            assertEquals("\"v1\"", requests.single().headers[HttpHeaders.IfNoneMatch])
            assertEquals(1, packRepository.pack.value?.packVersion)
        }

    @Test
    fun `second check within 24 hours is skipped unless forced`() =
        runTest {
            packRepository.load()
            val updater = updater { respond("", HttpStatusCode.NotModified) }
            updater.checkForUpdate()

            now += TimeUnit.HOURS.toMillis(24) - 1
            assertEquals(PackUpdater.Result.Skipped, updater.checkForUpdate())
            assertEquals(1, requests.size)

            assertEquals(PackUpdater.Result.NotModified, updater.checkForUpdate(force = true))
            assertEquals(2, requests.size)
        }

    @Test
    fun `check runs again after 24 hours or if the clock moved backwards`() =
        runTest {
            packRepository.load()
            val updater = updater { respond("", HttpStatusCode.NotModified) }
            updater.checkForUpdate()

            now += TimeUnit.HOURS.toMillis(24)
            assertEquals(PackUpdater.Result.NotModified, updater.checkForUpdate())

            now -= TimeUnit.HOURS.toMillis(1)
            assertEquals(PackUpdater.Result.NotModified, updater.checkForUpdate())
            assertEquals(3, requests.size)
        }

    @Test
    fun `network exception fails without throttling the next check`() =
        runTest {
            packRepository.load()
            val updater = updater { throw IOException("offline") }

            assertEquals(PackUpdater.Result.Failed("offline"), updater.checkForUpdate())
            assertEquals(PackUpdater.Result.Failed("offline"), updater.checkForUpdate())
            assertEquals(2, requests.size)
        }

    @Test
    fun `http error fails`() =
        runTest {
            packRepository.load()

            val result = updater { respond("", HttpStatusCode.NotFound) }.checkForUpdate()

            assertEquals(PackUpdater.Result.Failed("HTTP 404"), result)
            assertTrue(!lastCheckFile.exists())
        }

    @Test
    fun `lower version is rejected and its etag is not saved`() =
        runTest {
            packRepository.load()
            settings.setPackEtag("\"v1\"")

            val result = updater { ok(packWithVersion(0), etag = "\"v0\"") }.checkForUpdate()

            assertEquals(PackUpdater.Result.Failed("rejected"), result)
            assertEquals(1, packRepository.pack.value?.packVersion)
            assertEquals("\"v1\"", settings.packEtag.first())
        }
}
