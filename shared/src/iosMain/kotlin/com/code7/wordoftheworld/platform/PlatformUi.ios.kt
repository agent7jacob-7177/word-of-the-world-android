package com.code7.wordoftheworld.platform

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import platform.Foundation.NSBundle
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
actual fun rememberReduceMotion(): Boolean = remember { UIAccessibilityIsReduceMotionEnabled() }

// The status bar style follows the hosting view controller on iOS; Compose Multiplatform's controller
// already picks light or dark content from the system appearance.
@Composable
actual fun SystemBarIcons(darkTheme: Boolean) = Unit

@Composable
actual fun LightStatusBarIcons() = Unit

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
