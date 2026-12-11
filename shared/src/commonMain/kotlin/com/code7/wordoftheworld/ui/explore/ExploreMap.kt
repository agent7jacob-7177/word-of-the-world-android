@file:Suppress("TooManyFunctions")

package com.code7.wordoftheworld.ui.explore

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.platform.currentLocale
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.explore_map_all_words
import com.code7.wordoftheworld.resources.explore_map_badge
import com.code7.wordoftheworld.resources.explore_map_country
import com.code7.wordoftheworld.resources.explore_map_country_today
import com.code7.wordoftheworld.resources.explore_map_drag_hint
import com.code7.wordoftheworld.resources.explore_map_legend_locked
import com.code7.wordoftheworld.resources.explore_map_legend_unlocked
import com.code7.wordoftheworld.resources.explore_map_open_country
import com.code7.wordoftheworld.resources.explore_map_today
import com.code7.wordoftheworld.ui.map.WorldMapShape
import com.code7.wordoftheworld.ui.map.clampPan
import com.code7.wordoftheworld.ui.map.countryPaths
import com.code7.wordoftheworld.ui.map.drawLand
import com.code7.wordoftheworld.ui.map.project
import com.code7.wordoftheworld.ui.map.rememberWorldMapData
import com.code7.wordoftheworld.ui.res.formatTemplate
import com.code7.wordoftheworld.ui.res.pluralStringResource
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.theme.ContinentPalette
import kotlin.math.roundToInt

/** Sizes from docs/design/explore/main.html (screen 1). */
private object ExploreMapStyle {
    val CardHeight = 330.dp
    val CardCorner = 22.dp
    val UnlockedRadius = 5.5.dp
    val UnlockedRing = 1.6.dp
    val LockedRadius = 3.dp
    val LockedClusterRadius = 3.6.dp
    val LockedRing = 1.2.dp
    val BadgeHeight = 13.dp
    val BadgePadding = 4.dp
    val BadgeShift = 7.dp
    val TagHeight = 17.dp
    val TagPadding = 8.dp
    val TagGap = 13.5.dp
    val TagArrowHalf = 4.dp
    val TagArrowHeight = 5.dp
    val PulseRadius = 6.dp
    val PulseRing = 1.5.dp
    val HitRadius = 24.dp
    val NodeSize = 24.dp
    val OverlayPadding = 10.dp
    val LegendDot = 9.dp
    val LegendRing = 8.dp
    val HintMinWidth = 320.dp
    val BadgeText = 9.5.sp
    val TagText = 10.sp

    const val BADGE_MIN_WORDS = 8
    const val MAX_LEGEND_FONT_SCALE = 1.5f
    const val LOCKED_RING_ALPHA = 0.6f
    const val LEGEND_RING_ALPHA = 0.75f
    const val OVERLAY_ALPHA = 0.35f
    const val PULSE_MS = 1_600
    const val PULSE_START_ALPHA = 0.9f
    const val PULSE_GROWTH = 2f
    const val DARK_LUMINANCE = 0.5f
    const val LAND_ALPHA = 0.55f
}

