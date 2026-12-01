package com.code7.wordoftheworld.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.code7.wordoftheworld.ui.intro.WelcomeScreen
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Golden for the first-launch welcome (#133), captured after the intro animation settles. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class WelcomeScreenshotTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun welcome() = render("welcome_phone", darkTheme = false)

    @Test
    fun welcomeDark() = render("welcome_dark", darkTheme = true)

    private fun render(
        name: String,
        darkTheme: Boolean,
    ) {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setScreenshotContent(darkTheme) { WelcomeScreen(onStart = {}) }
        composeTestRule.mainClock.advanceTimeBy(SETTLE_MS)
        composeTestRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private companion object {
        const val SETTLE_MS = 4_000L
    }
}
