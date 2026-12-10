package com.code7.wordoftheworld.platform

import android.net.Uri
import com.code7.wordoftheworld.data.pack.Pack
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** [urlHost] replaced `android.net.Uri.getHost()` in shared code; both must agree. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UrlHostParityTest {
    @Test
    fun matchesAndroidUriForEdgeCases() {
        listOf(
            "https://en.wiktionary.org/wiki/komorebi",
            "https://de.wikipedia.org/wiki/Fernweh#Etymologie",
            "http://example.com:8080/path?q=1",
            "https://user:pw@example.com/x",
            "https://example.com",
            "https://example.com?x=1",
            "https://[2001:db8::1]:443/a",
            "mailto:someone@example.com",
            "not a url",
            "",
            "/relative/path",
            "https://",
        ).forEach { assertEquals(it, Uri.parse(it).host, urlHost(it)) }
    }

    @Test
    fun matchesAndroidUriForEverySourceInTheBundledPack() {
        val pack =
            Json { ignoreUnknownKeys = true }
                .decodeFromString(
                    Pack.serializer(),
                    File("src/commonMain/composeResources/files/content/pack.json").readText(),
                )
        val urls =
            Regex("\"(https?://[^\"]+)\"").findAll(Json.encodeToString(Pack.serializer(), pack)).map {
                it.groupValues[1]
            }
        urls.forEach { assertEquals(it, Uri.parse(it).host, urlHost(it)) }
    }
}