/** How far the map is zoomed and where its top-left corner sits in the card, in pixels. */
@Stable
internal data class ExploreMapView(
    val zoom: Float,
    val pan: Offset,
) {
    /** Where ([lon], [lat]) is on screen, for a map drawn [base] large at zoom 1. */
    fun toScreen(
        lon: Double,
        lat: Double,
        base: Size,
    ): Offset = project(lon, lat, base) * zoom + pan

    /** Applies one pinch/drag step: zooms by [zoomChange] around [centroid], then moves by [panChange]. */
    fun transformed(
        centroid: Offset,
        zoomChange: Float,
        panChange: Offset,
        base: Size,
        viewport: Size,
    ): ExploreMapView {
        val newZoom = (zoom * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val scaled = centroid - (centroid - pan) * (newZoom / zoom) + panChange
        return ExploreMapView(newZoom, clampPan(scaled, base * newZoom, viewport))
    }

    companion object {
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 4f

        /** The unzoomed map with ([lon], [lat]) as close to the middle of the [viewport] as its edges allow. */
        fun centredOn(
            lon: Double?,
            lat: Double?,
            base: Size,
            viewport: Size,
        ): ExploreMapView {
            val target = if (lon != null && lat != null) project(lon, lat, base) else base.center
            val pan = Offset(viewport.width / 2 - target.x, viewport.height / 2 - target.y)
            return ExploreMapView(MIN_ZOOM, clampPan(pan, base, viewport))
        }
    }
}

private val ExploreMapViewSaver =
    Saver<ExploreMapView?, FloatArray>(
        save = { view -> view?.let { floatArrayOf(it.zoom, it.pan.x, it.pan.y) } },
        restore = { (zoom, x, y) -> ExploreMapView(zoom, Offset(x, y)) },
    )

private val Size.center: Offset get() = Offset(width / 2, height / 2)

/**
 * The size the map is drawn at zoom 1 in a card of [viewport] size: [WorldMapShape.ASPECT_RATIO] times the card width
 * (PLAN.md section 10, decision 7), so pins are far enough apart to tap and the map pans sideways. In a card more
 * than twice as wide as tall it is fitted to the card instead.
 */
internal fun exploreMapBase(viewport: Size): Size {
    // A card much wider than tall (tablets) would show only a band of a world as tall as the card is wide.
    val height =
        if (viewport.width > viewport.height * WideCard.RATIO) {
            maxOf(viewport.height, viewport.width / WorldMapShape.ASPECT_RATIO)
        } else {
            viewport.width
        }
    return Size(height * WorldMapShape.ASPECT_RATIO, height)
}

private object WideCard {
    const val RATIO = 2f
}

/** The point among [points] nearest to [tap], if it is no further than [radius]; otherwise null. */
internal fun <T> hitTest(
    points: List<Pair<T, Offset>>,
    tap: Offset,
    radius: Float,
): T? =
    points
        .map { (item, point) -> item to (point - tap).getDistance() }
        .filter { (_, distance) -> distance <= radius }
        .minByOrNull { (_, distance) -> distance }
        ?.first

/** Countries with many words show an "unlocked/total" badge once at least one of them is unlocked. */
internal fun CountryCluster.showsBadge(): Boolean = totalWords >= ExploreMapStyle.BADGE_MIN_WORDS && unlockedWords > 0

/** Locked pins go underneath, unlocked pins on top and today's pin last, so it is never covered. */
internal fun drawOrder(
    clusters: List<CountryCluster>,
    todayIso: String?,
): List<CountryCluster> = clusters.sortedWith(compareBy({ it.iso == todayIso }, { it.unlockedWords > 0 }, { it.lon }))

/**
 * Explore's map of all words: one pin per country, drawn with the same projection as
 * [com.code7.wordoftheworld.ui.map.WorldMap]. Countries with an unlocked word get a filled pin in the continent
 * accent; the rest a hollow ring. Today's country pulses and carries a "Today" tag. Drag to pan, pinch to zoom;
 * the map opens centred on today. A tap within 24dp of a pin calls [onClusterClick], and every country is its own
 * TalkBack node ("India, 5 of 30 unlocked").
 */
@Composable
fun ExploreMap(
    clusters: List<CountryCluster>,
    todayIso: String?,
    unlockedCount: Int,
    totalCount: Int,
    onClusterClick: (CountryCluster) -> Unit,
    modifier: Modifier = Modifier,
    // Where today's pin is in the card, in pixels; null when it is not on the map.
    onTodayPin: (Offset?) -> Unit = {},
) {
    val reduceMotion = rememberReduceMotion()
    val ordered = remember(clusters, todayIso) { drawOrder(clusters, todayIso) }
    val today = ordered.lastOrNull { it.iso == todayIso }
    var viewport by remember { mutableStateOf(Size.Zero) }
    // Saved, so pan and zoom are still there after Back or a visit to the list.
    var view by rememberSaveable(today?.iso, stateSaver = ExploreMapViewSaver) { mutableStateOf(null) }
    // The pan is in pixels, so it only holds for the width it was made at (not after rotating).
    var viewWidth by rememberSaveable { mutableFloatStateOf(0f) }
    if (viewport != Size.Zero && (view == null || viewWidth != viewport.width)) {
        view = ExploreMapView.centredOn(today?.lon, today?.lat, exploreMapBase(viewport), viewport)
        viewWidth = viewport.width
    }
    val todayPin = today?.let { view?.toScreen(it.lon, it.lat, exploreMapBase(viewport)) }
    LaunchedEffect(todayPin) { onTodayPin(todayPin) }
    val currentOnClick by rememberUpdatedState(onClusterClick)
    val hitRadius = with(LocalDensity.current) { ExploreMapStyle.HitRadius.toPx() }

    val transform =
        rememberTransformableState { centroid: Offset, zoomChange: Float, panChange: Offset, _: Float ->
            view = view?.transformed(centroid, zoomChange, panChange, exploreMapBase(viewport), viewport)
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(ExploreMapStyle.CardHeight)
                .clip(RoundedCornerShape(ExploreMapStyle.CardCorner))
                .background(mapCardColor())
                .onSizeChanged { viewport = it.toSize() }
                .transformable(transform)
                .pointerInput(ordered, hitRadius) {
                    detectTapGestures { tap ->
                        val current = view ?: return@detectTapGestures
                        val base = exploreMapBase(size.toSize())
                        val points = ordered.map { it to current.toScreen(it.lon, it.lat, base) }
                        hitTest(points, tap, hitRadius)?.let(currentOnClick)
                    }
                },
    ) {
        view?.let { current ->
            ExploreMapCanvas(
                ordered = ordered,
                todayIso = today?.iso,
                view = current,
                reduceMotion = reduceMotion,
            )
        }
        ClusterNodes(ordered, todayIso = today?.iso, view = { view }, base = { exploreMapBase(viewport) }) {
            currentOnClick(it)
        }
        MapOverlays(unlockedCount, totalCount)
    }
}

@Composable
private fun ExploreMapCanvas(
    ordered: List<CountryCluster>,
    todayIso: String?,
    view: ExploreMapView,
    reduceMotion: Boolean,
) {
    val data by rememberWorldMapData()
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    val base = exploreMapBase(canvasSize)
    val paths = remember(data, base) { data?.let { countryPaths(it, base) }.orEmpty() }
    val colors = mapColors()
    val entrance = rememberEntrance(reduceMotion)
    val pulse = rememberPulse(enabled = todayIso != null && !reduceMotion)
    val textMeasurer = rememberTextMeasurer()
    val badges = rememberBadges(ordered, textMeasurer, colors.card)
    val tag = rememberTodayTag(textMeasurer, colors.tagText)

    Canvas(
        modifier =
            Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it.toSize() },
    ) {
        clipRect {
            drawLand(paths, view.zoom, view.pan, colors.land, colors.border)
            val scale = entrance.value
            ordered.forEach { cluster ->
                val point = view.toScreen(cluster.lon, cluster.lat, base)
                if (cluster.unlockedWords > 0) {
                    if (cluster.iso == todayIso) pulse?.let { drawPulse(point, it.value) }
                    drawUnlockedPin(point, ContinentPalette.of(cluster.continent).accent, scale)
                } else {
                    drawLockedPin(point, cluster.totalWords > 1, colors, scale)
                }
                badges[cluster.iso]?.let { drawBadge(point, it, scale) }
            }
            ordered.lastOrNull { it.iso == todayIso }?.let {
                drawTodayTag(view.toScreen(it.lon, it.lat, base), tag, entrance.value)
            }
        }
    }
}

