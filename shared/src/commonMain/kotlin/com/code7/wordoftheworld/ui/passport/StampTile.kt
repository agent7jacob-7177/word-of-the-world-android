package com.code7.wordoftheworld.ui.passport

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.platform.currentLocale
import com.code7.wordoftheworld.platform.formatLocalized
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.passport_date_pattern
import com.code7.wordoftheworld.resources.passport_locked
import com.code7.wordoftheworld.resources.passport_locked_symbol
import com.code7.wordoftheworld.resources.passport_open_word
import com.code7.wordoftheworld.resources.passport_stamp_description
import com.code7.wordoftheworld.ui.components.fitScale
import com.code7.wordoftheworld.ui.components.flagEmoji
import com.code7.wordoftheworld.ui.feedback.FeedbackEvent
import com.code7.wordoftheworld.ui.feedback.LocalTouchFeedback
import com.code7.wordoftheworld.ui.quiz.QuizMotion
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.theme.ContinentPalette
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate

private object TileStyle {
    const val POP_FROM = 0.4f
    const val POP_DELAY_MS = 600L
    const val RING_ALPHA = 0.7f

    /** Darkens the gradient a little so the small white text stays readable on its lightest stop. */
    const val SCRIM_ALPHA = 0.18f

    /** Stamps sit a little crooked, as if pressed by hand. */
    val Tilts = listOf(-4f, 3f, -2f, 3.5f, -3f, 2f)
}

private val TileShape = RoundedCornerShape(18.dp)
private val RingShape = RoundedCornerShape(14.dp)
private val TileMinHeight = 124.dp

/** Scales the newest stamp in with a bounce once the page has settled; [onPop] is called as that starts. */
internal fun Modifier.stampPop(onPop: () -> Unit = {}): Modifier =
    composed {
        val reduceMotion = rememberReduceMotion()
        val scale = remember { Animatable(if (reduceMotion) 1f else TileStyle.POP_FROM) }
        val currentOnPop by rememberUpdatedState(onPop)
        LaunchedEffect(Unit) {
            if (reduceMotion) {
                currentOnPop()
            } else {
                delay(TileStyle.POP_DELAY_MS)
                currentOnPop()
                scale.animateTo(1f, QuizMotion.bouncy(reduceMotion = false))
            }
        }
        graphicsLayer {
            val shown = (scale.value - TileStyle.POP_FROM) / (1f - TileStyle.POP_FROM)
            alpha = shown.coerceIn(0f, 1f)
            scaleX = scale.value
            scaleY = scale.value
        }
    }

@Composable
internal fun StampTile(
    stamp: StampItem,
    index: Int,
    onOpenWord: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedback = LocalTouchFeedback.current
    val date = formatDate(stamp.date)
    val description = stringResource(Res.string.passport_stamp_description, stamp.title, stamp.country, date)
    val colors = ContinentPalette.of(stamp.continent ?: Continent.ASIA)
    Column(
        modifier
            .graphicsLayer { rotationZ = TileStyle.Tilts[index % TileStyle.Tilts.size] }
            .fillMaxWidth()
            .clip(TileShape)
            .background(colors.brush)
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = TileStyle.SCRIM_ALPHA))
            .clickable(
                enabled = stamp.canOpen,
                onClickLabel = stringResource(Res.string.passport_open_word),
            ) {
                feedback.play(FeedbackEvent.STAMP)
                onOpenWord(stamp.wordId)
            }.semantics(mergeDescendants = true) { contentDescription = description }
            .padding(5.dp)
            .border(1.5.dp, Color.White.copy(alpha = TileStyle.RING_ALPHA), RingShape)
            .heightIn(min = TileMinHeight)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Text(flagEmoji(stamp.countryIso2), style = MaterialTheme.typography.headlineSmall)
        TileText(stamp.title, FontWeight.Black, large = true)
        TileText(stamp.country, FontWeight.Bold)
        TileText(date, FontWeight.Medium)
    }
}

@Composable
private fun TileText(
    text: String,
    weight: FontWeight,
    large: Boolean = false,
) {
    Text(
        text,
        style = if (large) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelSmall,
        fontSize =
            if (large) {
                MaterialTheme.typography.titleSmall.fontSize *
                    fitScale(
                        text,
                        StampTitle.FIT_CHARS,
                    )
            } else {
                TextUnit.Unspecified
            },
        fontWeight = weight,
        color = Color.White,
        textAlign = TextAlign.Center,
        maxLines = if (large) 2 else 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Dashed outline for a stamp that is still to be earned. */
@Composable
internal fun LockedTile(modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.outline
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
                drawRoundRect(
                    outline,
                    cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(2.dp.toPx(), pathEffect = dash),
                )
            }.heightIn(min = TileMinHeight + 10.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(Res.string.passport_locked_symbol),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = muted,
        )
        Text(
            stringResource(Res.string.passport_locked).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = muted,
        )
    }
}

@Composable
private fun formatDate(date: LocalDate): String {
    val locale = currentLocale()
    val pattern = stringResource(Res.string.passport_date_pattern)
    return remember(date, locale, pattern) { formatLocalized(date, pattern, locale) }
}

private object StampTitle {
    const val FIT_CHARS = 11
}
