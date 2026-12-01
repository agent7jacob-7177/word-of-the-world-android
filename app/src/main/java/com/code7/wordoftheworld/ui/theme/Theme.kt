package com.code7.wordoftheworld.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Brand colours from the design mockups (docs/design): deep green primary, slate-blue secondary and a warm
 * terracotta tertiary on a cool off-white. Every role is set so nothing falls back to the Material baseline purple.
 */
private val LightColorScheme =
    lightColorScheme(
        primary = Color(0xFF00694F),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFB8F0D6),
        onPrimaryContainer = Color(0xFF002117),
        inversePrimary = Color(0xFF8CD5B6),
        secondary = Color(0xFF4F578A),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDFE1FF),
        onSecondaryContainer = Color(0xFF0A1142),
        tertiary = Color(0xFFB4532F),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDBCF),
        onTertiaryContainer = Color(0xFF3A0B00),
        background = Color(0xFFF7F5FA),
        onBackground = Color(0xFF1B1B1F),
        surface = Color(0xFFF7F5FA),
        onSurface = Color(0xFF1B1B1F),
        surfaceVariant = Color(0xFFE1E2EC),
        onSurfaceVariant = Color(0xFF44464F),
        surfaceTint = Color(0xFF00694F),
        inverseSurface = Color(0xFF303034),
        inverseOnSurface = Color(0xFFF2F0F4),
        outline = Color(0xFF75777F),
        outlineVariant = Color(0xFFC5C6D0),
        surfaceBright = Color(0xFFF7F5FA),
        surfaceDim = Color(0xFFDBD9DE),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF3F1F6),
        surfaceContainer = Color(0xFFEDEBF1),
        surfaceContainerHigh = Color(0xFFE7E5EB),
        surfaceContainerHighest = Color(0xFFE2E0E5),
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFF8CD5B6),
        onPrimary = Color(0xFF003828),
        primaryContainer = Color(0xFF005139),
        onPrimaryContainer = Color(0xFFB8F0D6),
        inversePrimary = Color(0xFF00694F),
        secondary = Color(0xFFC0C5FF),
        onSecondary = Color(0xFF20285A),
        secondaryContainer = Color(0xFF373F71),
        onSecondaryContainer = Color(0xFFDFE1FF),
        tertiary = Color(0xFFFFB59C),
        onTertiary = Color(0xFF5A1B05),
        tertiaryContainer = Color(0xFF7B3118),
        onTertiaryContainer = Color(0xFFFFDBCF),
        background = Color(0xFF121316),
        onBackground = Color(0xFFE4E2E6),
        surface = Color(0xFF121316),
        onSurface = Color(0xFFE4E2E6),
        surfaceVariant = Color(0xFF44464F),
        onSurfaceVariant = Color(0xFFC5C6D0),
        surfaceTint = Color(0xFF8CD5B6),
        inverseSurface = Color(0xFFE4E2E6),
        inverseOnSurface = Color(0xFF303034),
        outline = Color(0xFF8F9099),
        outlineVariant = Color(0xFF44464F),
        surfaceBright = Color(0xFF38393C),
        surfaceDim = Color(0xFF121316),
        surfaceContainerLowest = Color(0xFF0D0E11),
        surfaceContainerLow = Color(0xFF1B1B1F),
        surfaceContainer = Color(0xFF1F1F23),
        surfaceContainerHigh = Color(0xFF292A2D),
        surfaceContainerHighest = Color(0xFF343538),
    )

@Composable
fun WordOfTheWorldTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Off by default: the designs and the continent palette are built around the brand colours.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme: ColorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> {
                DarkColorScheme
            }

            else -> {
                LightColorScheme
            }
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