/** Invisible, correctly placed nodes so TalkBack can read and open each country; drawing stays on the canvas. */
@Composable
private fun ClusterNodes(
    ordered: List<CountryCluster>,
    todayIso: String?,
    view: () -> ExploreMapView?,
    base: () -> Size,
    onClick: (CountryCluster) -> Unit,
) {
    val openLabel = stringResource(Res.string.explore_map_open_country)
    val half = with(LocalDensity.current) { ExploreMapStyle.NodeSize.toPx() / 2 }
    // Reading order follows the map from west to east.
    ordered.sortedBy { it.lon }.forEach { cluster ->
        val description =
            if (cluster.iso == todayIso) {
                stringResource(
                    Res.string.explore_map_country_today,
                    cluster.name,
                    cluster.unlockedWords,
                    cluster.totalWords,
                )
            } else {
                stringResource(Res.string.explore_map_country, cluster.name, cluster.unlockedWords, cluster.totalWords)
            }
        Box(
            modifier =
                Modifier
                    .offset {
                        val point = view()?.toScreen(cluster.lon, cluster.lat, base()) ?: Offset(-half * 2, -half * 2)
                        IntOffset((point.x - half).roundToInt(), (point.y - half).roundToInt())
                    }.size(ExploreMapStyle.NodeSize)
                    .semantics {
                        contentDescription = description
                        role = Role.Button
                        onClick(label = openLabel) {
                            onClick(cluster)
                            true
                        }
                    },
        )
    }
}

