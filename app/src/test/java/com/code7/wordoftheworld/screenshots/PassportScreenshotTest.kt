package com.code7.wordoftheworld.screenshots

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.code7.wordoftheworld.ui.map.MapRepository
import com.code7.wordoftheworld.ui.passport.PassportContent
import com.code7.wordoftheworld.ui.passport.PassportUiState
import com.code7.wordoftheworld.ui.passport.readyState
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Goldens for the passport (#125), captured after the entrance animations settle. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PassportScreenshotTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun passport() = render("passport_phone", darkTheme = false)

    @Test
    fun passportDark() = render("passport_dark", darkTheme = true)

    @Test
    fun passportEmpty() = render("passport_empty", darkTheme = false, readyState(emptyList(), xp = 0, streak = 0))

    @Test
    fun passportEmptyDark() =
        render("passport_empty_dark", darkTheme = true, readyState(emptyList(), xp = 0, streak = 0))

    private fun render(
        name: String,
        darkTheme: Boolean,
        state: PassportUiState.Ready = readyState(),
    ) {
        // Parsed once up front, so the map is there from the first frame.
        runBlocking { MapRepository().load(ApplicationProvider.getApplicationContext<Context>().assets) }
        composeTestRule.setScreenshotContent(darkTheme) {
            PassportContent(state, onOpenWord = {}, favorites = {})
        }
        composeTestRule.mainClock.advanceTimeBy(ENTRANCE_MS)
        composeTestRule.capture(name)
    }

    private companion object {
        const val ENTRANCE_MS = 4_000L
    }
}
