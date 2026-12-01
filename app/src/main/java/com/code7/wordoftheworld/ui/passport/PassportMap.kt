package com.code7.wordoftheworld.ui.passport

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.data.pack.Region
import com.code7.wordoftheworld.ui.map.MapRepository
import com.code7.wordoftheworld.ui.map.WorldMap
import com.code7.wordoftheworld.ui.map.WorldMapData
import com.code7.wordoftheworld.ui.map.pinsFor
import com.code7.wordoftheworld.ui.quiz.rememberReduceMotion
import kotlinx.coroutines.delay

private object Lighting {
    const val START_MS = 400L
    const val STEP_MS = 150L

    /** A big collection lights up faster, so the whole map never takes longer than this. */
    const val MAX_TOTAL_MS = 2_000L
    const val DARK_LUMINANCE = 0.5f

    fun step(count: Int): Long = minOf(STEP_MS, MAX_TOTAL_MS / count.coerceAtLeast(1))
}

/** Dark map on which the stamped countries light up one by one, oldest first. */
@Composable
internal fun PassportMap(
    stamps: List<StampItem>,
    modifier: Modifier = Modifier,
) {
    val countries = remember(stamps) { stamps.asReversed().distinctBy { it.countryIso2 } }
    val lit = countries.take(litCount(countries.size))
    val pins = rememberPins(lit.mapNotNull { it.region })
    val emptyDescription = stringResource(R.string.passport_empty_map)
    val scheme = MaterialTheme.colorScheme
    val semantics =
        if (countries.isEmpty()) Modifier.clearAndSetSemantics { contentDescription = emptyDescription } else Modifier

    MaterialTheme(colorScheme = mapScheme(scheme), typography = MaterialTheme.typography) {
        Surface(modifier.then(semantics), shape = RoundedCornerShape(22.dp)) {
            WorldMap(
                highlight = lit.map { it.countryIso2 }.toSet(),
                pins = pins,
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}

/** The map panel is dark in both themes; [WorldMap] reads its colours from the scheme. */
private fun mapScheme(scheme: ColorScheme): ColorScheme =
    if (scheme.surface.luminance() < Lighting.DARK_LUMINANCE) {
        scheme.copy(surface = scheme.surfaceContainerHigh)
    } else {
        scheme.copy(surface = scheme.inverseSurface, primary = scheme.tertiary)
    }

@Composable
private fun litCount(total: Int): Int {
    val reduceMotion = rememberReduceMotion()
    var lit by remember { mutableIntStateOf(0) }
    LaunchedEffect(total, reduceMotion) {
        if (!reduceMotion) {
            if (lit == 0) delay(Lighting.START_MS)
            while (lit < total) {
                lit++
                delay(Lighting.step(total))
            }
        }
    }
    return if (reduceMotion) total else lit
}

/** Pins for stamped countries too small to have an outline on the map. */
@Composable
private fun rememberPins(regions: List<Region>): List<Pair<Double, Double>> {
    val assets = LocalContext.current.assets
    val data by produceState<WorldMapData?>(null, assets) { value = MapRepository().load(assets) }
    return data?.let { pinsFor(regions, it) }.orEmpty()
}
