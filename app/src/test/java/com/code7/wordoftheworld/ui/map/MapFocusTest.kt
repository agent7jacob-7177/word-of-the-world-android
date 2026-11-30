package com.code7.wordoftheworld.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

class MapFocusTest {
    private val size = Size(360f, 144f)

    @Test
    fun an_unzoomed_map_never_moves() {
        assertEquals(Offset.Zero, panOffset(MapFocus(lat = 36.0, lon = 138.0, zoom = 1f), size))
    }

    @Test
    fun the_viewed_point_is_centred() {
        // (0, 12) is the middle of the displayed latitudes (-60..84).
        val shift = panOffset(MapFocus(lat = 12.0, lon = 0.0, zoom = 2f), size)
        assertEquals(Offset(-180f, -72f), shift)
    }

    @Test
    fun panning_stops_at_the_map_edges() {
        val shift = panOffset(MapFocus(lat = 84.0, lon = 180.0, zoom = 3f), size)
        assertEquals(-720f, shift.x, TOLERANCE)
        assertEquals(0f, shift.y, TOLERANCE)
    }

    private companion object {
        const val TOLERANCE = 0.01f
    }
}
