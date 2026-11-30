package com.code7.wordoftheworld.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.data.pack.Region

private object MapStyle {
    const val ASPECT_RATIO = 2.5f
}

private val BorderWidth = 0.5.dp
private val PinRadius = 5.dp
private val PinRingWidth = 1.5.dp

/** The parsed bundled map, or null while it is still loading. */
@Composable
private fun rememberWorldMapData(): State<WorldMapData?> {
    val assets = LocalContext.current.assets
    return produceState<WorldMapData?>(initialValue = null, assets) {
        value = MapRepository().load(assets)
    }
}

/**
 * World map with the [highlight] countries (ISO 3166-1 alpha-2) filled in the primary colour
 * and a marker at each of the [pins], given as `(lat, lon)`.
 */
@Composable
fun WorldMap(
    highlight: Set<String>,
    pins: List<Pair<Double, Double>>,
    modifier: Modifier = Modifier,
) {
    val data by rememberWorldMapData()
    var size by remember { mutableStateOf(IntSize.Zero) }
    val paths = remember(data, size) { data?.let { countryPaths(it, size.toSize()) }.orEmpty() }

    val names = data?.let { countryNames(highlight, it) }.orEmpty().joinToString()
    val description = stringResource(R.string.map_content_description, names)
    val landColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val highlightColor = MaterialTheme.colorScheme.primary
    val ringColor = MaterialTheme.colorScheme.surface

    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .aspectRatio(MapStyle.ASPECT_RATIO)
                .onSizeChanged { size = it }
                .semantics { contentDescription = description },
    ) {
        clipRect {
            paths.forEach { (code, path) ->
                drawPath(path, color = if (code in highlight) highlightColor else landColor)
                drawPath(path, color = ringColor, style = Stroke(width = BorderWidth.toPx()))
            }
            pins.forEach { (lat, lon) ->
                val center =
                    Equirectangular.project(
                        lon,
                        lat,
                        this.size.width,
                        this.size.height,
                        Equirectangular.DisplayLatitudes,
                    )
                drawCircle(color = highlightColor, radius = PinRadius.toPx(), center = center)
                drawCircle(
                    color = ringColor,
                    radius = PinRadius.toPx(),
                    center = center,
                    style = Stroke(width = PinRingWidth.toPx()),
                )
            }
        }
    }
}

private fun countryPaths(
    data: WorldMapData,
    size: Size,
): Map<String, Path> =
    data.countries.mapValues { (_, country) ->
        Path().apply {
            country.polygons.forEach { ring ->
                ring.forEachIndexed { index, (lon, lat) ->
                    val point =
                        Equirectangular.project(lon, lat, size.width, size.height, Equirectangular.DisplayLatitudes)
                    if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                }
                close()
            }
        }
    }

/** Card showing where a word's language is spoken. */
@Composable
fun WorldMapSection(
    regions: List<Region>,
    modifier: Modifier = Modifier,
) {
    val data by rememberWorldMapData()
    val highlight = remember(regions) { regions.map { it.countryIso2 }.toSet() }
    val pins = remember(regions, data) { data?.let { pinsFor(regions, it) }.orEmpty() }

    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = stringResource(R.string.map_title), style = MaterialTheme.typography.titleMedium)
            WorldMap(highlight = highlight, pins = pins)
            Text(
                text = regions.joinToString { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
