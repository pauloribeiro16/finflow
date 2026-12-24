package com.financas.app.domain.usecase

import com.financas.app.data.entity.TransactionEntity
import java.time.LocalDate
import java.time.YearMonth

object CumulativeSpendingCalculator {
    fun daily(
        yearMonth: Int,
        transactions: List<TransactionEntity>,
        refundsByTransaction: Map<Long, Long>,
        today: LocalDate
    ): List<Long> {
        val month = YearMonth.of(yearMonth / 100, yearMonth % 100)
        val first = month.atDay(1).toEpochDay()
        val totals = LongArray(month.lengthOfMonth())
        var lastUsed = 0
        transactions.forEach { tx ->
            val index = (tx.epochDay - first).toInt()
            if (index in totals.indices && tx.type.equals("EXPENSE", ignoreCase = true)) {
                totals[index] += NetExpenseCalculator.calculateNetExpenseCents(tx.amountCents, refundsByTransaction[tx.id] ?: 0L)
                lastUsed = maxOf(lastUsed, index)
            }
        }
        val lastDay = when {
            today.isBefore(month.atDay(1)) -> lastUsed
            today.isAfter(month.atEndOfMonth()) -> totals.lastIndex
            else -> maxOf(lastUsed, today.dayOfMonth - 1)
        }
        var running = 0L
        return (0..lastDay).map { running += totals[it]; running }
    }
}
