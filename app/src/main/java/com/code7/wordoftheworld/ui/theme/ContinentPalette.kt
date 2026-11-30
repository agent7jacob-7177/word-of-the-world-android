package com.code7.wordoftheworld.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.code7.wordoftheworld.data.pack.Continent

/** Two-stop gradient per continent (docs/DESIGN_SYSTEM.md). White text on top passes WCAG AA for both stops. */
data class ContinentColors(
    val start: Color,
    val end: Color,
) {
    /** Diagonal gradient used by heroes and word cards. */
    val brush: Brush get() = Brush.linearGradient(listOf(start, end))

    /** Colour for dots/chips on light surfaces. */
    val accent: Color get() = start
}

object ContinentPalette {
    private val asia = ContinentColors(Color(0xFF0F7C6B), Color(0xFF2E3A8C))
    private val europe = ContinentColors(Color(0xFF3B3F9A), Color(0xFF8A3FA0))
    private val africa = ContinentColors(Color(0xFFB04A26), Color(0xFFC98A1E))
    private val oceania = ContinentColors(Color(0xFF14689A), Color(0xFF16877D))
    private val northAmerica = ContinentColors(Color(0xFFB53D27), Color(0xFF7B2E8E))
    private val southAmerica = ContinentColors(Color(0xFF8C3B1E), Color(0xFF2F7A3A))

    fun of(continent: Continent): ContinentColors =
        when (continent) {
            Continent.ASIA -> asia
            Continent.EUROPE -> europe
            Continent.AFRICA -> africa
            Continent.OCEANIA -> oceania
            Continent.NORTH_AMERICA -> northAmerica
            Continent.SOUTH_AMERICA -> southAmerica
        }
}
