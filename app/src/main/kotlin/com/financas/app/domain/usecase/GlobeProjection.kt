package com.financas.app.domain.usecase

import com.financas.app.domain.model.GeoPoint
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GlobePoint(val x: Double, val y: Double, val depth: Double) {
    val isVisible: Boolean get() = depth > 0.0 || x * x + y * y > 1.0
}

data class GlobeVector(val x: Double, val y: Double, val z: Double)

class GlobeProjection(centerLatitude: Double, centerLongitude: Double) {
    private val sinLat = sin(Math.toRadians(centerLatitude))
    private val cosLat = cos(Math.toRadians(centerLatitude))
    private val sinLon = sin(Math.toRadians(centerLongitude))
    private val cosLon = cos(Math.toRadians(centerLongitude))

    fun project(vector: GlobeVector): GlobePoint {
        val forward = vector.x * cosLon + vector.y * sinLon
        return GlobePoint(
            x = vector.y * cosLon - vector.x * sinLon,
            y = cosLat * vector.z - sinLat * forward,
            depth = sinLat * vector.z + cosLat * forward
        )
    }

    fun project(point: GeoPoint): GlobePoint = project(vectorOf(point))

    fun unproject(x: Double, y: Double): GeoPoint? {
        val squared = x * x + y * y
        if (squared > 1.0) return null
        val depth = sqrt(1.0 - squared)
        val forward = cosLat * depth - sinLat * y
        val up = sinLat * depth + cosLat * y
        return GeoPoint(
            latitude = Math.toDegrees(asin(up.coerceIn(-1.0, 1.0))),
            longitude = Math.toDegrees(atan2(forward * sinLon + x * cosLon, forward * cosLon - x * sinLon))
        )
    }

    companion object {
        fun vectorOf(point: GeoPoint): GlobeVector {
            val lat = Math.toRadians(point.latitude)
            val lon = Math.toRadians(point.longitude)
            return GlobeVector(cos(lat) * cos(lon), cos(lat) * sin(lon), sin(lat))
        }

        fun arc(from: GeoPoint, to: GeoPoint, steps: Int = 32, lift: Double = 0.18): List<GlobeVector> {
            val a = vectorOf(from)
            val b = vectorOf(to)
            val angle = acos((a.x * b.x + a.y * b.y + a.z * b.z).coerceIn(-1.0, 1.0))
            if (angle < 1e-6 || PI - angle < 1e-6) return listOf(a, b)
            val height = lift * (angle / PI)
            return (0..steps).map { index ->
                val t = index.toDouble() / steps
                val wa = sin((1 - t) * angle) / sin(angle)
                val wb = sin(t * angle) / sin(angle)
                val radius = 1.0 + height * sin(PI * t)
                GlobeVector((a.x * wa + b.x * wb) * radius, (a.y * wa + b.y * wb) * radius, (a.z * wa + b.z * wb) * radius)
            }
        }

        fun shortestTurn(from: Float, to: Float): Float {
            val delta = ((to - from) % 360f + 540f) % 360f - 180f
            return from + delta
        }
    }
}