@Composable
private fun MapOverlays(
    unlockedCount: Int,
    totalCount: Int,
) {
    val colors = mapColors()
    val lockedCount = (totalCount - unlockedCount).coerceAtLeast(0)
    BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(ExploreMapStyle.OverlayPadding)) {
        // On narrow phones and at large font sizes the hint would cover the legend.
        val fontScale = LocalDensity.current.fontScale
        val showHint = maxWidth >= ExploreMapStyle.HintMinWidth && fontScale <= ExploreMapStyle.MAX_LEGEND_FONT_SCALE
        OverlayChip(Modifier.align(Alignment.TopStart)) {
            Text(
                text = pluralStringResource(Res.plurals.explore_map_all_words, totalCount, totalCount),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = colors.label,
            )
        }
        OverlayChip(Modifier.align(Alignment.BottomStart)) {
            // Each entry stays whole: the second moves under the first when they do not fit side by side.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendEntry(stringResource(Res.string.explore_map_legend_unlocked, unlockedCount), colors) {
                    Box(
                        Modifier
                            .size(ExploreMapStyle.LegendDot)
                            .border(ExploreMapStyle.UnlockedRing, Color.White, CircleShape)
                            .padding(ExploreMapStyle.UnlockedRing / 2)
                            .background(ContinentPalette.of(Continent.AFRICA).accent, CircleShape),
                    )
                }
                LegendEntry(stringResource(Res.string.explore_map_legend_locked, lockedCount), colors) {
                    Box(
                        Modifier
                            .size(ExploreMapStyle.LegendRing)
                            .border(
                                ExploreMapStyle.LockedRing,
                                colors.label.copy(alpha = ExploreMapStyle.LEGEND_RING_ALPHA),
                                CircleShape,
                            ),
                    )
                }
            }
        }
        // Decorative: TalkBack users move between countries instead of dragging.
        if (showHint) {
            OverlayChip(Modifier.align(Alignment.BottomEnd).clearAndSetSemantics {}) {
                Text(
                    text = stringResource(Res.string.explore_map_drag_hint),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.label,
                )
            }
        }
    }
}

@Composable
private fun OverlayChip(
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = ExploreMapStyle.OVERLAY_ALPHA))
                .padding(horizontal = 9.dp, vertical = 4.dp),
    ) { content() }
}

@Composable
private fun LegendEntry(
    text: String,
    colors: MapColors,
    dot: @Composable () -> Unit,
) {
    val style = MaterialTheme.typography.labelMedium
    // Capped, so the legend does not grow over the map.
    val scale = (ExploreMapStyle.MAX_LEGEND_FONT_SCALE / LocalDensity.current.fontScale).coerceAtMost(1f)
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        dot()
        Text(
            text = text,
            style = style,
            fontSize = style.fontSize * scale,
            lineHeight = style.lineHeight * scale,
            maxLines = 1,
            fontWeight = FontWeight.SemiBold,
            color = colors.label,
        )
    }
}

/** Pins grow in once when the map appears; with reduce motion they are simply there. */
@Composable
private fun rememberEntrance(reduceMotion: Boolean): State<Float> {
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
        }
    }
    return progress.asState()
}

/** The ring that pulses around today's pin, or null when it should stay still. */
@Composable
private fun rememberPulse(enabled: Boolean): State<Float>? {
    if (!enabled) return null
    val transition = rememberInfiniteTransition(label = "todayPulse")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(ExploreMapStyle.PULSE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "todayPulseProgress",
    )
}

@Composable
private fun rememberBadges(
    clusters: List<CountryCluster>,
    textMeasurer: TextMeasurer,
    color: Color,
): Map<String, TextLayoutResult> {
    val format = stringResource(Res.string.explore_map_badge)
    val locale = currentLocale()
    return remember(clusters, textMeasurer, color, format, locale) {
        val style = TextStyle(color = color, fontSize = ExploreMapStyle.BadgeText, fontWeight = FontWeight.Bold)
        clusters
            .filter { it.showsBadge() }
            .associate {
                it.iso to
                    textMeasurer.measure(
                        formatTemplate(format, arrayOf(it.unlockedWords, it.totalWords), locale),
                        style,
                    )
            }
    }
}

@Composable
private fun rememberTodayTag(
    textMeasurer: TextMeasurer,
    color: Color,
): TextLayoutResult {
    val text = stringResource(Res.string.explore_map_today)
    return remember(text, textMeasurer, color) {
        textMeasurer.measure(
            text,
            TextStyle(color = color, fontSize = ExploreMapStyle.TagText, fontWeight = FontWeight.ExtraBold),
        )
    }
}

