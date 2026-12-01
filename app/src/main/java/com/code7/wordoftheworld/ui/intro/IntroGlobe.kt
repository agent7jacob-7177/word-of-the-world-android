package com.code7.wordoftheworld.ui.intro

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.ui.map.Equirectangular
import com.code7.wordoftheworld.ui.map.MapRepository
import com.code7.wordoftheworld.ui.map.WorldMapData
import com.code7.wordoftheworld.ui.theme.ContinentPalette

private object Globe {
    val Diameter = 230.dp
    const val LOOP_MS = 9_000

    /** Map height as a share of the globe; the map is twice as wide as it is high. */
    const val MAP_HEIGHT_RATIO = 210f / 230f
    const val LAND_LIGHTEN = 0.55f
    const val HIGHLIGHT_X = 0.35f
    const val HIGHLIGHT_Y = 0.3f
    const val OCEAN_RADIUS = 0.7f
    const val SHADE_START = 0.55f
    const val SHADE_ALPHA = 0.5f
    const val SHADE_RADIUS = 0.8f
}

/** A circular globe whose land scrolls sideways forever; it stands still when [reduceMotion] is true. */
@Composable
internal fun IntroGlobe(
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val assets = LocalContext.current.assets
    val data by produceState<WorldMapData?>(initialValue = null, assets) {
        value = MapRepository().load(assets)
    }
    val scroll = rememberScroll(reduceMotion)
    val ocean = ContinentPalette.of(Continent.OCEANIA)
    val deep = ContinentPalette.of(Continent.ASIA).end
    val land = lerp(ocean.end, Color.White, Globe.LAND_LIGHTEN)

    Box(
        modifier
            .size(Globe.Diameter)
            .clip(CircleShape)
            .drawWithCache {
                val mapHeight = size.height * Globe.MAP_HEIGHT_RATIO
                val mapWidth = mapHeight * 2
                val top = (size.height - mapHeight) / 2
                val path = data?.let { landPath(it, mapWidth, mapHeight) }
                val water =
                    Brush.radialGradient(
                        listOf(ocean.start, deep),
                        center = Offset(size.width * Globe.HIGHLIGHT_X, size.height * Globe.HIGHLIGHT_Y),
                        radius = size.width * Globe.OCEAN_RADIUS,
                    )
                // Darkens the lower right rim so the disc reads as a sphere.
                val shade =
                    Brush.radialGradient(
                        Globe.SHADE_START to Color.Transparent,
                        1f to Color.Black.copy(alpha = Globe.SHADE_ALPHA),
                        center = Offset(size.width * Globe.HIGHLIGHT_X, size.height * Globe.HIGHLIGHT_Y),
                        radius = size.width * Globe.SHADE_RADIUS,
                    )
                onDrawBehind {
                    drawRect(water)
                    if (path != null) {
                        val shift = -scroll.value * mapWidth
                        // Two copies side by side, so the loop has no seam.
                        repeat(2) { copy ->
                            translate(left = shift + copy * mapWidth, top = top) { drawPath(path, land) }
                        }
                    }
                    drawRect(shade)
                }
            },
    )
}

/** Share (0..1) of one map width scrolled so far. */
@Composable
private fun rememberScroll(reduceMotion: Boolean): State<Float> =
    if (reduceMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        rememberInfiniteTransition(label = "globe").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(Globe.LOOP_MS, easing = LinearEasing)),
            label = "scroll",
        )
    }

private fun landPath(
    data: WorldMapData,
    width: Float,
    height: Float,
): Path =
    Path().apply {
        data.countries.values.forEach { country ->
            country.polygons.forEach { ring ->
                ring.forEachIndexed { index, (lon, lat) ->
                    val point = Equirectangular.project(lon, lat, width, height)
                    if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                }
                close()
            }
        }
    }
