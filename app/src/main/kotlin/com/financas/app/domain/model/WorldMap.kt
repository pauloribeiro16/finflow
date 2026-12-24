package com.financas.app.domain.model

import kotlin.math.cos

class CountryShape(val iso: String, val rings: List<List<GeoPoint>>) {
    val spanDegrees: Double = rings.maxByOrNull { it.size }?.let { ring ->
        val latitudes = ring.map { it.latitude }
        val longitudes = ring.map { it.longitude }
        val height = latitudes.max() - latitudes.min()
        val width = (longitudes.max() - longitudes.min()) * cos(Math.toRadians(latitudes.average()))
        maxOf(height, width)
    } ?: 0.0

    operator fun contains(point: GeoPoint): Boolean = rings.fold(false) { inside, ring -> inside != inRing(ring, point) }

    private fun inRing(ring: List<GeoPoint>, point: GeoPoint): Boolean {
        var inside = false
        var previous = ring.last()
        ring.forEach { current ->
            if ((current.latitude > point.latitude) != (previous.latitude > point.latitude)) {
                val crossing = (previous.longitude - current.longitude) * (point.latitude - current.latitude) /
                    (previous.latitude - current.latitude) + current.longitude
                if (point.longitude < crossing) inside = !inside
            }
            previous = current
        }
        return inside
    }
}

class WorldMap(val shapes: List<CountryShape>) {
    fun countryAt(point: GeoPoint): Country? = shapes.firstOrNull { point in it }?.let { Countries.find(it.iso) }

    fun spanOf(iso: String): Double? = shapes.filter { it.iso == iso }.maxOfOrNull { it.spanDegrees }

    companion object {
        const val ASSET = "world_borders.txt"
        private const val UNITS_PER_DEGREE = 20.0

        fun parse(text: String): WorldMap = WorldMap(
            text.lineSequence().filter { it.isNotBlank() }.map { line ->
                CountryShape(
                    iso = line.substringBefore('|'),
                    rings = line.substringAfter('|').split(';').map { ring ->
                        ring.split(' ').map { pair ->
                            GeoPoint(
                                latitude = pair.substringAfter(',').toInt() / UNITS_PER_DEGREE,
                                longitude = pair.substringBefore(',').toInt() / UNITS_PER_DEGREE
                            )
                        }
                    }
                )
            }.toList()
        )
    }
}
