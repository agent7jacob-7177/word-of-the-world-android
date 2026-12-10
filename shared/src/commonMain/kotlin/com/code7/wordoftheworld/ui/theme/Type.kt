package com.code7.wordoftheworld.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection

/** Text follows the direction of its content, so English stays left-to-right in a right-to-left layout. */
private fun TextStyle.followContent(): TextStyle = copy(textDirection = TextDirection.Content)

internal val AppTypography: Typography =
    Typography().run {
        copy(
            displayLarge = displayLarge.followContent(),
            displayMedium = displayMedium.followContent(),
            displaySmall = displaySmall.followContent(),
            headlineLarge = headlineLarge.followContent(),
            headlineMedium = headlineMedium.followContent(),
            headlineSmall = headlineSmall.followContent(),
            titleLarge = titleLarge.followContent(),
            titleMedium = titleMedium.followContent(),
            titleSmall = titleSmall.followContent(),
            bodyLarge = bodyLarge.followContent(),
            bodyMedium = bodyMedium.followContent(),
            bodySmall = bodySmall.followContent(),
            labelLarge = labelLarge.followContent(),
            labelMedium = labelMedium.followContent(),
            labelSmall = labelSmall.followContent(),
        )
    }
