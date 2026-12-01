package com.code7.wordoftheworld

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.data.settings.ThemeMode
import com.code7.wordoftheworld.ui.intro.WelcomeScreen
import com.code7.wordoftheworld.ui.navigation.WotwNavHost
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings = (application as WotwApp).container.settingsRepository
            val themeMode by settings.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val dark = themeMode.isDark(isSystemInDarkTheme())
            WordOfTheWorldTheme(darkTheme = dark) {
                SystemBarIcons(dark)
                WelcomeGate(settings)
            }
        }
    }
}

/** Keeps the status and navigation bar icons readable when the app theme differs from the system's. */
@Composable
private fun SystemBarIcons(darkTheme: Boolean) {
    val view = LocalView.current
    LaunchedEffect(view, darkTheme) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
}

/** Shows the welcome until it has been seen once, and nothing while that flag is still loading. */
@Composable
private fun WelcomeGate(settings: SettingsRepository) {
    val welcomeSeen by settings.welcomeSeen.collectAsStateWithLifecycle<Boolean?>(initialValue = null)
    val scope = rememberCoroutineScope()
    when (welcomeSeen) {
        true -> WotwNavHost()
        false -> WelcomeScreen(onStart = { scope.launch { settings.setWelcomeSeen() } })
        null -> Unit
    }
}
