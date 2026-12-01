package com.code7.wordoftheworld

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.code7.wordoftheworld.data.settings.SettingsRepository
import com.code7.wordoftheworld.ui.intro.WelcomeScreen
import com.code7.wordoftheworld.ui.navigation.WotwNavHost
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WordOfTheWorldTheme {
                WelcomeGate((application as WotwApp).container.settingsRepository)
            }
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
