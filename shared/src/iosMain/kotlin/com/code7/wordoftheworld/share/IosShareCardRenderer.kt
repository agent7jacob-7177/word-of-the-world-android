package com.code7.wordoftheworld.share

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.skiaCanvas
import com.code7.wordoftheworld.data.pack.Word
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.FontStyle
import org.jetbrains.skia.Image
import org.jetbrains.skia.paragraph.Alignment
import org.jetbrains.skia.paragraph.FontCollection
import org.jetbrains.skia.paragraph.Paragraph
import org.jetbrains.skia.paragraph.ParagraphBuilder
import org.jetbrains.skia.paragraph.ParagraphStyle
import org.jetbrains.skia.paragraph.TextStyle
import kotlin.math.ceil
import androidx.compose.ui.graphics.Color as ComposeColor

/** The card's localized texts; Compose resources are read asynchronously, so they are resolved first. */
class IosShareCardStrings(
    val appName: String,
    val sources: String,
    private val from: suspend (String) -> String,
    private val languageCountry: suspend (String, String) -> String,
) {
    /** The per-word lines, worded as on Android's card. */
    suspend fun resolve(word: Word): ShareCardLines {
        val country = word.regions.firstOrNull()?.name
        val language = if (country.isNullOrBlank()) word.language.name else languageCountry(word.language.name, country)
        val stage = word.etymology.firstOrNull()
        val etymology = stage?.note?.ifBlank { stage.form.takeIf { it.isNotBlank() }?.let { from(it) } }
        return ShareCardLines(appName, sources, language, etymology)
    }
}

class ShareCardLines(
    val appName: String,
    val sources: String,
    val language: String,
    val etymology: String?,
)

/**
 * Draws a word as a 1080 x 1350 PNG with Skia, mirroring the Android `ShareCardRenderer` (same layout,
 * sizes and colours; system fonts fall back per script).
 */
object IosShareCardRenderer {
    private const val WIDTH = 1080
    private const val HEIGHT = 1350
    private const val MAX_WORD_SIZE = 200f
    private const val MIN_WORD_SIZE = 64f
    private const val MARGIN = 90
    private const val CONTENT_WIDTH = WIDTH - 2 * MARGIN
    private const val FOOTER_TOP = 1150
    private const val WORD_SIZE_STEP = 4f
    private const val WORD_MAX_LINES = 2
    private const val MEANING_MAX_LINES = 4
    private const val LANGUAGE_MAX_LINES = 2
    private const val ETYMOLOGY_MAX_LINES = 2
    private const val TRANSLITERATION_SIZE = 56f
    private const val MEANING_SIZE = 52f
    private const val LANGUAGE_SIZE = 40f
    private const val ETYMOLOGY_SIZE = 36f
    private const val BRAND_SIZE = 40f
    private const val SOURCES_SIZE = 28f
    private const val SMALL_GAP = 12
    private const val MEDIUM_GAP = 32
    private const val LARGE_GAP = 56
    private val GRADIENT_START_COLOR = Color.makeRGB(24, 40, 90)
    private val GRADIENT_END_COLOR = Color.makeRGB(112, 40, 92)
    private val SECONDARY_TEXT_COLOR = Color.makeARGB(215, 255, 255, 255)

    private val fonts by lazy { FontCollection().setDefaultFontManager(FontMgr.default) }

