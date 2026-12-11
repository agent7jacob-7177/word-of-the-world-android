package com.code7.wordoftheworld.ui.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.explore_next_before_launch
import com.code7.wordoftheworld.resources.explore_next_in_days
import com.code7.wordoftheworld.resources.explore_next_place
import com.code7.wordoftheworld.resources.explore_next_tomorrow
import com.code7.wordoftheworld.resources.explore_progress_complete
import com.code7.wordoftheworld.resources.explore_progress_countries
import com.code7.wordoftheworld.resources.explore_progress_open
import com.code7.wordoftheworld.resources.explore_progress_unlocked
import com.code7.wordoftheworld.ui.components.flagEmoji
import com.code7.wordoftheworld.ui.res.pluralStringResource
import com.code7.wordoftheworld.ui.res.stringResource

/** A rounded track filled to [fraction]. */
@Composable
internal fun FillBar(
    fraction: Float,
    height: Dp,
    modifier: Modifier = Modifier,
    brush: Brush = SolidColor(MaterialTheme.colorScheme.primary),
) {
    val shape = RoundedCornerShape(height / 2)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = height, max = height)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(shape)
                .background(brush),
        )
    }
}

/** "42 of 365 unlocked · 32 countries" with its bar, under the Explore title. Opens the atlas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProgressLine(
    uiState: ExploreUiState,
    onClick: () -> Unit,
) {
    val complete = uiState.complete
    val words =
        stringResource(
            if (complete) Res.string.explore_progress_complete else Res.string.explore_progress_unlocked,
            uiState.unlockedCount,
            uiState.totalCount,
        )
    val countries =
        pluralStringResource(
            Res.plurals.explore_progress_countries,
            uiState.unlockedCountries,
            uiState.unlockedCountries,
        )
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("explore-progress")
                .clickable(
                    onClickLabel = stringResource(Res.string.explore_progress_open),
                    role = Role.Button,
                    onClick = onClick,
                ).heightIn(min = 48.dp)
                .padding(horizontal = 18.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Wraps as a whole at large font sizes, instead of squeezing the country count into a column.
            FlowRow(modifier = Modifier.weight(1f)) {
                Text(words, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = if (complete) "" else " · $countries",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FillBar(
            fraction = uiState.unlockedCount.toFloat() / uiState.totalCount,
            height = 6.dp,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** When and where the next word unlocks. Never shows the word, its language or meaning. */
@Composable
internal fun NextUnlockRow(next: NextUnlock) {
    val date = shortDate(next.unlockDate)
    val whenText =
        if (next.daysUntil == 1) {
            stringResource(Res.string.explore_next_tomorrow, date)
        } else {
            pluralStringResource(Res.plurals.explore_next_in_days, next.daysUntil, next.daysUntil, date)
        }
    val iso =
        next.word.regions
            .firstOrNull()
            ?.countryIso2
            .orEmpty()
    val outline = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .drawBehind {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                    drawRoundRect(
                        color = outline,
                        cornerRadius = CornerRadius(18.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx(), pathEffect = dash),
                    )
                }.semantics(mergeDescendants = true) {}
                .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LockBadge()
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(
                text = whenText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                    stringResource(
                        Res.string.explore_next_place,
                        flagEmoji(iso),
                        next.countryName,
                        ExploreViewModel.label(next.continent),
                    ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
            if (next.beforeLaunch) PreviewNote()
        }
    }
}

/** Before launch the unlocked words are a preview (task 551); this says the calendar restarts on launch day. */
@Composable
private fun PreviewNote() {
    Text(
        text = stringResource(Res.string.explore_next_before_launch),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp),
    )
}

@Composable
private fun LockBadge() {
    Box(
        modifier =
            Modifier
                .size(34.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}
