package com.code7.wordoftheworld.screenshots

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import com.code7.wordoftheworld.data.pack.Pack
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.serialization.json.Json

private object Screenshots {
    const val DIR = "src/test/screenshots"
    const val MAP_TIMEOUT_MS = 10_000L
}

/** Sets [content] in the app theme. Dynamic colour is off so the goldens show the brand palette. */
internal fun ComposeContentTestRule.setScreenshotContent(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    setContent {
        WordOfTheWorldTheme(darkTheme = darkTheme, dynamicColor = false) {
            Surface(content = content)
        }
    }
}

/**
 * Records or verifies `src/test/screenshots/<name>.png`. Does nothing unless a Roborazzi Gradle task
 * (record, compare or verify) is running.
 */
internal fun ComposeContentTestRule.capture(name: String) {
    waitForIdle()
    onRoot().captureRoboImage("${Screenshots.DIR}/$name.png")
}

/** The map is parsed off the main thread; its description names [country] once the data has arrived. */
internal fun ComposeContentTestRule.waitForMap(country: String) {
    waitUntil(Screenshots.MAP_TIMEOUT_MS) {
        onAllNodes(hasContentDescription(country, substring = true))
            .fetchSemanticsNodes()
            .isNotEmpty()
    }
}

internal fun fixtureWord(id: String): Word {
    val stream =
        requireNotNull(object {}.javaClass.classLoader?.getResourceAsStream("pack-fixture.json")) {
            "pack-fixture.json not found on classpath"
        }
    val raw = stream.bufferedReader().use { it.readText() }
    return Json { ignoreUnknownKeys = true }
        .decodeFromString(Pack.serializer(), raw)
        .words
        .first { it.id == id }
}
