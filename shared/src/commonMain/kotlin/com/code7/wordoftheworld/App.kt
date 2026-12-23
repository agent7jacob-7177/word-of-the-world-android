package com.code7.wordoftheworld

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.settings.ThemeMode
import com.code7.wordoftheworld.platform.SystemBarIcons
import com.code7.wordoftheworld.ui.feedback.ProvideTouchFeedback
import com.code7.wordoftheworld.ui.intro.WelcomeScreen
import com.code7.wordoftheworld.ui.navigation.StartScreen
import com.code7.wordoftheworld.ui.navigation.WotwNavHost
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.launch

/**
 * The whole app: theme, the first-launch welcome, then the tabs. Hosted by MainActivity and MainViewController;
 * [startScreen] (iOS launch argument) opens a screen once the tabs are shown.
 */
@Composable
fun App(startScreen: StartScreen? = null) {
    val settings = appContainer().settingsRepository
    val themeMode by settings.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val dark = themeMode.isDark(isSystemInDarkTheme())
    WordOfTheWorldTheme(darkTheme = dark) {
        SystemBarIcons(dark)
        ProvideTouchFeedback { WelcomeGate(settings, startScreen) }
    }
}

/** Shows the welcome until it has been seen once, and nothing while that flag is still loading. */
@Composable
private fun WelcomeGate(
    settings: SettingsRepository,
    startScreen: StartScreen?,
) {
    val welcomeSeen by settings.welcomeSeen.collectAsStateWithLifecycle<Boolean?>(initialValue = null)
    val scope = rememberCoroutineScope()
    when (welcomeSeen) {
        true -> WotwNavHost(startScreen = startScreen)
        false -> WelcomeScreen(onStart = { scope.launch { settings.setWelcomeSeen() } })
        null -> Unit
    }
}
