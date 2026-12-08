package com.financas.app.domain.usecase

import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.model.TripCategoryShare
import com.financas.app.domain.model.TripDayTotal
import com.financas.app.domain.model.TripSummary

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

        return TripSummary(
            tripId = trip.id,
            totalCents = total,
            expenseCount = expenses.size,
            days = days,
            perDayCents = days?.let { total / it },
            beforeStartCents = before,
            duringCents = total - before - after,
            afterEndCents = after,
            byCategory = categoryBreakdown(expenses, categories, total),
            daily = dailySeries(expenses, start, end, days),
            expenses = expenses,
            firstEpochDay = expenses.firstOrNull()?.epochDay,
            lastEpochDay = expenses.lastOrNull()?.epochDay,
            budgetCents = budget,
            budgetUsedPercent = budget?.let { total.toDouble() / it.toDouble() * 100.0 },
            budgetRemainingCents = budget?.let { it - total }
        )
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
