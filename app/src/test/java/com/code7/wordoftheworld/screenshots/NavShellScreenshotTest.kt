package com.code7.wordoftheworld.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import com.code7.wordoftheworld.ui.navigation.WotwNavHost
import com.code7.wordoftheworld.ui.quiz.turnAnimationsOff
import com.code7.wordoftheworld.ui.today.TodayViewModel
import kotlinx.datetime.LocalDate
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The adaptive navigation shell (task 1242) around the real nav host: the bottom bar on a phone, the
 * icon rail on a tablet held upright and the permanent sidebar on a tablet on its side. iOS simulators
 * can't be rotated headless, so the landscape golden is also the sidebar's visual check.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class NavShellScreenshotTest(
    private val suffix: String,
) {
    @get:Rule
    val rule = createComposeRule()

    @Before
    fun settle() {
        turnAnimationsOff()
    }

    @Test
    fun today() {
        rule.setScreenshotContent {
            WotwNavHost(
                todayUiState =
                    TodayViewModel.TodayUiState.Ready(
                        word = fixtureWord("komorebi-jpn"),
                        isFavorite = false,
                        date = LocalDate(2027, 2, 3),
                    ),
            )
        }
        rule.mainClock.advanceTimeBy(SETTLE_MS)
        rule.capture("nav_shell_today_$suffix")
    }

    private companion object {
        const val SETTLE_MS = 2_000L
    }
}

/** A phone: the bottom bar, unchanged. */
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class NavShellPhoneScreenshotTest : NavShellScreenshotTest("phone")

/** An 11" iPad held upright: the icon rail. */
@Config(sdk = [35], qualifiers = "w834dp-h1194dp-mdpi")
class NavShellTabletPortraitScreenshotTest : NavShellScreenshotTest("tablet_portrait")

/** An iPad Pro 13" or a large Android tablet on its side: the sidebar. */
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-mdpi")
class NavShellTabletLandscapeScreenshotTest : NavShellScreenshotTest("tablet_landscape")
