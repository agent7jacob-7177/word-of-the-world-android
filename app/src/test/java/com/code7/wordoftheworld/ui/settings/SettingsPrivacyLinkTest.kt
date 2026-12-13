package com.code7.wordoftheworld.ui.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.code7.wordoftheworld.AppContainer
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Settings > About has a "Privacy policy" row that opens the published policy (task 1004). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class SettingsPrivacyLinkTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val viewModelStore = ViewModelStore()

    @After
    fun tearDown() {
        viewModelStore.clear()
    }

    @Test
    fun privacyRowOpensThePublishedPolicy() {
        val viewModel =
            ViewModelProvider.create(
                viewModelStore,
                settingsViewModelFactory(AppContainer(RuntimeEnvironment.getApplication())),
            )[SettingsViewModel::class]
        val opened = mutableListOf<String>()
        val uriHandler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }
        composeRule.setContent {
            WordOfTheWorldTheme {
                CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                    SettingsScreen(viewModel = viewModel)
                }
            }
        }
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Privacy policy"))
        composeRule.onNodeWithText("Privacy policy").performClick()
        assertEquals(listOf("https://agent7jacob.com/privacy/wordoftheworld"), opened)
    }
}
