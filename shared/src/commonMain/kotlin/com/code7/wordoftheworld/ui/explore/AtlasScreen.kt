package com.code7.wordoftheworld.ui.explore

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.platform.currentLocale
import com.code7.wordoftheworld.platform.formatLocalized
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.a11y_detail_back
import com.code7.wordoftheworld.resources.atlas_by_continent
import com.code7.wordoftheworld.resources.atlas_coming_day
import com.code7.wordoftheworld.resources.atlas_coming_week
import com.code7.wordoftheworld.resources.atlas_country_only
import com.code7.wordoftheworld.resources.atlas_milestone
import com.code7.wordoftheworld.resources.atlas_of_continents
import com.code7.wordoftheworld.resources.atlas_of_countries
import com.code7.wordoftheworld.resources.atlas_of_words
import com.code7.wordoftheworld.resources.atlas_title
import com.code7.wordoftheworld.resources.explore_progress_complete
import com.code7.wordoftheworld.ui.components.ContentWidth
import com.code7.wordoftheworld.ui.components.contentWidth
import com.code7.wordoftheworld.ui.components.flagEmoji
import com.code7.wordoftheworld.ui.res.pluralStringResource
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.theme.ContinentPalette

private object Atlas {
    const val FILL_MS = 1400
    const val FULL_CIRCLE = 360f
    const val TOP = -90f
    val ring = 150.dp
    val ringStroke = 13.dp
    val corner = 22.dp
}

/** "Your atlas" (PLAN.md section 10, screen 7): how much of the calendar is unlocked and what comes next. */
@Composable
fun AtlasScreen(
    uiState: ExploreUiState,
    onBack: () -> Unit,
) {
    val reduceMotion = rememberReduceMotion()
    val fill = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) { fill.animateTo(1f, tween(Atlas.FILL_MS)) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.contentWidth(ContentWidth.Reading)) {
            AtlasBar(onBack)
            // Empty until the pack has loaded.
            if (uiState.totalCount > 0) {
                Column(
                    modifier =
                        Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 12.dp),
                ) {
                    Ring(uiState, fill.value)
                    Stats(uiState)
                    ContinentCard(uiState.continentProgress, fill.value)
                    WhatsNext(uiState)
                }
            }
        }
    }
}

@Composable
private fun AtlasBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("atlas-back")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.a11y_detail_back))
        }
        Text(
            text = stringResource(Res.string.atlas_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 4.dp).semantics { heading() },
        )
    }
}

@Composable
private fun ColumnScope.Ring(
    uiState: ExploreUiState,
    fill: Float,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val arc = MaterialTheme.colorScheme.primary
    val sweep = Atlas.FULL_CIRCLE * uiState.unlockedCount / uiState.totalCount
    Box(
        modifier = Modifier.align(Alignment.CenterHorizontally).size(Atlas.ring),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(Atlas.ringStroke / 2)) {
            val stroke = Stroke(Atlas.ringStroke.toPx(), cap = StrokeCap.Round)
            drawArc(track, Atlas.TOP, Atlas.FULL_CIRCLE, useCenter = false, style = stroke)
            drawArc(arc, Atlas.TOP, sweep * fill, useCenter = false, style = stroke)
        }
        Column(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(uiState.unlockedCount.toString(), fontSize = 40.sp, fontWeight = FontWeight.Black)
            Text(
                text = pluralStringResource(Res.plurals.atlas_of_words, uiState.totalCount, uiState.totalCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Stats(uiState: ExploreUiState) {
    val continents = uiState.continentProgress
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
    ) {
        listOf(
            pluralStringResource(
                Res.plurals.atlas_of_countries,
                uiState.totalCountries,
                uiState.unlockedCountries,
                uiState.totalCountries,
            ),
            pluralStringResource(
                Res.plurals.atlas_of_continents,
                continents.size,
                continents.count { it.unlocked > 0 },
                continents.size,
            ),
        ).forEach {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AtlasCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(Atlas.corner))
                .padding(horizontal = 16.dp, vertical = 13.dp),
        content = content,
    )
}

@Composable
private fun CardTitle(
    title: String,
    note: String? = null,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = muted,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (note != null) Text(note, style = MaterialTheme.typography.labelMedium, color = muted)
    }
}

@Composable
private fun ContinentCard(
    progress: List<ContinentProgress>,
    fill: Float,
) {
    AtlasCard {
        CardTitle(stringResource(Res.string.atlas_by_continent))
        // Largest continent first, as in the design.
        progress.sortedByDescending { it.total }.forEach { continent ->
            val colors = ContinentPalette.of(continent.continent)
            Column(modifier = Modifier.padding(top = 7.dp).semantics(mergeDescendants = true) {}) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).background(colors.accent, CircleShape))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = ExploreViewModel.label(continent.continent),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = continent.unlocked.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = " / ${continent.total}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FillBar(
                    fraction = continent.progress * fill,
                    height = 7.dp,
                    brush = colors.brush,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/** The week ahead and the next milestone, or the "complete" line once everything is unlocked. */
@Composable
private fun WhatsNext(uiState: ExploreUiState) {
    val milestone = uiState.nextMilestone
    AtlasCard {
        if (uiState.comingWeek.isNotEmpty()) {
            CardTitle(stringResource(Res.string.atlas_coming_week), stringResource(Res.string.atlas_country_only))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                uiState.comingWeek.forEach { DayTile(it, Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(10.dp))
        }
        Text(
            text =
                if (milestone != null) {
                    pluralStringResource(
                        Res.plurals.atlas_milestone,
                        milestone.words,
                        milestone.words,
                        shortDate(milestone.date),
                    )
                } else {
                    stringResource(Res.string.explore_progress_complete, uiState.unlockedCount, uiState.totalCount)
                },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DayTile(
    day: ComingDay,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val description = stringResource(Res.string.atlas_coming_day, shortDate(day.date), day.countryName)
    Box(modifier = modifier.clearAndSetSemantics { contentDescription = description }) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 62.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp))
                    .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = formatLocalized(day.date, "EEE", locale),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(flagEmoji(day.countryIso), fontSize = 18.sp)
        }
        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(10.dp),
        )
    }
}
