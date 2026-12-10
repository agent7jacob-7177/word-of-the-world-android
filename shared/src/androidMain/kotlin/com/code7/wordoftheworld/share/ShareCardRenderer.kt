package com.code7.wordoftheworld.share

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.app_name
import com.code7.wordoftheworld.resources.share_card_from_fmt
import com.code7.wordoftheworld.resources.share_card_language_country_fmt
import com.code7.wordoftheworld.resources.share_card_sources
import org.jetbrains.compose.resources.getString
import kotlin.math.ceil

/** The card's localized texts, resolved up front because Compose resources are read asynchronously. */
class ShareCardStrings(
    val appName: String,
    val sources: String,
    private val fromTemplate: String,
    private val languageCountryTemplate: String,
) {
    fun from(form: String): String = fromTemplate.replace("%1\$s", form)

    fun languageCountry(
        language: String,
        country: String,
    ): String = languageCountryTemplate.replace("%1\$s", language).replace("%2\$s", country)

    companion object {
        suspend fun load(): ShareCardStrings =
            ShareCardStrings(
                appName = getString(Res.string.app_name),
                sources = getString(Res.string.share_card_sources),
                fromTemplate = getString(Res.string.share_card_from_fmt),
                languageCountryTemplate = getString(Res.string.share_card_language_country_fmt),
            )
    }
}

/**
 * Draws a word as a [WIDTH] x [HEIGHT] image card with the platform Canvas.
 *
 * All text uses the default [Typeface], which falls back to a suitable system font per script, and is laid out
 * with a first-strong direction heuristic so right-to-left scripts read correctly.
 */
class ShareCardRenderer(
    private val strings: ShareCardStrings,
) {
    fun render(word: Word): Bitmap {
        val bitmap = createBitmap(WIDTH, HEIGHT)
        val canvas = Canvas(bitmap)
        drawBackground(canvas)
        drawBlocks(canvas, bodyBlocks(word), top = 0, bottom = FOOTER_TOP)
        drawBlocks(canvas, footerBlocks(), top = FOOTER_TOP, bottom = HEIGHT - MARGIN / 2)
        return bitmap
    }

    /** Largest size, between [MIN_WORD_SIZE] and [MAX_WORD_SIZE], at which [text] fits on one line. */
    internal fun wordTextSize(text: String): Float {
        val paint = textPaint(MAX_WORD_SIZE, Color.WHITE, bold = true)
        var size = MAX_WORD_SIZE
        while (size > MIN_WORD_SIZE && Layout.getDesiredWidth(text, paint) > CONTENT_WIDTH) {
            size = (size - WORD_SIZE_STEP).coerceAtLeast(MIN_WORD_SIZE)
            paint.textSize = size
        }
        return size
    }

    internal fun textLayout(
        text: String,
        paint: TextPaint,
        maxLines: Int,
    ): StaticLayout =
        StaticLayout.Builder
            .obtain(text, 0, text.length, paint, CONTENT_WIDTH)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setEllipsizedWidth(CONTENT_WIDTH)
            .build()

    internal fun textPaint(
        size: Float,
        color: Int,
        bold: Boolean = false,
    ): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

    internal fun etymologyLine(word: Word): String? {
        val stage = word.etymology.firstOrNull() ?: return null
        return stage.note.ifBlank {
            stage.form.takeIf { it.isNotBlank() }?.let(strings::from)
        }
    }

    private fun languageLine(word: Word): String {
        val country = word.regions.firstOrNull()?.name
        return if (country.isNullOrBlank()) {
            word.language.name
        } else {
            strings.languageCountry(word.language.name, country)
        }
    }

    private fun bodyBlocks(word: Word): List<Block> =
        buildList {
            val wordPaint = textPaint(wordTextSize(word.word), Color.WHITE, bold = true)
            add(Block(textLayout(word.word, wordPaint, WORD_MAX_LINES), gapAbove = 0))
            if (word.transliteration.isNotBlank() && word.transliteration != word.word) {
                val paint = textPaint(TRANSLITERATION_SIZE, SECONDARY_TEXT_COLOR)
                add(Block(textLayout(word.transliteration, paint, 1), SMALL_GAP))
            }
            val meaningPaint = textPaint(MEANING_SIZE, Color.WHITE)
            add(Block(textLayout(word.meaning, meaningPaint, MEANING_MAX_LINES), LARGE_GAP))
            val languagePaint = textPaint(LANGUAGE_SIZE, SECONDARY_TEXT_COLOR, bold = true)
            add(Block(textLayout(languageLine(word), languagePaint, LANGUAGE_MAX_LINES), LARGE_GAP))
            etymologyLine(word)?.let {
                val paint = textPaint(ETYMOLOGY_SIZE, SECONDARY_TEXT_COLOR)
                add(Block(textLayout(it, paint, ETYMOLOGY_MAX_LINES), MEDIUM_GAP))
            }
        }

    private fun footerBlocks(): List<Block> {
        val brandPaint = textPaint(BRAND_SIZE, Color.WHITE, bold = true)
        val sourcesPaint = textPaint(SOURCES_SIZE, SECONDARY_TEXT_COLOR)
        return listOf(
            Block(textLayout(strings.appName, brandPaint, 1), gapAbove = 0),
            Block(textLayout(strings.sources, sourcesPaint, 2), SMALL_GAP),
        )
    }

    private fun drawBackground(canvas: Canvas) {
        val paint =
            Paint().apply {
                shader =
                    LinearGradient(
                        0f,
                        0f,
                        WIDTH.toFloat(),
                        HEIGHT.toFloat(),
                        GRADIENT_START_COLOR,
                        GRADIENT_END_COLOR,
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawPaint(paint)
    }

    /** Draws [blocks] as a stack centred vertically between [top] and [bottom]. */
    private fun drawBlocks(
        canvas: Canvas,
        blocks: List<Block>,
        top: Int,
        bottom: Int,
    ) {
        val stackHeight = blocks.sumOf { it.gapAbove + it.layout.height }
        var y = top + ceil((bottom - top - stackHeight) / 2f).toInt()
        blocks.forEach { block ->
            y += block.gapAbove
            canvas.withTranslation(MARGIN.toFloat(), y.toFloat()) { block.layout.draw(this) }
            y += block.layout.height
        }
    }

    private class Block(
        val layout: StaticLayout,
        val gapAbove: Int,
    )

    companion object {
        const val WIDTH = 1080
        const val HEIGHT = 1350
        internal const val MAX_WORD_SIZE = 200f
        internal const val MIN_WORD_SIZE = 64f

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
        private val GRADIENT_START_COLOR = Color.rgb(24, 40, 90)
        private val GRADIENT_END_COLOR = Color.rgb(112, 40, 92)
        private val SECONDARY_TEXT_COLOR = Color.argb(215, 255, 255, 255)
    }
}
