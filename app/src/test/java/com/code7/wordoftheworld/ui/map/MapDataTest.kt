package com.code7.wordoftheworld.ui.map

import androidx.compose.ui.geometry.Offset
import com.code7.wordoftheworld.data.pack.Region
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MapDataTest {
    private val repository = MapRepository()

    private val tiny =
        repository.parse(
            """
            {"source":"test","version":"1","extra":true,"countries":{
              "JP":{"name":"Japan","centroid":[138.1,37.7],"iso3":"JPN",
                    "polygons":[[[130.0,31.0],[141.0,38.0],[135.0,35.0]],[[142.0,43.0],[145.0,44.0],[143.0,42.0]]]}
            }}
            """,
        )

    @Test
    fun projectsCornersAndCentre() {
        assertEquals(Offset(0f, 0f), Equirectangular.project(-180.0, 90.0, WIDTH, HEIGHT))
        assertEquals(Offset(WIDTH, 0f), Equirectangular.project(180.0, 90.0, WIDTH, HEIGHT))
        assertEquals(Offset(0f, HEIGHT), Equirectangular.project(-180.0, -90.0, WIDTH, HEIGHT))
        assertEquals(Offset(WIDTH, HEIGHT), Equirectangular.project(180.0, -90.0, WIDTH, HEIGHT))
        assertEquals(Offset(WIDTH / 2, HEIGHT / 2), Equirectangular.project(0.0, 0.0, WIDTH, HEIGHT))
    }

    @Test
    fun projectionStretchesTheLatitudeRangeOverTheHeight() {
        val range = Equirectangular.DisplayLatitudes

        assertEquals(Offset(0f, 0f), Equirectangular.project(-180.0, 84.0, WIDTH, HEIGHT, range))
        assertEquals(Offset(WIDTH, HEIGHT), Equirectangular.project(180.0, -60.0, WIDTH, HEIGHT, range))
        assertEquals(Offset(WIDTH / 2, HEIGHT / 2), Equirectangular.project(0.0, 12.0, WIDTH, HEIGHT, range))
        assertTrue(Equirectangular.project(0.0, -75.0, WIDTH, HEIGHT, range).y > HEIGHT)
    }

    @Test
    fun parsesInlineJsonIgnoringUnknownKeys() {
        assertEquals("test", tiny.source)
        assertEquals("1", tiny.version)
        val japan = tiny.countries.getValue("JP")
        assertEquals("Japan", japan.name)
        assertEquals(listOf(138.1, 37.7), japan.centroid)
        assertEquals(2, japan.polygons.size)
        assertEquals(listOf(141.0, 38.0), japan.polygons[0][1])
    }

    @Test
    fun parsesBundledAsset() {
        val data =
            repository.parse(
                File("../shared/src/commonMain/composeResources/files/map/countries.json").readText(),
            )

        assertTrue(data.countries.size > 150)
        assertTrue(data.countries.keys.containsAll(listOf("JP", "BR", "ZA")))
        val points = data.countries.values.flatMap { it.polygons.flatten() }
        assertTrue(points.all { it.size == 2 })
    }

    @Test
    fun pinsOnlyRegionsMissingFromTheMap() {
        val regions =
            listOf(
                Region(countryIso2 = "JP", name = "Japan", lat = 36.0, lon = 138.0),
                Region(countryIso2 = "MV", name = "Maldives", lat = 3.2, lon = 73.2),
                Region(countryIso2 = "SG", name = "Singapore", lat = 1.35, lon = 103.8),
            )

        assertEquals(listOf(3.2 to 73.2, 1.35 to 103.8), pinsFor(regions, tiny))
        assertEquals(emptyList<Pair<Double, Double>>(), pinsFor(regions.take(1), tiny))
    }

    @Test
    fun namesCountriesEvenWhenMissingFromTheMap() {
        assertEquals(listOf("Japan", "Maldives"), countryNames(linkedSetOf("JP", "MV"), tiny))
    }

    private companion object {
        const val WIDTH = 720f
        const val HEIGHT = 360f
    }
}
