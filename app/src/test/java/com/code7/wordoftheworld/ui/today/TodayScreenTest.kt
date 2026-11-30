package com.code7.wordoftheworld.ui.today

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.ui.navigation.WotwNavHost
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TodayScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun navHost_startsOnToday() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                WotwNavHost()
            }
        }
        composeTestRule.onNodeWithText("Today screen").assertIsDisplayed()
    }
}
