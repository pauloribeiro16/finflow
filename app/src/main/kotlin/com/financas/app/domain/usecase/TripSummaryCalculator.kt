package com.financas.app.domain.usecase

import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.model.TripCategoryShare
import com.financas.app.domain.model.TripComparisonRow
import com.financas.app.domain.model.TripDayGroup
import com.financas.app.domain.model.TripDayTotal
import com.financas.app.domain.model.TripPhase
import com.financas.app.domain.model.TripSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class TripSummaryCalculator {

    companion object {
        const val UNKNOWN_CATEGORY_ID = "__unknown__"
        private const val UNKNOWN_COLOR = 0xFF607D8BL
    }

    fun summarize(
        trip: TripEntity,
        allTransactions: List<TransactionEntity>,
        categories: List<CategoryEntity>
    ): TripSummary {
        val expenses = NetExpenseCalculator.resolveEffectiveExpenses(allTransactions)
            .filter { it.tripId == trip.id && it.amountCents > 0L }
            .sortedWith(compareBy<TransactionEntity> { it.epochDay }.thenBy { it.id })
        val total = expenses.sumOf { it.amountCents }

        val start = trip.startEpochDay
        val end = trip.endEpochDay
        val days = if (start != null && end != null && end >= start) (end - start + 1).toInt() else null

        val before = if (start != null) expenses.filter { it.epochDay < start }.sumOf { it.amountCents } else 0L
        val after = if (end != null) expenses.filter { it.epochDay > end }.sumOf { it.amountCents } else 0L

        val budget = trip.budgetCents?.takeIf { it > 0L }
        val during = total - before - after
        val daily = dailySeries(expenses, start, end, days)

        return TripSummary(
            tripId = trip.id,
            totalCents = total,
            expenseCount = expenses.size,
            days = days,
            perDayCents = days?.let { total / it },
            beforeStartCents = before,
            duringCents = during,
            afterEndCents = after,
            byCategory = categoryBreakdown(expenses, categories, total),
            daily = daily,
            expenses = expenses,
            firstEpochDay = expenses.firstOrNull()?.epochDay,
            lastEpochDay = expenses.lastOrNull()?.epochDay,
            budgetCents = budget,
            budgetUsedPercent = budget?.let { total.toDouble() / it.toDouble() * 100.0 },
            budgetRemainingCents = budget?.let { it - total },
            byLeafCategory = leafBreakdown(expenses, categories, total),
            duringPerDayCents = days?.let { during / it },
            topDay = daily.filter { it.amountCents > 0L }
                .maxWithOrNull(compareBy<TripDayTotal> { it.amountCents }.thenByDescending { it.epochDay }),
            dayGroups = dayGroups(expenses, trip)
        )
    }

    fun phaseOf(trip: TripEntity, epochDay: Long): TripPhase = when {
        trip.startEpochDay != null && epochDay < trip.startEpochDay -> TripPhase.BEFORE
        trip.endEpochDay != null && epochDay > trip.endEpochDay -> TripPhase.AFTER
        else -> TripPhase.DURING
    }

    fun dailyBudgetLeftCents(trip: TripEntity, summary: TripSummary, todayEpochDay: Long): Long? {
        val budget = trip.budgetCents?.takeIf { it > 0L } ?: return null
        val start = trip.startEpochDay ?: return null
        val end = trip.endEpochDay ?: return null
        if (todayEpochDay < start || todayEpochDay > end) return null
        val daysLeft = end - todayEpochDay + 1
        return (budget - summary.totalCents) / daysLeft
    }

    fun suggestTripsForDay(epochDay: Long, trips: List<TripEntity>): List<TripEntity> =
        trips.filter { trip ->
            !trip.archived &&
                trip.startEpochDay != null && trip.endEpochDay != null &&
                epochDay in trip.startEpochDay..trip.endEpochDay
        }.sortedWith(compareBy<TripEntity> { it.startEpochDay }.thenBy { it.name })

    fun compare(trips: List<TripEntity>, summaries: List<TripSummary>): List<TripComparisonRow> {
        val tripsById = trips.associateBy { it.id }
        return rankByTotal(summaries).mapNotNull { s ->
            val trip = tripsById[s.tripId] ?: return@mapNotNull null
            val top = s.byLeafCategory.firstOrNull()
            TripComparisonRow(
                tripId = s.tripId,
                name = trip.name,
                totalCents = s.totalCents,
                days = s.days,
                duringPerDayCents = s.duringPerDayCents,
                topLeafName = top?.name,
                topLeafPercent = top?.percentage
            )
        }
    }

    fun shareText(trip: TripEntity, summary: TripSummary, masked: Boolean, topLeaves: Int = 5): String {
        fun money(cents: Long) = MoneyCents.formatCents(cents, masked)
        val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        fun date(day: Long) = LocalDate.ofEpochDay(day).format(dateFormat)
        val lines = mutableListOf<String>()
        lines += trip.name
        val start = trip.startEpochDay
        val end = trip.endEpochDay
        if (start != null && end != null && summary.days != null) {
            lines += "${date(start)} – ${date(end)} · ${summary.days} ${tr("dias", "days")}"
        }
        lines += "${tr("Total", "Total")}: ${money(summary.totalCents)} (${summary.expenseCount} ${tr("gastos", "expenses")})"
        summary.duringPerDayCents?.let { lines += "${tr("Por dia", "Per day")}: ${money(it)}" }
        if (summary.beforeStartCents > 0L) lines += "${tr("Antes", "Before")}: ${money(summary.beforeStartCents)}"
        if (summary.afterEndCents > 0L) lines += "${tr("Depois", "After")}: ${money(summary.afterEndCents)}"
        summary.budgetCents?.let { lines += "${tr("Orçamento", "Budget")}: ${money(it)}" }
        val leaves = summary.byLeafCategory.take(topLeaves)
        if (leaves.isNotEmpty()) {
            lines += ""
            leaves.forEach { lines += "• ${it.name}: ${money(it.amountCents)} (${MoneyCents.formatPercent(it.percentage)})" }
        }
        return lines.joinToString("\n")
    }

    fun rankByTotal(summaries: List<TripSummary>): List<TripSummary> =
        summaries.sortedWith(compareByDescending<TripSummary> { it.totalCents }.thenBy { it.tripId })

    private fun categoryBreakdown(
        expenses: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        total: Long
    ): List<TripCategoryShare> {
        if (total <= 0L) return emptyList()
        val byId = categories.associateBy { it.id }
        fun rootOf(categoryId: String): CategoryEntity? {
            val cat = byId[categoryId] ?: return null
            return cat.parentId?.let { byId[it] } ?: cat
        }
        return expenses
            .groupBy { rootOf(it.categoryId)?.id ?: UNKNOWN_CATEGORY_ID }
            .map { (rootId, items) ->
                val root = byId[rootId]
                val amount = items.sumOf { it.amountCents }
                val subs = items
                    .groupBy { if (byId[it.categoryId]?.parentId != null) it.categoryId else rootId }
                    .map { (subId, subItems) ->
                        val sub = byId[subId]
                        val subAmount = subItems.sumOf { it.amountCents }
                        TripCategoryShare(
                            categoryId = subId,
                            name = sub?.name ?: "Outros",
                            colorHex = sub?.colorHex ?: UNKNOWN_COLOR,
                            amountCents = subAmount,
                            percentage = percent(subAmount, total)
                        )
                    }
                    .sortedByDescending { it.amountCents }
                TripCategoryShare(
                    categoryId = rootId,
                    name = root?.name ?: "Outros",
                    colorHex = root?.colorHex ?: UNKNOWN_COLOR,
                    amountCents = amount,
                    percentage = percent(amount, total),
                    subcategories = subs
                )
            }
            .sortedByDescending { it.amountCents }
    }

    private fun leafBreakdown(
        expenses: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        total: Long
    ): List<TripCategoryShare> {
        if (total <= 0L) return emptyList()
        val byId = categories.associateBy { it.id }
        return expenses
            .groupBy { if (byId.containsKey(it.categoryId)) it.categoryId else UNKNOWN_CATEGORY_ID }
            .map { (id, items) ->
                val cat = byId[id]
                val amount = items.sumOf { it.amountCents }
                TripCategoryShare(
                    categoryId = id,
                    name = cat?.name ?: "Outros",
                    colorHex = cat?.colorHex ?: UNKNOWN_COLOR,
                    amountCents = amount,
                    percentage = percent(amount, total)
                )
            }
            .sortedWith(compareByDescending<TripCategoryShare> { it.amountCents }.thenBy { it.categoryId })
    }

    private fun dayGroups(expenses: List<TransactionEntity>, trip: TripEntity): List<TripDayGroup> =
        expenses.groupBy { it.epochDay }.toSortedMap().map { (day, items) ->
            TripDayGroup(day, phaseOf(trip, day), items.sumOf { it.amountCents }, items)
        }

    private fun dailySeries(
        expenses: List<TransactionEntity>,
        start: Long?,
        end: Long?,
        days: Int?
    ): List<TripDayTotal> {
        val perDay = expenses.groupBy { it.epochDay }.mapValues { (_, v) -> v.sumOf { it.amountCents } }
        return if (start != null && end != null && days != null) {
            (start..end).map { day -> TripDayTotal(day, perDay[day] ?: 0L) }
        } else {
            perDay.toSortedMap().map { (day, amount) -> TripDayTotal(day, amount) }
        }
    }

    private fun percent(part: Long, total: Long): Double =
        if (total <= 0L) 0.0 else part.toDouble() / total.toDouble() * 100.0
}