    fun renderPng(
        word: Word,
        lines: ShareCardLines,
    ): ByteArray {
        val bitmap = ImageBitmap(WIDTH, HEIGHT)
        val composeCanvas =
            androidx.compose.ui.graphics
                .Canvas(bitmap)
        composeCanvas.drawRect(
            Rect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat()),
            androidx.compose.ui.graphics.Paint().apply {
                shader =
                    LinearGradientShader(
                        from = Offset.Zero,
                        to = Offset(WIDTH.toFloat(), HEIGHT.toFloat()),
                        colors = listOf(ComposeColor(GRADIENT_START_COLOR), ComposeColor(GRADIENT_END_COLOR)),
                    )
            },
        )
        val canvas = composeCanvas.skiaCanvas
        drawBlocks(canvas, bodyBlocks(word, lines), top = 0, bottom = FOOTER_TOP)
        drawBlocks(canvas, footerBlocks(lines), top = FOOTER_TOP, bottom = HEIGHT - MARGIN / 2)
        val image = Image.makeFromBitmap(bitmap.asSkiaBitmap())
        return checkNotNull(image.encodeToData(EncodedImageFormat.PNG)) { "PNG encoding failed" }.bytes
    }

    private fun bodyBlocks(
        word: Word,
        lines: ShareCardLines,
    ): List<Block> =
        buildList {
            add(Block(paragraph(word.word, wordTextSize(word.word), Color.WHITE, bold = true, WORD_MAX_LINES), 0))
            if (word.transliteration.isNotBlank() && word.transliteration != word.word) {
                add(
                    Block(
                        paragraph(word.transliteration, TRANSLITERATION_SIZE, SECONDARY_TEXT_COLOR, false, 1),
                        SMALL_GAP,
                    ),
                )
            }
            add(Block(paragraph(word.meaning, MEANING_SIZE, Color.WHITE, false, MEANING_MAX_LINES), LARGE_GAP))
            add(
                Block(
                    paragraph(lines.language, LANGUAGE_SIZE, SECONDARY_TEXT_COLOR, true, LANGUAGE_MAX_LINES),
                    LARGE_GAP,
                ),
            )
            lines.etymology?.let {
                add(Block(paragraph(it, ETYMOLOGY_SIZE, SECONDARY_TEXT_COLOR, false, ETYMOLOGY_MAX_LINES), MEDIUM_GAP))
            }
        }

    private fun footerBlocks(lines: ShareCardLines): List<Block> =
        listOf(
            Block(paragraph(lines.appName, BRAND_SIZE, Color.WHITE, true, 1), 0),
            Block(paragraph(lines.sources, SOURCES_SIZE, SECONDARY_TEXT_COLOR, false, 2), SMALL_GAP),
        )

    /** Largest size, between [MIN_WORD_SIZE] and [MAX_WORD_SIZE], at which [text] fits on one line. */
    private fun wordTextSize(text: String): Float {
        var size = MAX_WORD_SIZE
        while (size > MIN_WORD_SIZE && paragraph(text, size, Color.WHITE, true, 1).maxIntrinsicWidth > CONTENT_WIDTH) {
            size = (size - WORD_SIZE_STEP).coerceAtLeast(MIN_WORD_SIZE)
        }
        return size
    }

    private fun paragraph(
        text: String,
        size: Float,
        color: Int,
        bold: Boolean,
        maxLines: Int,
    ): Paragraph {
        val textStyle =
            TextStyle()
                .setFontSize(size)
                .setColor(color)
                .setFontStyle(if (bold) FontStyle.BOLD else FontStyle.NORMAL)
        val style =
            ParagraphStyle().apply {
                alignment = Alignment.CENTER
                maxLinesCount = maxLines
                ellipsis = "…"
                this.textStyle = textStyle
            }
        return ParagraphBuilder(style, fonts).addText(text).build().apply { layout(CONTENT_WIDTH.toFloat()) }
    }

    /** Draws [blocks] as a stack centred vertically between [top] and [bottom]. */
    private fun drawBlocks(
        canvas: Canvas,
        blocks: List<Block>,
        top: Int,
        bottom: Int,
    ) {
        val stackHeight = blocks.sumOf { it.gapAbove + ceil(it.paragraph.height).toInt() }
        var y = top + ceil((bottom - top - stackHeight) / 2f).toInt()
        blocks.forEach { block ->
            y += block.gapAbove
            block.paragraph.paint(canvas, MARGIN.toFloat(), y.toFloat())
            y += ceil(block.paragraph.height).toInt()
        }
    }

    private class Block(
        val paragraph: Paragraph,
        val gapAbove: Int,
    )
}
