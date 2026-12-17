package io.github.shaoxianshi.health.core.data.places

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** WGS-84 → GCJ-02；中国大陆以外（含港澳台）原样返回。 */
internal object Gcj02 {
    private const val A = 6378245.0
    private const val EE = 0.00669342162296594323
    private val mainland = doubleArrayOf(73.66, 135.05, 3.86, 53.55)
    private val hongKong = listOf(
        Pair(22.500, 113.940), Pair(22.500, 114.030), Pair(22.510, 114.070),
        Pair(22.530, 114.110), Pair(22.550, 114.160), Pair(22.550, 114.200),
        Pair(22.545, 114.230), Pair(22.530, 114.270), Pair(22.440, 114.440),
        Pair(22.300, 114.400), Pair(22.200, 114.300), Pair(22.150, 114.150),
        Pair(22.130, 113.950), Pair(22.160, 113.850), Pair(22.350, 113.830),
        Pair(22.440, 113.970),
    )
    private val macau = listOf(
        Pair(22.220, 113.545), Pair(22.220, 113.565), Pair(22.190, 113.600),
        Pair(22.110, 113.575), Pair(22.100, 113.545), Pair(22.160, 113.535),
    )
    private val taiwan = doubleArrayOf(119.30, 122.10, 21.80, 25.40)
    private val matsu = doubleArrayOf(119.90, 120.10, 25.90, 26.40)

    fun wgsToGcj(latitude: Double, longitude: Double): Pair<Double, Double> {
        if (outsideMainland(latitude, longitude)) return latitude to longitude
        val x = longitude - 105.0
        val y = latitude - 35.0
        var deltaLat = axisLatitude(x, y)
        var deltaLon = axisLongitude(x, y)
        val radians = latitude * PI / 180.0
        val magic = 1.0 - EE * sin(radians).pow(2)
        val sqrtMagic = sqrt(magic)
        deltaLat = deltaLat * 180.0 /
            (A * (1.0 - EE) / (magic * sqrtMagic) * PI)
        deltaLon = deltaLon * 180.0 /
            (A / sqrtMagic * cos(radians) * PI)
        return (latitude + deltaLat) to (longitude + deltaLon)
    }

    private fun outsideMainland(latitude: Double, longitude: Double): Boolean {
        if (longitude <= mainland[0] || longitude >= mainland[1]) return true
        if (latitude <= mainland[2] || latitude >= mainland[3]) return true
        if (insidePolygon(latitude, longitude, hongKong)) return true
        if (insidePolygon(latitude, longitude, macau)) return true
        if (longitude in taiwan[0]..taiwan[1] && latitude in taiwan[2]..taiwan[3]) {
            return true
        }
        if (longitude in matsu[0]..matsu[1] && latitude in matsu[2]..matsu[3]) return true
        return false
    }

    private fun insidePolygon(
        latitude: Double,
        longitude: Double,
        polygon: List<Pair<Double, Double>>,
    ): Boolean {
        var inside = false
        polygon.indices.forEach { index ->
            val (latA, lonA) = polygon[index]
            val (latB, lonB) = polygon[(index + 1) % polygon.size]
            if ((latA > latitude) != (latB > latitude)) {
                val crossing = lonA + (latitude - latA) * (lonB - lonA) / (latB - latA)
                if (longitude < crossing) inside = !inside
            }
        }
        return inside
    }

    private fun axisLatitude(x: Double, y: Double): Double {
        var value = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * sqrt(abs(x))
        value += (20.0 * sin(6.0 * x * PI) + 20.0 * sin(2.0 * x * PI)) * 2.0 / 3.0
        value += (20.0 * sin(y * PI) + 40.0 * sin(y / 3.0 * PI)) * 2.0 / 3.0
        value += (160.0 * sin(y / 12.0 * PI) + 320.0 * sin(y * PI / 30.0)) * 2.0 / 3.0
        return value
    }

    private fun axisLongitude(x: Double, y: Double): Double {
        var value = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * sqrt(abs(x))
        value += (20.0 * sin(6.0 * x * PI) + 20.0 * sin(2.0 * x * PI)) * 2.0 / 3.0
        value += (20.0 * sin(y * PI) + 40.0 * sin(y / 3.0 * PI)) * 2.0 / 3.0
        value += (150.0 * sin(x / 12.0 * PI) + 300.0 * sin(x / 30.0 * PI)) * 2.0 / 3.0
        return value
    }
}
