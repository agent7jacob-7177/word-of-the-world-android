package com.code7.wordoftheworld.platform

import android.app.Activity
import android.os.Build
import android.provider.Settings
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
actual fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

@Composable
actual fun SystemBarIcons(darkTheme: Boolean) {
    val view = LocalView.current
    LaunchedEffect(view, darkTheme) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
}

@Composable
actual fun LightStatusBarIcons() {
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

@Composable
actual fun screenHeightDp(): Int = LocalConfiguration.current.screenHeightDp

@Composable
actual fun appVersionName(): String {
    val context = LocalContext.current
    return try {
        context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionName
            ?: "unknown"
    } catch (_: Exception) {
        "unknown"
    }
}

@Composable
actual fun dynamicColorScheme(darkTheme: Boolean): ColorScheme? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }
