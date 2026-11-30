package com.code7.wordoftheworld

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.code7.wordoftheworld.ui.navigation.WotwNavHost
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WordOfTheWorldTheme {
                WotwNavHost()
            }
        }
    }
}
