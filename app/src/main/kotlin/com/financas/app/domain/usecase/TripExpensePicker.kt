package com.financas.app.domain.usecase

import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.model.TripPhase

enum class TripPickScope { DURING, BEFORE, AFTER, ALL }

data class TripPickDay(val epochDay: Long, val totalCents: Long, val expenses: List<TransactionEntity>)

object TripExpensePicker {

    fun scopes(trip: TripEntity): List<TripPickScope> = when {
        trip.startEpochDay == null -> listOf(TripPickScope.ALL)
        trip.endEpochDay == null -> listOf(TripPickScope.DURING, TripPickScope.BEFORE, TripPickScope.ALL)
        else -> listOf(TripPickScope.DURING, TripPickScope.BEFORE, TripPickScope.AFTER, TripPickScope.ALL)
    }

    fun matchesScope(trip: TripEntity, epochDay: Long, scope: TripPickScope): Boolean {
        val phase = TripSummaryCalculator().phaseOf(trip, epochDay)
        return when (scope) {
            TripPickScope.ALL -> true
            TripPickScope.DURING -> phase == TripPhase.DURING
            TripPickScope.BEFORE -> phase == TripPhase.BEFORE
            TripPickScope.AFTER -> phase == TripPhase.AFTER
        }
    }

    fun groupByDay(expenses: List<TransactionEntity>, oldestFirst: Boolean): List<TripPickDay> {
        val days = expenses.groupBy { it.epochDay }.map { (day, items) ->
            TripPickDay(day, items.sumOf { it.amountCents }, items.sortedByDescending { it.amountCents })
        }
        return if (oldestFirst) days.sortedBy { it.epochDay } else days.sortedByDescending { it.epochDay }
    }

    fun toggle(selected: Set<Long>, ids: Collection<Long>): Set<Long> =
        if (ids.isNotEmpty() && selected.containsAll(ids)) selected - ids.toSet() else selected + ids
}
