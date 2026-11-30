package com.code7.wordoftheworld.ui.detail

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Makes the status bar icons white while in the composition, then restores what they were. */
@Composable
internal fun LightStatusBarIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        val controller =
            (view.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view) }
        val darkIconsBefore = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (darkIconsBefore != null) controller.isAppearanceLightStatusBars = darkIconsBefore
        }
    }
}
