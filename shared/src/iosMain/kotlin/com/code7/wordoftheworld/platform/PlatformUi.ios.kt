package com.code7.wordoftheworld.platform

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import platform.Foundation.NSBundle
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
actual fun rememberReduceMotion(): Boolean = remember { UIAccessibilityIsReduceMotionEnabled() }

// The app theme can differ from the system appearance, so the style is set explicitly (see IosStatusBar).
@Composable
actual fun SystemBarIcons(darkTheme: Boolean) {
    SideEffect { IosStatusBar.setDarkTheme(darkTheme) }
}

@Composable
actual fun LightStatusBarIcons() {
    DisposableEffect(Unit) {
        IosStatusBar.requestLight()
        onDispose { IosStatusBar.releaseLight() }
    }
}

@Composable
actual fun screenHeightDp(): Int {
    val heightPx = LocalWindowInfo.current.containerSize.height
    val density = LocalDensity.current.density
    return (heightPx / density).toInt()
}

@Composable
actual fun appVersionName(): String =
    remember {
        NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "unknown"
    }

@Composable
actual fun dynamicColorScheme(darkTheme: Boolean): ColorScheme? = null
