package com.code7.wordoftheworld.ui.explore

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.ui.map.project
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExploreMapGeometryTest {
    private val viewport = Size(400f, 330f)
    private val base = exploreMapBase(viewport)

    @Test
    fun the_map_is_drawn_at_two_and_a_half_times_the_card_width() {
        assertEquals(Size(1000f, 400f), base)
    }

    @Test
    fun a_card_more_than_twice_as_wide_as_tall_gets_a_map_fitted_to_it() {
        // Fitting the height needs a map 750 wide; the card is wider, so the width decides.
        assertEquals(Size(800f, 320f), exploreMapBase(Size(800f, 300f)))
    }

    @Test
    fun it_opens_centred_on_today() {
        // India (21°N, 78°E) sits well inside the map, so it can be centred exactly.
        val view = ExploreMapView.centredOn(lon = 78.0, lat = 21.0, base = base, viewport = viewport)

        val pin = view.toScreen(78.0, 21.0, base)
        assertEquals(1f, view.zoom)
        assertEquals(viewport.width / 2, pin.x, TOLERANCE)
        assertEquals(viewport.height / 2, pin.y, TOLERANCE)
    }

    @Test
    fun centring_stops_at_the_map_edges() {
        // Alaska is at the far west and north: the map cannot move right or down past its edges.
        val view = ExploreMapView.centredOn(lon = -170.0, lat = 70.0, base = base, viewport = viewport)

        assertEquals(Offset.Zero, view.pan)
    }

    @Test
    fun without_a_today_pin_it_opens_on_the_middle_of_the_map() {
        val view = ExploreMapView.centredOn(lon = null, lat = null, base = base, viewport = viewport)

        assertEquals(-(base.width - viewport.width) / 2, view.pan.x, TOLERANCE)
    }

    @Test
    fun pinching_zooms_around_the_fingers() {
        val start = ExploreMapView.centredOn(lon = 78.0, lat = 21.0, base = base, viewport = viewport)
        val centroid = Offset(150f, 120f)
        val before = (centroid - start.pan) / start.zoom

        val zoomed = start.transformed(centroid, zoomChange = 2f, panChange = Offset.Zero, base, viewport)

        assertEquals(2f, zoomed.zoom)
        val after = (centroid - zoomed.pan) / zoomed.zoom
        assertEquals(before.x, after.x, TOLERANCE)
        assertEquals(before.y, after.y, TOLERANCE)
    }

    @Test
    fun zoom_stays_between_one_and_four() {
        val start = ExploreMapView(zoom = 1f, pan = Offset.Zero)

        val tooFar = start.transformed(Offset.Zero, zoomChange = 10f, panChange = Offset.Zero, base, viewport)
        val tooClose = tooFar.transformed(Offset.Zero, zoomChange = 0.01f, panChange = Offset.Zero, base, viewport)

        assertEquals(ExploreMapView.MAX_ZOOM, tooFar.zoom)
        assertEquals(ExploreMapView.MIN_ZOOM, tooClose.zoom)
    }

    @Test
    fun dragging_pans_but_never_past_the_edges() {
        val start = ExploreMapView(zoom = 1f, pan = Offset(-100f, 0f))

        val moved = start.transformed(Offset.Zero, 1f, Offset(-50f, -20f), base, viewport)
        val pastLeft = start.transformed(Offset.Zero, 1f, Offset(500f, 500f), base, viewport)
        val pastRight = start.transformed(Offset.Zero, 1f, Offset(-5_000f, -5_000f), base, viewport)

        assertEquals(Offset(-150f, -20f), moved.pan)
        assertEquals(Offset.Zero, pastLeft.pan)
        assertEquals(Offset(viewport.width - base.width, viewport.height - base.height), pastRight.pan)
    }

    @Test
    fun pins_use_the_world_map_projection() {
        val view = ExploreMapView(zoom = 2f, pan = Offset(-30f, -10f))

        val expected = project(138.3, 36.2, base) * 2f + Offset(-30f, -10f)
        assertEquals(expected, view.toScreen(138.3, 36.2, base))
    }

    @Test
    fun a_tap_within_24dp_picks_the_nearest_pin() {
        val points = listOf("IN" to Offset(100f, 100f), "NP" to Offset(110f, 90f), "JP" to Offset(300f, 80f))

        assertEquals("NP", hitTest(points, Offset(112f, 92f), radius = 24f))
        assertEquals("IN", hitTest(points, Offset(90f, 110f), radius = 24f))
        assertEquals("JP", hitTest(points, Offset(300f, 104f), radius = 24f))
    }

    @Test
    fun a_tap_further_than_24dp_from_every_pin_picks_nothing() {
        val points = listOf("IN" to Offset(100f, 100f))

        assertNull(hitTest(points, Offset(100f, 125f), radius = 24f))
        assertNull(hitTest(emptyList<Pair<String, Offset>>(), Offset.Zero, radius = 24f))
    }

    @Test
    fun only_countries_with_eight_or_more_words_and_one_unlocked_get_a_badge() {
        assertTrue(cluster("IN", unlocked = 5, total = 30).showsBadge())
        assertTrue(cluster("NG", unlocked = 1, total = 8).showsBadge())
        assertFalse(cluster("IN", unlocked = 0, total = 30).showsBadge())
        assertFalse(cluster("PT", unlocked = 3, total = 7).showsBadge())
    }

    @Test
    fun locked_pins_go_under_unlocked_ones_and_today_goes_on_top() {
        val clusters =
            listOf(
                cluster("JP", unlocked = 1, total = 9, lon = 138.0),
                cluster("PT", unlocked = 0, total = 2, lon = -8.0),
                cluster("ET", unlocked = 1, total = 3, lon = 40.0),
                cluster("IN", unlocked = 0, total = 30, lon = 78.0),
            )

        assertEquals(listOf("PT", "IN", "JP", "ET"), drawOrder(clusters, todayIso = "ET").map { it.iso })
    }

    private fun cluster(
        iso: String,
        unlocked: Int,
        total: Int,
        lon: Double = 0.0,
    ) = CountryCluster(
        iso = iso,
        name = iso,
        lat = 0.0,
        lon = lon,
        continent = Continent.ASIA,
        totalWords = total,
        unlockedWords = unlocked,
        unlocked = unlocked == total,
    )

    private companion object {
        const val TOLERANCE = 0.01f
    }
}
