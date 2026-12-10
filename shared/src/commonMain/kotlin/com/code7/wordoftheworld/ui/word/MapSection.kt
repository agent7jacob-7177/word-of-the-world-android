package com.code7.wordoftheworld.ui.word

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.data.pack.Language
import com.code7.wordoftheworld.data.pack.Region
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.map_stat_family
import com.code7.wordoftheworld.resources.map_stat_scripts
import com.code7.wordoftheworld.resources.map_stat_speakers
import com.code7.wordoftheworld.resources.map_title
import com.code7.wordoftheworld.resources.script
import com.code7.wordoftheworld.ui.components.SectionCard
import com.code7.wordoftheworld.ui.map.MapFocus
import com.code7.wordoftheworld.ui.map.MapRepository
import com.code7.wordoftheworld.ui.map.WorldMap
import com.code7.wordoftheworld.ui.map.WorldMapData
import com.code7.wordoftheworld.ui.map.pinsFor
import com.code7.wordoftheworld.ui.res.pluralStringResource
import com.code7.wordoftheworld.ui.res.stringResource

private object MapMotion {
    const val ZOOM = 3f
    const val PAN_DELAY_MS = 400
    const val PAN_MS = 1_800
    const val PULSE_MS = 1_600
    const val STILL_PULSE = 0.35f

    /** Centre of the unzoomed map. */
    const val WORLD_LAT = 12.0
    const val WORLD_LON = 0.0
    val Ease = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
}

/** Where the word is used: a map that pans to the region, key figures and the language's family. */
@Composable
fun MapSection(
    language: Language,
    regions: List<Region>,
    modifier: Modifier = Modifier,
) {
    SectionCard(stringResource(Res.string.map_title), Icons.Outlined.Public, modifier) {
        PanningMap(regions)
        if (regions.isNotEmpty()) {
            Text(regions.joinToString { it.name }, style = MaterialTheme.typography.bodySmall)
        }
        StatTiles(language)
        LanguageLines(language)
    }
}

@Composable
private fun PanningMap(regions: List<Region>) {
    val data =
        produceState<WorldMapData?>(initialValue = null) {
            value = MapRepository().load()
        }.value
    val highlight = remember(regions) { regions.map { it.countryIso2 }.toSet() }
    val pins = remember(regions, data) { data?.let { pinsFor(regions, it) }.orEmpty() }
    val reduceMotion = rememberReduceMotion()
    val pan = remember(regions) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(regions) {
        if (!reduceMotion) {
            pan.animateTo(1f, tween(MapMotion.PAN_MS, MapMotion.PAN_DELAY_MS, MapMotion.Ease))
        }
    }
    val pulse = rememberPulse(reduceMotion)
    val target = regions.firstOrNull()
    WorldMap(
        highlight = highlight,
        pins = pins,
        modifier =
            Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        focus = target?.let { focusAt(it, pan.value) },
        markerPulse = { pulse.value },
    )
}

private fun focusAt(
    region: Region,
    fraction: Float,
): MapFocus =
    MapFocus(
        lat = region.lat,
        lon = region.lon,
        viewLat = MapMotion.WORLD_LAT + (region.lat - MapMotion.WORLD_LAT) * fraction,
        viewLon = MapMotion.WORLD_LON + (region.lon - MapMotion.WORLD_LON) * fraction,
        zoom = 1f + (MapMotion.ZOOM - 1f) * fraction,
    )

@Composable
private fun rememberPulse(reduceMotion: Boolean): State<Float> =
    if (reduceMotion) {
        rememberUpdatedState(MapMotion.STILL_PULSE)
    } else {
        rememberInfiniteTransition(label = "mapPulse").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(MapMotion.PULSE_MS, easing = LinearEasing)),
            label = "pulse",
        )
    }

@Composable
private fun StatTiles(language: Language) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        shortSpeakers(language.speakersApprox)?.let {
            StatTile(it, stringResource(Res.string.map_stat_speakers))
        }
        language.familyPath.firstOrNull()?.let {
            StatTile(it, stringResource(Res.string.map_stat_family))
        }
        val scripts = scriptCount(language.script)
        StatTile(scripts.toString(), pluralStringResource(Res.plurals.map_stat_scripts, scripts))
    }
}

@Composable
private fun RowScope.StatTile(
    value: String,
    label: String,
) {
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(14.dp))
            .padding(10.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        // Long family names shrink instead of breaking in the middle of a word.
        Text(
            value,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 16.sp),
            style =
                MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, lineHeight = 1.4.em),
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Native name, the full family path and the script names. */
@Composable
private fun LanguageLines(language: Language) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            "${language.name} · ${language.nativeName}",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        )
        if (language.familyPath.isNotEmpty()) {
            Text(
                language.familyPath.joinToString(" › "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            stringResource(Res.string.script, language.script),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
