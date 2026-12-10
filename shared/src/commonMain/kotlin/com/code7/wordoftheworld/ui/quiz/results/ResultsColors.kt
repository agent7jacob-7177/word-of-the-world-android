package com.code7.wordoftheworld.ui.quiz.results

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.code7.wordoftheworld.ui.theme.ContinentColors

private object ColorMix {
    const val MAX_BACKGROUND_LUMINANCE = 0.075f
    const val SHADE_STEP = 0.05f
    const val ACCENT_LIGHTNESS = 0.86f
    const val ACCENT_SATURATION = 0.85f
    const val GREY_CHROMA = 0.04f
    const val SEXTANT_DEGREES = 60f
    const val SEXTANTS = 6f
    const val GREEN_SEXTANT = 2f
    const val BLUE_SEXTANT = 4f
    const val FAINT = 0.15f
    const val CHIP_SHADE = 0.22f
    const val MUTED = 0.85f
    const val STAMP_FILL = 0.05f
}

/**
 * The screen is a deep continent gradient in both themes with white text. [mint] and [gold] are the two
 * accents of the design, taken from the colour scheme and lightened to be readable on the gradient.
 */
internal data class ResultsColors(
    val top: Color,
    val bottom: Color,
    val mint: Color,
    val gold: Color,
    val lavender: Color,
    val chip: Color,
    /** Text on a white button. */
    val onWhite: Color,
) {
    val background: Brush get() = Brush.verticalGradient(listOf(top, bottom))
    val text: Color get() = Color.White
    val muted: Color get() = Color.White.copy(alpha = ColorMix.MUTED)
    val faint: Color get() = Color.White.copy(alpha = ColorMix.FAINT)
    val stampFill: Color get() = gold.copy(alpha = ColorMix.STAMP_FILL)
}

internal fun resultsColors(
    continent: ContinentColors,
    scheme: ColorScheme,
): ResultsColors {
    val top = deep(continent.start, scheme.scrim)
    return ResultsColors(
        top = top,
        bottom = deep(continent.end, scheme.scrim),
        mint = accent(scheme.primary),
        gold = accent(scheme.tertiary),
        lavender = accent(scheme.secondary),
        chip = scheme.scrim.copy(alpha = ColorMix.CHIP_SHADE),
        onWhite = top,
    )
}

/** Shades [color] only as far as white text on it needs. */
private fun deep(
    color: Color,
    shade: Color,
): Color =
    generateSequence(color) { lerp(it, shade, ColorMix.SHADE_STEP) }
        .first { it.luminance() <= ColorMix.MAX_BACKGROUND_LUMINANCE }

/** A light, vivid colour with the hue of [color]; mixing with white would wash it out. Greys become white. */
private fun accent(color: Color): Color {
    val max = maxOf(color.red, color.green, color.blue)
    val chroma = max - minOf(color.red, color.green, color.blue)
    if (chroma < ColorMix.GREY_CHROMA) return Color.White
    val sextant =
        when (max) {
            color.red -> ((color.green - color.blue) / chroma).mod(ColorMix.SEXTANTS)
            color.green -> (color.blue - color.red) / chroma + ColorMix.GREEN_SEXTANT
            else -> (color.red - color.green) / chroma + ColorMix.BLUE_SEXTANT
        }
    return Color.hsl(
        hue = sextant * ColorMix.SEXTANT_DEGREES,
        saturation = ColorMix.ACCENT_SATURATION,
        lightness = ColorMix.ACCENT_LIGHTNESS,
    )
}
