package com.code7.wordoftheworld.ui.map

import android.content.res.AssetManager
import androidx.compose.ui.geometry.Offset
import com.code7.wordoftheworld.data.pack.Region
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

/** One country outline. Points are `[lon, lat]`; each entry of [polygons] is a single closed ring. */
@Serializable
data class CountryShape(
    val name: String,
    val centroid: List<Double>,
    val polygons: List<List<List<Double>>>,
)

/** Contents of `assets/map/countries.json`, with countries keyed by ISO 3166-1 alpha-2 code. */
@Serializable
data class WorldMapData(
    val source: String = "",
    val version: String = "",
    val countries: Map<String, CountryShape>,
)

class MapRepository(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    fun parse(json: String): WorldMapData = format.decodeFromString(WorldMapData.serializer(), json)

    /** Returns the bundled map, reading and parsing it only on the first call in this process. */
    suspend fun load(assets: AssetManager): WorldMapData =
        cached ?: mutex.withLock {
            cached ?: withContext(dispatcher) {
                parse(assets.open(ASSET_PATH).bufferedReader().use { it.readText() })
            }.also { cached = it }
        }

    private companion object {
        const val ASSET_PATH = "map/countries.json"
        val format = Json { ignoreUnknownKeys = true }
        val mutex = Mutex()

        @Volatile
        var cached: WorldMapData? = null
    }
}

object Equirectangular {
    private const val MAX_LON = 180.0
    private const val MAX_LAT = 90.0

    val FullLatitudes: ClosedFloatingPointRange<Double> = -MAX_LAT..MAX_LAT

    /** Latitudes shown on screen; leaves out Antarctica and the empty far north. */
    val DisplayLatitudes: ClosedFloatingPointRange<Double> = -60.0..84.0

    /**
     * Maps a coordinate onto a [width] x [height] area spanning all longitudes and the given [latitudes].
     * Latitudes outside that range land outside the area, so callers should clip.
     */
    fun project(
        lon: Double,
        lat: Double,
        width: Float,
        height: Float,
        latitudes: ClosedFloatingPointRange<Double> = FullLatitudes,
    ): Offset {
        val x = (lon + MAX_LON) / (2 * MAX_LON) * width
        val y = (latitudes.endInclusive - lat) / (latitudes.endInclusive - latitudes.start) * height
        return Offset(x.toFloat(), y.toFloat())
    }
}

/** `(lat, lon)` pins for the regions that have no outline in [data], such as very small countries. */
fun pinsFor(
    regions: List<Region>,
    data: WorldMapData,
): List<Pair<Double, Double>> =
    regions
        .filterNot { it.countryIso2 in data.countries }
        .map { it.lat to it.lon }

/** English country names for [codes], using the platform's name for countries that [data] does not include. */
fun countryNames(
    codes: Set<String>,
    data: WorldMapData,
): List<String> =
    codes.map { code ->
        data.countries[code]?.name
            ?: Locale
                .Builder()
                .setRegion(code)
                .build()
                .getDisplayCountry(Locale.ENGLISH)
    }
