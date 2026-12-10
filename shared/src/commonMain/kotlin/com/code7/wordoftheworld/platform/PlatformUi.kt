package com.code7.wordoftheworld.platform

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

/**
 * True when the user turned animations off (Android: "Remove animations"; iOS: Reduce Motion).
 * Every quiz/passport animation must then jump straight to its end state.
 */
@Composable
expect fun rememberReduceMotion(): Boolean

/** Keeps the status and navigation bar icons readable when the app theme differs from the system's. */
@Composable
expect fun SystemBarIcons(darkTheme: Boolean)

/** Makes the status bar icons white while in the composition, then restores what they were. */
@Composable
expect fun LightStatusBarIcons()

/** Height of the screen in dp. */
@Composable
expect fun screenHeightDp(): Int

/** The app's version name, or "unknown". */
@Composable
expect fun appVersionName(): String

/** The wallpaper-based color scheme where the platform has one (Android 12+), else null. */
@Composable
expect fun dynamicColorScheme(darkTheme: Boolean): ColorScheme?
