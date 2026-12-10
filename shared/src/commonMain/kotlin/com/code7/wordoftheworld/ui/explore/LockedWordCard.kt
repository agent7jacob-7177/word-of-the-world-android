package com.code7.wordoftheworld.ui.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.explore_in_days
import com.code7.wordoftheworld.resources.explore_locked_card
import com.code7.wordoftheworld.resources.explore_tomorrow
import com.code7.wordoftheworld.ui.components.flagEmoji
import com.code7.wordoftheworld.ui.res.pluralStringResource
import com.code7.wordoftheworld.ui.res.stringResource

private val BaseCardHeight = 128.dp
private val CardBars = listOf(34.dp, 22.dp)

/** Height of a word card. It grows with the font size, so large text is not cut off. */
@Composable
internal fun wordCardHeight(): Dp = BaseCardHeight * LocalDensity.current.fontScale.coerceAtLeast(1f)

/**
 * A word that is still locked: country, continent and how long to wait. It only gets a [LockedTeaser], so it
 * cannot show the word, its language or meaning.
 */
@Composable
internal fun LockedWordCard(
    teaser: LockedTeaser,
    onClick: (LockedTeaser) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wait =
        if (teaser.daysUntil == 1) {
            stringResource(Res.string.explore_tomorrow)
        } else {
            pluralStringResource(Res.plurals.explore_in_days, teaser.daysUntil, teaser.daysUntil)
        }
    val description =
        stringResource(
            Res.string.explore_locked_card,
            teaser.countryName,
            ExploreViewModel.label(teaser.continent),
            wait,
        )
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .height(wordCardHeight())
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .dashedOutline(MaterialTheme.colorScheme.outlineVariant)
                .clickable { onClick(teaser) }
                .semantics { contentDescription = description }
                .padding(horizontal = 13.dp, vertical = 10.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(text = flagEmoji(teaser.countryIso), fontSize = 18.sp, modifier = Modifier.weight(1f))
            Icon(
                Icons.Default.Lock,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = teaser.countryName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        ContinentLine(teaser.continent)
        HiddenBars(CardBars, 9.dp, Modifier.padding(top = 6.dp))
        Spacer(Modifier.weight(1f))
        Text(
            text = wait,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier =
                Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

private fun Modifier.dashedOutline(color: Color): Modifier =
    drawBehind {
        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
        drawRoundRect(
            color = color,
            cornerRadius = CornerRadius(20.dp.toPx()),
            style = Stroke(width = 3.dp.toPx(), pathEffect = dash),
        )
    }
