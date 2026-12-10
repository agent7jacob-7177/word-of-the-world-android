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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.code7.wordoftheworld.data.pack.Region
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.map_content_description
import com.code7.wordoftheworld.resources.map_title
import com.code7.wordoftheworld.ui.res.stringResource

/** Shared shape of every world map in the app. */
internal object WorldMapShape {
    /** Width to height of the drawn world (all longitudes by [Equirectangular.DisplayLatitudes]). */
    const val ASPECT_RATIO = 2.5f
}

private object MapStyle {
    const val PULSE_START = 0.8f
    const val PULSE_GROWTH = 3f
}

private val BorderWidth = 0.5.dp
private val PinRadius = 5.dp
private val PinRingWidth = 1.5.dp

/**
 * A zoomed view of the map: ([viewLat], [viewLon]) is brought as close to the middle as the map edges allow,
 * scaled by [zoom], and a marker is drawn at ([lat], [lon]).
 */
data class MapFocus(
    val lat: Double,
    val lon: Double,
    val zoom: Float,
    val viewLat: Double = lat,
    val viewLon: Double = lon,
)

/** The parsed bundled map, or null while it is still loading. */
@Composable
internal fun rememberWorldMapData(): State<WorldMapData?> =
    produceState<WorldMapData?>(initialValue = null) {
        value = MapRepository().load()
    }

/**
 * World map with the [highlight] countries (ISO 3166-1 alpha-2) filled in the primary colour
 * and a marker at each of the [pins], given as `(lat, lon)`. With a [focus] the map is panned and zoomed;
 * [markerPulse] (0..1, read while drawing) sizes the ring around the focus marker.
 */
@Composable
fun WorldMap(
    highlight: Set<String>,
    pins: List<Pair<Double, Double>>,
    modifier: Modifier = Modifier,
    focus: MapFocus? = null,
    markerPulse: (() -> Float)? = null,
) {
    val data by rememberWorldMapData()
    var size by remember { mutableStateOf(IntSize.Zero) }
    val paths = remember(data, size) { data?.let { countryPaths(it, size.toSize()) }.orEmpty() }

    val names = data?.let { countryNames(highlight, it) }.orEmpty().joinToString()
    val description = stringResource(Res.string.map_content_description, names)
    val landColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val highlightColor = MaterialTheme.colorScheme.primary
    val ringColor = MaterialTheme.colorScheme.surface

    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .aspectRatio(WorldMapShape.ASPECT_RATIO)
                .onSizeChanged { size = it }
                .semantics { contentDescription = description },
    ) {
        clipRect {
            val zoom = focus?.zoom ?: 1f
            val shift = focus?.let { panOffset(it, this.size) } ?: Offset.Zero
            drawLand(paths, zoom, shift, landColor, ringColor) { code ->
                if (code in highlight) highlightColor else landColor
            }
            // Markers keep their size, whatever the zoom.
            pins.forEach { (lat, lon) ->
                drawPin(project(lon, lat, this.size) * zoom + shift, highlightColor, ringColor)
            }
            focus?.let {
                val center = project(it.lon, it.lat, this.size) * zoom + shift
                markerPulse?.let { pulse -> drawPulse(center, pulse(), highlightColor) }
                drawPin(center, highlightColor, ringColor)
            }
        }
    }
}

/**
 * Draws the country outlines built by [countryPaths], scaled by [zoom] and moved by [shift].
 * [fill] picks each country's colour from its ISO code; [border] separates neighbours with a hairline.
 */
internal fun DrawScope.drawLand(
    paths: Map<String, Path>,
    zoom: Float,
    shift: Offset,
    land: Color,
    border: Color,
    fill: (String) -> Color = { land },
) {
    withTransform({
        translate(shift.x, shift.y)
        scale(zoom, zoom, pivot = Offset.Zero)
    }) {
        paths.forEach { (code, path) ->
            drawPath(path, color = fill(code))
            drawPath(path, color = border, style = Stroke(width = BorderWidth.toPx() / zoom))
        }
    }
}

/** Where ([lon], [lat]) lands on a world map drawn [size] large: the projection every map in the app shares. */
internal fun project(
    lon: Double,
    lat: Double,
    size: Size,
): Offset = Equirectangular.project(lon, lat, size.width, size.height, Equirectangular.DisplayLatitudes)

/**
 * Keeps a map drawn [content] large, with its top-left corner at [pan], covering the [viewport]:
 * no empty space shows past its edges. A map smaller than the viewport sticks to the top-left.
 */
internal fun clampPan(
    pan: Offset,
    content: Size,
    viewport: Size,
): Offset =
    Offset(
        pan.x.coerceIn(minOf(viewport.width - content.width, 0f), 0f),
        pan.y.coerceIn(minOf(viewport.height - content.height, 0f), 0f),
    )

/** How far the zoomed map moves so that the viewed point is centred without showing space past its edges. */
internal fun panOffset(
    focus: MapFocus,
    size: Size,
): Offset {
    val target = project(focus.viewLon, focus.viewLat, size) * focus.zoom
    return clampPan(Offset(size.width / 2 - target.x, size.height / 2 - target.y), size * focus.zoom, size)
}

private fun DrawScope.drawPin(
    center: Offset,
    fill: Color,
    ring: Color,
) {
    drawCircle(color = fill, radius = PinRadius.toPx(), center = center)
    drawCircle(color = ring, radius = PinRadius.toPx(), center = center, style = Stroke(PinRingWidth.toPx()))
}

private fun DrawScope.drawPulse(
    center: Offset,
    progress: Float,
    color: Color,
) {
    drawCircle(
        color = color.copy(alpha = 1f - progress),
        radius = PinRadius.toPx() * (MapStyle.PULSE_START + MapStyle.PULSE_GROWTH * progress),
        center = center,
        style = Stroke(PinRingWidth.toPx()),
    )
}

/** One outline path per country (keyed by ISO code), projected onto a map drawn [size] large. */
internal fun countryPaths(
    data: WorldMapData,
    size: Size,
): Map<String, Path> =
    data.countries.mapValues { (_, country) ->
        Path().apply {
            country.polygons.forEach { ring ->
                ring.forEachIndexed { index, (lon, lat) ->
                    val point = project(lon, lat, size)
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
            Text(text = stringResource(Res.string.map_title), style = MaterialTheme.typography.titleMedium)
            WorldMap(highlight = highlight, pins = pins)
            Text(
                text = regions.joinToString { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