private fun DrawScope.drawUnlockedPin(
    center: Offset,
    accent: Color,
    scale: Float,
) {
    val radius = ExploreMapStyle.UnlockedRadius.toPx() * scale
    drawCircle(color = accent, radius = radius, center = center)
    drawCircle(Color.White, radius, center, style = Stroke(ExploreMapStyle.UnlockedRing.toPx() * scale))
}

private fun DrawScope.drawLockedPin(
    center: Offset,
    cluster: Boolean,
    colors: MapColors,
    scale: Float,
) {
    val radius = (if (cluster) ExploreMapStyle.LockedClusterRadius else ExploreMapStyle.LockedRadius).toPx() * scale
    drawCircle(color = colors.card, radius = radius, center = center)
    drawCircle(
        color = colors.label.copy(alpha = ExploreMapStyle.LOCKED_RING_ALPHA),
        radius = radius,
        center = center,
        style = Stroke(ExploreMapStyle.LockedRing.toPx() * scale),
    )
}

private fun DrawScope.drawPulse(
    center: Offset,
    progress: Float,
) {
    drawCircle(
        color = Color.White.copy(alpha = ExploreMapStyle.PULSE_START_ALPHA * (1f - progress)),
        radius = ExploreMapStyle.PulseRadius.toPx() * (1f + ExploreMapStyle.PULSE_GROWTH * progress),
        center = center,
        style = Stroke(ExploreMapStyle.PulseRing.toPx()),
    )
}

private fun DrawScope.drawBadge(
    pin: Offset,
    text: TextLayoutResult,
    alpha: Float,
) {
    val height = ExploreMapStyle.BadgeHeight.toPx()
    val width = text.size.width + ExploreMapStyle.BadgePadding.toPx() * 2
    val topLeft = pin + Offset(ExploreMapStyle.BadgeShift.toPx(), -ExploreMapStyle.BadgeShift.toPx())
    val opacity = alpha.coerceIn(0f, 1f)
    drawRoundRect(Color.White, topLeft, Size(width, height), CornerRadius(height / 2), alpha = opacity)
    drawText(
        text,
        topLeft = topLeft + Offset((width - text.size.width) / 2, (height - text.size.height) / 2),
        alpha = opacity,
    )
}

private fun DrawScope.drawTodayTag(
    pin: Offset,
    text: TextLayoutResult,
    alpha: Float,
) {
    val height = ExploreMapStyle.TagHeight.toPx()
    val width = text.size.width + ExploreMapStyle.TagPadding.toPx() * 2
    val bottom = pin.y - ExploreMapStyle.TagGap.toPx()
    val topLeft = Offset(pin.x - width / 2, bottom - height)
    val opacity = alpha.coerceIn(0f, 1f)
    drawRoundRect(Color.White, topLeft, Size(width, height), CornerRadius(height / 2), alpha = opacity)
    val half = ExploreMapStyle.TagArrowHalf.toPx()
    val arrow =
        Path().apply {
            moveTo(pin.x - half, bottom - 1f)
            lineTo(pin.x + half, bottom - 1f)
            lineTo(pin.x, bottom + ExploreMapStyle.TagArrowHeight.toPx())
            close()
        }
    drawPath(arrow, Color.White, alpha = opacity)
    drawText(
        text,
        topLeft = topLeft + Offset((width - text.size.width) / 2, (height - text.size.height) / 2),
        alpha = opacity,
    )
}

/** Colours of the map card, which stays dark in both themes (as #149 does). */
private data class MapColors(
    val card: Color,
    val label: Color,
    val land: Color,
    val border: Color,
    val tagText: Color,
)

@Composable
private fun mapColors(): MapColors {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < ExploreMapStyle.DARK_LUMINANCE
    return MapColors(
        card = mapCardColor(),
        label = if (dark) scheme.onSurface else scheme.inverseOnSurface,
        land = scheme.outline.copy(alpha = ExploreMapStyle.LAND_ALPHA),
        border = scheme.surface,
        // The tag is white in both themes, so it takes the deeper of the two greens.
        tagText = if (dark) scheme.inversePrimary else scheme.primary,
    )
}

/** The map sits on a dark card in both themes; inverseSurface would turn it into a bright tile in dark mode. */
@Composable
internal fun mapCardColor(): Color {
    val scheme = MaterialTheme.colorScheme
    return if (scheme.surface.luminance() < ExploreMapStyle.DARK_LUMINANCE) {
        scheme.surfaceContainerHigh
    } else {
        scheme.inverseSurface
    }
}
