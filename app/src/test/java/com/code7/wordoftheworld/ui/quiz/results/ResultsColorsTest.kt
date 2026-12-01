package com.code7.wordoftheworld.ui.quiz.results

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.ui.theme.ContinentPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultsColorsTest {
    @Test
    fun `text is readable on every continent in both themes`() {
        val schemes = listOf(lightColorScheme(), darkColorScheme())
        schemes.forEach { scheme -> Continent.entries.forEach { assertReadable(it, scheme) } }
    }

    @Test
    fun `timeline progress is clamped to its step`() {
        assertEquals(0f, ResultsTimeline.progress(0f, 500, 1_000), 0f)
        assertEquals(0.5f, ResultsTimeline.progress(1_000f, 500, 1_000), 0f)
        assertEquals(1f, ResultsTimeline.progress(9_000f, 500, 1_000), 0f)
    }

    private fun assertReadable(
        continent: Continent,
        scheme: ColorScheme,
    ) {
        val colors = resultsColors(ContinentPalette.of(continent), scheme)
        listOf(colors.top, colors.bottom).forEach { background ->
            listOf(colors.text, colors.muted, colors.mint, colors.gold).forEach { text ->
                val ratio = contrast(text.compositeOver(background), background)
                assertTrue("$continent: $ratio", ratio >= AA_CONTRAST)
            }
            val stampRatio = contrast(colors.gold, colors.stampFill.compositeOver(background))
            assertTrue("$continent stamp: $stampRatio", stampRatio >= AA_CONTRAST)
        }
        assertTrue(contrast(colors.onWhite, Color.White) >= AA_CONTRAST)
    }

    private fun contrast(
        a: Color,
        b: Color,
    ): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private companion object {
        const val AA_CONTRAST = 4.5f
    }
}
