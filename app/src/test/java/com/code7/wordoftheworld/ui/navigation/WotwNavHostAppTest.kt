package com.code7.wordoftheworld.ui.navigation

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Renders the real nav host with the real WotwApp container (no injected ViewModel). */
@RunWith(AndroidJUnit4::class)
class WotwNavHostAppTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun today_tab_builds_its_viewmodel_from_the_app_container() {
        compose.setContent { WotwNavHost() }
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText("Word #", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(compose.onAllNodesWithText("Word #", substring = true).fetchSemanticsNodes().isNotEmpty())
    }
}
