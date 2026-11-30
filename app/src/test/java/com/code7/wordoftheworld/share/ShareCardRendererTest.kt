package com.code7.wordoftheworld.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.text.Layout
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.data.pack.EtymologyStage
import com.code7.wordoftheworld.ui.word.SampleKomorebi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareCardRendererTest {
    private val renderer = ShareCardRenderer(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun bitmapHasCardSize() {
        val bitmap = renderer.render(SampleKomorebi)

        assertEquals(1080, bitmap.width)
        assertEquals(1350, bitmap.height)
    }

    @Test
    fun bitmapIsNotBlank() {
        val pixels = renderer.render(SampleKomorebi).pixels()

        assertTrue(pixels.any { it != pixels.first() })
        // The gradient alone already varies, so also require the white text to have been drawn.
        assertTrue(pixels.any { it == Color.WHITE })
    }

    @Test
    fun shortWordUsesMaxSize() {
        assertEquals(ShareCardRenderer.MAX_WORD_SIZE, renderer.wordTextSize("ubuntu"), 0f)
    }

    @Test
    fun longWordShrinks() {
        val size = renderer.wordTextSize("Donaudampfschifffahrt")

        assertTrue(size < ShareCardRenderer.MAX_WORD_SIZE)
        assertTrue(size >= ShareCardRenderer.MIN_WORD_SIZE)
    }

    @Test
    fun hugeWordStopsAtMinSizeAndStillRenders() {
        val text = "Rindfleischetikettierungsüberwachungsaufgabenübertragungsgesetz".repeat(3)

        assertEquals(ShareCardRenderer.MIN_WORD_SIZE, renderer.wordTextSize(text), 0f)
        renderer.render(SampleKomorebi.copy(word = text, meaning = "meaning ".repeat(100)))
    }

    @Test
    fun rtlWordsLayOutRightToLeftAndRender() {
        listOf("سلام", "שלום", "محبت").forEach { text ->
            val layout = renderer.textLayout(text, renderer.textPaint(100f, Color.WHITE), 2)

            assertEquals(Layout.DIR_RIGHT_TO_LEFT, layout.getParagraphDirection(0))
            val bitmap = renderer.render(SampleKomorebi.copy(word = text))
            assertEquals(ShareCardRenderer.WIDTH, bitmap.width)
        }
    }

    @Test
    fun longEtymologyIsEllipsizedToTwoLines() {
        val layout = renderer.textLayout("origin ".repeat(80), renderer.textPaint(36f, Color.WHITE), 2)

        assertEquals(2, layout.lineCount)
        assertNotEquals(0, layout.getEllipsisCount(1))
    }

    @Test
    fun etymologyLinePrefersNoteAndFallsBackToForm() {
        val stage = EtymologyStage(stage = 1, form = "sedere", language = "Latin", era = "", note = "A note")

        assertEquals("A note", renderer.etymologyLine(SampleKomorebi.copy(etymology = listOf(stage))))
        assertEquals(
            "From sedere",
            renderer.etymologyLine(SampleKomorebi.copy(etymology = listOf(stage.copy(note = "")))),
        )
        assertEquals(null, renderer.etymologyLine(SampleKomorebi.copy(etymology = emptyList())))
    }

    private fun Bitmap.pixels(): IntArray =
        IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
}
