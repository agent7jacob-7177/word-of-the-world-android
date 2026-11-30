package com.code7.wordoftheworld.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Robolectric has no status bar, so the full-bleed word page is checked with a made-up inset. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ExtendUnderStatusBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun destination_reaches_the_top_and_stays_clickable_above_its_slot() {
        var clicks = 0
        composeRule.setContent {
            NavHost(rememberNavController(), startDestination = "page", Modifier.padding(top = 60.dp)) {
                composable("page") {
                    Box(Modifier.extendUnderStatusBar(60.dp).fillMaxSize().testTag("page")) {
                        TextButton(onClick = { clicks++ }) { Text("Back") }
                    }
                }
            }
        }

        composeRule.onNodeWithTag("page").assertTopPositionInRootIsEqualTo(0.dp)
        composeRule.onNodeWithText("Back").assertIsDisplayed()
        // A real touch, so that hit testing is covered too.
        composeRule.onNodeWithText("Back").performTouchInput {
            down(center)
            up()
        }
        composeRule.waitForIdle()

        assertEquals(1, clicks)
    }
}
