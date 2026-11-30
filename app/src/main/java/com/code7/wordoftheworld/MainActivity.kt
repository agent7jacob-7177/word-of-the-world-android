package com.code7.wordoftheworld

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import com.code7.wordoftheworld.ui.today.TodayScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WordOfTheWorldTheme {
                TodayScreen(modifier = Modifier.fillMaxSize())
            }
        }
    }
}
