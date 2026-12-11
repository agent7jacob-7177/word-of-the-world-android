package com.code7.wordoftheworld

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Test tags double as Android resource ids, which is how the Maestro flows in .maestro/ find elements.
            // iOS exposes them as accessibility identifiers without this.
            Box(Modifier.semantics { testTagsAsResourceId = true }, propagateMinConstraints = true) { App() }
        }
    }
}
