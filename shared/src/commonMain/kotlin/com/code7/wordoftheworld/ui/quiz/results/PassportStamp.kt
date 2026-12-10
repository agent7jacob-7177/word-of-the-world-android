package com.code7.wordoftheworld.ui.quiz.results

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.quiz.Stamp
import com.code7.wordoftheworld.platform.PlatformLocale
import com.code7.wordoftheworld.platform.bestDatePattern
import com.code7.wordoftheworld.platform.currentLocale
import com.code7.wordoftheworld.platform.formatLocalized
import com.code7.wordoftheworld.platform.uppercaseIn
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.results_stamp_collected
import com.code7.wordoftheworld.resources.results_stamp_description
import com.code7.wordoftheworld.ui.components.flagEmoji
import com.code7.wordoftheworld.ui.res.stringResource
import kotlinx.datetime.LocalDate

private object StampSpec {
    val Shape = RoundedCornerShape(16.dp)
    val Corner = 16.dp
    val Border = 3.dp
    val ShockStroke = 2.dp
    val Easing = CubicBezierEasing(0.5f, 0f, 0.8f, 1.4f)
    const val START_SCALE = 1.6f
    const val START_ROTATION = -20f
    const val END_ROTATION = -7f
    const val SHOCK_ALPHA = 0.8f
    const val SHOCK_GROWTH = 0.35f
}

/** The new stamp: thumps onto the page and sends out a shockwave. */
@Composable
internal fun PassportStamp(
    word: Word,
    stamp: Stamp,
    colors: ResultsColors,
    timeMs: () -> Float,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val country = word.countryName(stamp.countryIso2)
    val date = remember(stamp.date, locale) { stampDate(stamp.date, locale) }
    val title = word.transliteration.ifBlank { word.word }
    val description = stringResource(Res.string.results_stamp_description, country, title, date)
    Box(
        modifier
            .thump(timeMs)
            .shockwave(colors, timeMs)
            .background(colors.stampFill, StampSpec.Shape)
            .border(StampSpec.Border, colors.gold, StampSpec.Shape)
            .widthIn(min = 200.dp, max = 280.dp)
            .heightIn(min = 124.dp)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        StampText(
            country = "${flagEmoji(stamp.countryIso2)} ${uppercaseIn(country, locale)}".trim(),
            title = title,
            date = uppercaseIn(date, locale),
            colors = colors,
        )
    }
}

@Composable
private fun StampText(
    country: String,
    title: String,
    date: String,
    colors: ResultsColors,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = country,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 3.sp,
            color = colors.gold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = colors.gold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(Res.string.results_stamp_collected, date),
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.sp,
            color = colors.gold,
            textAlign = TextAlign.Center,
        )
    }
}

private fun Word.countryName(iso2: String): String =
    regions.firstOrNull { it.countryIso2.equals(iso2, ignoreCase = true) }?.name ?: iso2

private fun stampDate(
    date: LocalDate,
    locale: PlatformLocale,
): String = formatLocalized(date, bestDatePattern(locale, "dMMM"), locale)

private fun Modifier.thump(timeMs: () -> Float): Modifier =
    graphicsLayer {
        val raw = ResultsTimeline.progress(timeMs(), ResultsTimeline.STAMP_START_MS, ResultsTimeline.STAMP_MS)
        val landed = StampSpec.Easing.transform(raw)
        alpha = raw
        scaleX = StampSpec.START_SCALE + (1f - StampSpec.START_SCALE) * landed
        scaleY = scaleX
        rotationZ = StampSpec.START_ROTATION + (StampSpec.END_ROTATION - StampSpec.START_ROTATION) * landed
    }

private fun Modifier.shockwave(
    colors: ResultsColors,
    timeMs: () -> Float,
): Modifier =
    drawBehind {
        val wave = ResultsTimeline.progress(timeMs(), ResultsTimeline.SHOCK_START_MS, ResultsTimeline.SHOCK_MS)
        if (wave > 0f && wave < 1f) {
            scale(1f + StampSpec.SHOCK_GROWTH * wave) {
                drawRoundRect(
                    color = colors.gold,
                    alpha = StampSpec.SHOCK_ALPHA * (1f - wave),
                    cornerRadius = CornerRadius(StampSpec.Corner.toPx()),
                    style = Stroke(StampSpec.ShockStroke.toPx()),
                )
            }
        }
    }
