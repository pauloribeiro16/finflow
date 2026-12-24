package com.financas.app.domain

import com.financas.app.data.entity.TransactionEntity
import com.financas.app.domain.usecase.CumulativeSpendingCalculator
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class CumulativeSpendingCalculatorTest {
    private fun tx(id: Long, day: Int, cents: Long, type: String = "EXPENSE", month: Int = 6) = TransactionEntity(
        id = id,
        type = type,
        amountCents = cents,
        yearMonth = 202600 + month,
        epochDay = LocalDate.of(2026, month, day).toEpochDay(),
        categoryId = "exp_food",
        contextTag = "",
        merchant = "Café Central",
        paymentMethod = "CARD"
    )

    private fun daily(items: List<TransactionEntity>, today: LocalDate, refunds: Map<Long, Long> = emptyMap()) =
        CumulativeSpendingCalculator.daily(202606, items, refunds, today)

    @Test
    fun currentMonth_stopsToday_andSubtractsRefunds() {
        val result = daily(
            listOf(tx(1, 1, 1000), tx(2, 3, 500), tx(3, 3, 9999, "INCOME"), tx(4, 2, 700, month = 5)),
            LocalDate.of(2026, 6, 4),
            mapOf(2L to 200L)
        )
        assertEquals(listOf(1000L, 1000L, 1300L, 1300L), result)
    }

    @Test
    fun currentMonth_reachesLaterDatedExpense() {
        assertEquals(6, daily(listOf(tx(1, 6, 100)), LocalDate.of(2026, 6, 2)).size)
    }

    @Test
    fun pastMonth_coversEveryDay() {
        val result = daily(listOf(tx(1, 10, 100)), LocalDate.of(2026, 8, 1))
        assertEquals(30, result.size)
        assertEquals(100L, result.last())
    }

    @Test
    fun futureMonth_stopsAtLastExpense() {
        assertEquals(listOf(0L, 100L), daily(listOf(tx(1, 2, 100)), LocalDate.of(2026, 5, 1)))
        assertEquals(listOf(0L), daily(emptyList(), LocalDate.of(2026, 5, 1)))
    }
}
