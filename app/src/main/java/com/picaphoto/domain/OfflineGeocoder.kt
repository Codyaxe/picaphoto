package com.picaphoto.domain

import com.picaphoto.data.AssetLoader
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.InputStream
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GazetteerCity(
    val name: String,
    val adminRegion: String,
    val countryCode: String,
    val lat: Double,
    val lng: Double,
) {
    internal val x: Double
    internal val y: Double
    internal val z: Double

    init {
        val latRad = Math.toRadians(lat)
        val lngRad = Math.toRadians(lng)
        val cosLat = cos(latRad)
        x = cosLat * cos(lngRad)
        y = cosLat * sin(lngRad)
        z = sin(latRad)
    }

    internal fun coord(axis: Int): Double = when (axis) {
        0 -> x
        1 -> y
        else -> z
    }

    fun formattedPlaceName(): String =
        if (adminRegion.isNotBlank() && !adminRegion.equals(name, ignoreCase = true)) {
            "$name, $adminRegion"
        } else if (countryCode.isNotBlank()) {
            "$name, $countryCode"
        } else {
            name
        }
}

/**
 * Offline reverse geocoder backed by a 3D unit-sphere k-d tree for exact spherical nearest-neighbor search.
 * Reads assets/geo/cities.bin if present; falls back to a built-in Philippine cities gazetteer.
 */
class OfflineGeocoder(
    cities: List<GazetteerCity>,
    val isFallback: Boolean = false,
) {
    private class KdNode(
        val city: GazetteerCity,
        val axis: Int,
        val left: KdNode?,
        val right: KdNode?,
    )

    private val root: KdNode? = buildTree(cities.toMutableList(), 0, cities.size, 0)
    val cityNames: List<String> = cities.map { it.name }.distinct()

    fun reverseGeocode(lat: Double, lng: Double, maxDistanceKm: Double = 60.0): PlaceLocation? {
        val start = root ?: return null
        if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) return null

        val latRad = Math.toRadians(lat)
        val lngRad = Math.toRadians(lng)
        val cosLat = cos(latRad)
        val qx = cosLat * cos(lngRad)
        val qy = cosLat * sin(lngRad)
        val qz = sin(latRad)

        var bestCity: GazetteerCity? = null
        var bestChordSq = Double.POSITIVE_INFINITY

        fun search(node: KdNode?) {
            if (node == null) return
            val c = node.city
            val dx = qx - c.x
            val dy = qy - c.y
            val dz = qz - c.z
            val distSq = dx * dx + dy * dy + dz * dz
            if (distSq < bestChordSq) {
                bestChordSq = distSq
                bestCity = c
            }

            val qAxis = when (node.axis) {
                0 -> qx
                1 -> qy
                else -> qz
            }
            val diff = qAxis - c.coord(node.axis)
            val near = if (diff < 0.0) node.left else node.right
            val far = if (diff < 0.0) node.right else node.left

            search(near)
            if (diff * diff < bestChordSq) {
                search(far)
            }
        }

        search(start)
        val match = bestCity ?: return null
        val distanceKm = chordSqToKm(bestChordSq)
        if (distanceKm > maxDistanceKm) return null

        return PlaceLocation(
            city = match.name,
            placeName = match.formattedPlaceName(),
            countryCode = match.countryCode,
            distanceKm = distanceKm,
        )
    }

    private fun buildTree(list: MutableList<GazetteerCity>, from: Int, to: Int, depth: Int): KdNode? {
        if (from >= to) return null
        val axis = depth % 3
        val slice = list.subList(from, to)
        slice.sortBy { it.coord(axis) }
        val mid = from + (to - from) / 2
        return KdNode(
            city = list[mid],
            axis = axis,
            left = buildTree(list, from, mid, depth + 1),
            right = buildTree(list, mid + 1, to, depth + 1),
        )
    }

    companion object {
        private const val EARTH_RADIUS_KM = 6371.0088
        private const val BINARY_MAGIC = 0x5047454F // "PGEO"

        fun chordSqToKm(chordSq: Double): Double {
            val halfChord = (sqrt(chordSq.coerceAtLeast(0.0)) / 2.0).coerceIn(0.0, 1.0)
            return 2.0 * EARTH_RADIUS_KM * asin(halfChord)
        }

        fun fromAssets(assetLoader: AssetLoader): OfflineGeocoder {
            val stream = assetLoader.openAsset(AssetLoader.GAZETTEER_PATH) ?: return createFallback()
            return try {
                val parsed = stream.use { parseBinaryGazetteer(it) }
                if (parsed.isEmpty()) createFallback() else OfflineGeocoder(parsed, isFallback = false)
            } catch (_: Throwable) {
                createFallback()
            }
        }

        fun parseBinaryGazetteer(input: InputStream): List<GazetteerCity> {
            val dis = DataInputStream(BufferedInputStream(input))
            val magic = dis.readInt()
            if (magic != BINARY_MAGIC) return emptyList()
            val version = dis.readUnsignedShort()
            if (version != 1) return emptyList()
            val count = dis.readInt().coerceAtLeast(0)
            val cities = ArrayList<GazetteerCity>(count)
            repeat(count) {
                val lat = dis.readFloat().toDouble()
                val lng = dis.readFloat().toDouble()
                val name = readUtf(dis)
                val admin = readUtf(dis)
                val country = readUtf(dis)
                cities += GazetteerCity(name = name, adminRegion = admin, countryCode = country, lat = lat, lng = lng)
            }
            return cities
        }

        private fun readUtf(dis: DataInputStream): String {
            val len = dis.readUnsignedShort()
            if (len == 0) return ""
            val bytes = ByteArray(len)
            dis.readFully(bytes)
            return String(bytes, Charsets.UTF_8)
        }

        /** Tiny built-in Philippine fallback gazetteer so geocoding works without cities.bin. */
        fun createFallback(): OfflineGeocoder = OfflineGeocoder(
            cities = listOf(
                GazetteerCity("Manila", "Metro Manila", "PH", 14.5995, 120.9842),
                GazetteerCity("Quezon City", "Metro Manila", "PH", 14.6760, 121.0437),
                GazetteerCity("Makati", "Metro Manila", "PH", 14.5547, 121.0244),
                GazetteerCity("Cebu City", "Cebu", "PH", 10.3157, 123.8854),
                GazetteerCity("Davao City", "Davao del Sur", "PH", 7.1907, 125.4553),
                GazetteerCity("Baguio", "Benguet", "PH", 16.4023, 120.5960),
                GazetteerCity("Iloilo City", "Iloilo", "PH", 10.7202, 122.5621),
                GazetteerCity("Boracay", "Aklan", "PH", 11.9674, 121.9248),
                GazetteerCity("Puerto Princesa", "Palawan", "PH", 9.7392, 118.7353),
                GazetteerCity("Tagaytay", "Cavite", "PH", 14.1153, 120.9621),
                GazetteerCity("Siargao", "Surigao del Norte", "PH", 9.8482, 126.0458),
                GazetteerCity("Cagayan de Oro", "Misamis Oriental", "PH", 8.4542, 124.6319),
            ),
            isFallback = true,
        )
    }
}
