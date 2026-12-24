package com.financas.app.domain

import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.model.Countries
import com.financas.app.domain.model.GeoPoint
import com.financas.app.domain.model.WorldMap
import com.financas.app.domain.usecase.GlobeProjection
import com.financas.app.domain.usecase.TravelStatsCalculator
import java.io.File
import java.util.Locale
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TravelGlobeTest {
    private fun trip(id: String, emoji: String, start: Long?, end: Long?) =
        TripEntity(id = id, name = id, emoji = emoji, startEpochDay = start, endEpochDay = end, createdEpochDay = 0)

    @Test
    fun flags_roundTrip_forEveryCountry() {
        assertEquals(Countries.all.size, Countries.all.map { it.iso }.distinct().size)
        Countries.all.forEach { country ->
            assertEquals(listOf(country), Countries.inEmoji(country.flag))
            assertTrue(country.name(Locale.ENGLISH).length > 2)
        }
        assertEquals(listOf("AT", "HU"), Countries.inEmoji("🇦🇹🇭🇺").map { it.iso })
        assertTrue(Countries.inEmoji("✈️").isEmpty())
        assertTrue(Countries.inEmoji("🏖️🇦").isEmpty())
        assertEquals(16, Countries.toEmoji(Countries.all).length)
        assertEquals("JP", Countries.find("JP")?.iso)
    }

    private val map = WorldMap.parse(listOf(File("src/main/assets/world_borders.txt"), File("app/src/main/assets/world_borders.txt")).first { it.exists() }.readText())

    @Test
    fun map_findsTheCountryUnderAPoint() {
        mapOf(
            GeoPoint(38.7, -9.1) to "PT", GeoPoint(37.75, -25.5) to "PT", GeoPoint(40.4, -3.7) to "ES", GeoPoint(-15.8, -47.9) to "BR",
            GeoPoint(35.7, 139.5) to "JP", GeoPoint(-29.6, 28.2) to "LS", GeoPoint(-26.2, 28.0) to "ZA", GeoPoint(48.8, 2.3) to "FR"
        ).forEach { (point, iso) -> assertEquals(iso, map.countryAt(point)?.iso) }
        assertEquals(null, map.countryAt(GeoPoint(30.0, -40.0)))
    }

    @Test
    fun map_hasAShapeForEveryCountry() {
        val drawn = map.shapes.map { it.iso }.toSet()
        assertEquals(emptyList<String>(), Countries.all.map { it.iso }.filterNot { it in drawn })
        assertTrue(map.shapes.all { shape -> shape.rings.all { it.size >= 3 } })
        assertTrue(map.spanOf("BR")!! > map.spanOf("MT")!!)
        assertEquals(null, map.spanOf("ZZ"))
    }

    @Test
    fun unproject_undoesProject() {
        val projection = GlobeProjection(25.0, 170.0)
        val point = GeoPoint(10.0, -175.0)
        val flat = projection.project(point)
        val back = projection.unproject(flat.x, flat.y)!!
        assertEquals(point.latitude, back.latitude, 1e-6)
        assertEquals(point.longitude, back.longitude, 1e-6)
        assertEquals(null, projection.unproject(0.9, 0.9))
    }

    @Test
    fun marks_countOnce_andTurnPlannedIntoVisited() {
        val stats = TravelStatsCalculator.calculate(listOf(trip("a", "🇮🇹", 1, 2), trip("b", "🇯🇵", 50, 60)), 10, setOf("IT", "JP", "BR", "ZZ"))
        assertEquals(3, stats.visitedCount)
        assertEquals(0, stats.plannedCount)
        assertEquals(3, stats.continentCount)
        assertTrue(stats.countries.first { it.country.iso == "BR" }.tripIds.isEmpty())
    }

    @Test
    fun projection_centersTheFocus_andHidesTheOtherSide() {
        val projection = GlobeProjection(38.0, -9.0)
        val center = projection.project(GeoPoint(38.0, -9.0))
        assertEquals(0.0, center.x, 1e-9)
        assertEquals(0.0, center.y, 1e-9)
        assertEquals(1.0, center.depth, 1e-9)
        assertFalse(projection.project(GeoPoint(-38.0, 171.0)).isVisible)
        assertTrue(projection.project(GeoPoint(38.0, 10.0)).x > 0)
        assertTrue(projection.project(GeoPoint(60.0, -9.0)).y > 0)
    }

    @Test
    fun arc_startsAndEndsOnTheSurface_andRisesBetween() {
        val from = GeoPoint(39.0, -8.0)
        val arc = GlobeProjection.arc(from, GeoPoint(37.0, 138.0))
        fun radius(index: Int) = arc[index].let { sqrt(it.x * it.x + it.y * it.y + it.z * it.z) }
        assertEquals(1.0, radius(0), 1e-9)
        assertEquals(1.0, radius(arc.lastIndex), 1e-9)
        assertTrue(radius(arc.size / 2) > 1.05)
        assertEquals(2, GlobeProjection.arc(from, from).size)
    }

    @Test
    fun turn_takesTheShortWay() {
        assertEquals(190f, GlobeProjection.shortestTurn(170f, -170f), 0.001f)
        assertEquals(-190f, GlobeProjection.shortestTurn(-170f, 170f), 0.001f)
    }

    @Test
    fun stats_countVisitedPlannedAndDaysWithoutRepeating() {
        val stats = TravelStatsCalculator.calculate(
            listOf(
                trip("a", "🇮🇹", 10, 14),
                trip("b", "🇮🇹🇬🇷", 13, 16),
                trip("now", "🇧🇷", 98, 110),
                trip("next", "🇯🇵", 120, 130),
                trip("undated", "🇲🇦", null, null),
                trip("symbol", "🎉", 40, 40)
            ),
            todayEpochDay = 100
        )
        assertEquals(4, stats.visitedCount)
        assertEquals(1, stats.plannedCount)
        assertEquals(3, stats.continentCount)
        assertEquals(7 + 3 + 1, stats.daysAway)
        assertEquals(listOf("a", "b"), stats.countries.first { it.country.iso == "IT" }.tripIds)
        assertTrue(stats.countries.first { it.country.iso == "JP" }.isPlanned)
    }
}
