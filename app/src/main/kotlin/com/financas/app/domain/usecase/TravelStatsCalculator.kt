package com.financas.app.domain.usecase

import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.model.Countries
import com.financas.app.domain.model.Country

data class TravelCountry(val country: Country, val tripIds: List<String>, val isPlanned: Boolean, val isMarked: Boolean = false)

data class TravelStats(
    val countries: List<TravelCountry> = emptyList(),
    val visitedCount: Int = 0,
    val plannedCount: Int = 0,
    val continentCount: Int = 0,
    val daysAway: Int = 0
)

object TravelStatsCalculator {
    fun calculate(trips: List<TripEntity>, todayEpochDay: Long, markedIsos: Set<String> = emptySet()): TravelStats {
        val fromTrips = trips
            .flatMap { trip -> Countries.inEmoji(trip.emoji).map { it to trip } }
            .groupBy({ it.first }, { it.second })
            .map { (country, itsTrips) ->
                val isMarked = country.iso in markedIsos
                TravelCountry(country, itsTrips.map { it.id }, !isMarked && itsTrips.all { isPlanned(it, todayEpochDay) }, isMarked)
            }
        val known = fromTrips.map { it.country.iso }.toSet()
        val countries = fromTrips + (markedIsos - known).sorted().mapNotNull { Countries.find(it) }
            .map { TravelCountry(it, emptyList(), isPlanned = false, isMarked = true) }
        val visited = countries.filterNot { it.isPlanned }
        return TravelStats(
            countries = countries,
            visitedCount = visited.size,
            plannedCount = countries.size - visited.size,
            continentCount = visited.map { it.country.continent }.distinct().size,
            daysAway = daysAway(trips, todayEpochDay)
        )
    }

    fun isPlanned(trip: TripEntity, todayEpochDay: Long): Boolean =
        trip.startEpochDay != null && trip.startEpochDay > todayEpochDay

    private fun daysAway(trips: List<TripEntity>, today: Long): Int {
        var days = 0L
        var coveredUntil = Long.MIN_VALUE
        trips.mapNotNull { trip ->
            val start = trip.startEpochDay ?: return@mapNotNull null
            val end = minOf(trip.endEpochDay ?: return@mapNotNull null, today)
            (start to end).takeIf { end >= start }
        }.sortedBy { it.first }.forEach { (start, end) ->
            val from = maxOf(start, if (coveredUntil == Long.MIN_VALUE) start else coveredUntil + 1)
            if (end >= from) days += end - from + 1
            coveredUntil = maxOf(coveredUntil, end)
        }
        return days.toInt()
    }
}
