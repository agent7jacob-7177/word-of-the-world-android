package com.code7.wordoftheworld.ui.today

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Assert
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
    fun todayScreen_displaysAppName() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                TodayScreen()
            }
        }
        composeTestRule.onNodeWithText("Word of the World").assertIsDisplayed()
    }

    @Test
    fun todayScreen_displaysTagline() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                TodayScreen()
            }
        }
        composeTestRule.onNodeWithText("A new word from somewhere in the world, every day").assertIsDisplayed()
    }
}
