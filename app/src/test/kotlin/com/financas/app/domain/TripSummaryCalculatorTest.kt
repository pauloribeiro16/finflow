package com.financas.app.domain

import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.model.TripDayTotal
import com.financas.app.domain.usecase.TripSummaryCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripSummaryCalculatorTest {

    private val calculator = TripSummaryCalculator()

    private val categories = listOf(
        CategoryEntity("exp_travel", null, "Férias & Viagens", "flight", 0xFFF44336, "EXPENSE"),
        CategoryEntity("exp_travel_food", "exp_travel", "Alimentação", "food", 0xFFE57373, "EXPENSE"),
        CategoryEntity("exp_travel_museums", "exp_travel", "Museus", "museum", 0xFFEF5350, "EXPENSE"),
        CategoryEntity("exp_transport", null, "Transportes", "bus", 0xFF2196F3, "EXPENSE")
    )

    private val tripA = TripEntity(id = "tripA", name = "Viagem A", startEpochDay = 100, endEpochDay = 104, createdEpochDay = 90)

    private fun tx(
        id: Long,
        cents: Long,
        day: Long,
        category: String = "exp_travel_food",
        trip: String? = "tripA",
        type: String = "EXPENSE",
        linked: Long? = null
    ) = TransactionEntity(
        id = id, type = type, amountCents = cents, yearMonth = 202612, epochDay = day,
        categoryId = category, contextTag = "FERIAS", merchant = "m$id", paymentMethod = "CARD",
        linkedTransactionId = linked, tripId = trip
    )

    @Test
    fun total_countsOnlyTripExpenses_netOfLinkedRefunds() {
        val all = listOf(
            tx(1, 10_000, 101),
            tx(2, 5_000, 102),
            tx(3, 2_000, 102, trip = "tripB"),
            tx(4, 7_000, 101, trip = null),
            tx(5, 20_000, 103, type = "TRANSFER"),
            tx(6, 30_000, 103, type = "INCOME"),
            tx(7, 1_500, 104, type = "INCOME", trip = null, linked = 2)
        )

        val s = calculator.summarize(tripA, all, categories)

        assertEquals(13_500L, s.totalCents)
        assertEquals(2, s.expenseCount)
        assertEquals(listOf(1L, 2L), s.expenses.map { it.id })
    }

    @Test
    fun fullyRefundedExpense_disappearsFromTrip() {
        val all = listOf(tx(1, 4_000, 101), tx(2, 4_000, 102, type = "INCOME", trip = null, linked = 1))

        val s = calculator.summarize(tripA, all, categories)

        assertEquals(0L, s.totalCents)
        assertEquals(0, s.expenseCount)
        assertTrue(s.byCategory.isEmpty())
        assertNull(s.firstEpochDay)
    }

    @Test
    fun withDates_splitsBeforeDuringAfter_andComputesPerDay() {
        val all = listOf(
            tx(1, 30_000, 40),
            tx(2, 1_000, 100),
            tx(3, 2_000, 104),
            tx(4, 500, 110)
        )

        val s = calculator.summarize(tripA, all, categories)

        assertEquals(5, s.days)
        assertEquals(30_000L, s.beforeStartCents)
        assertEquals(3_000L, s.duringCents)
        assertEquals(500L, s.afterEndCents)
        assertEquals(33_500L / 5, s.perDayCents)
        assertEquals(40L, s.firstEpochDay)
        assertEquals(110L, s.lastEpochDay)
        assertEquals(
            listOf(TripDayTotal(100, 1_000), TripDayTotal(101, 0), TripDayTotal(102, 0), TripDayTotal(103, 0), TripDayTotal(104, 2_000)),
            s.daily
        )
    }

    @Test
    fun withoutDates_doesNotInventDays() {
        val trip = tripA.copy(startEpochDay = null, endEpochDay = null)
        val all = listOf(tx(1, 1_000, 200), tx(2, 3_000, 150), tx(3, 500, 200))

        val s = calculator.summarize(trip, all, categories)

        assertNull(s.days)
        assertNull(s.perDayCents)
        assertEquals(0L, s.beforeStartCents)
        assertEquals(4_500L, s.duringCents)
        assertEquals(0L, s.afterEndCents)
        assertEquals(listOf(TripDayTotal(150, 3_000), TripDayTotal(200, 1_500)), s.daily)
    }

    @Test
    fun onlyStartDate_countsBeforeButNoDays() {
        val trip = tripA.copy(endEpochDay = null)
        val s = calculator.summarize(trip, listOf(tx(1, 1_000, 99), tx(2, 2_000, 300)), categories)

        assertNull(s.days)
        assertEquals(1_000L, s.beforeStartCents)
        assertEquals(2_000L, s.duringCents)
        assertEquals(0L, s.afterEndCents)
        assertEquals(2, s.daily.size)
    }

    @Test
    fun endBeforeStart_isTreatedAsNoDays() {
        val trip = tripA.copy(startEpochDay = 110, endEpochDay = 100)
        val s = calculator.summarize(trip, listOf(tx(1, 1_000, 105)), categories)

        assertNull(s.days)
        assertNull(s.perDayCents)
    }

    @Test
    fun categories_groupByParentWithSubcategories_sortedDescending() {
        val all = listOf(
            tx(1, 6_000, 101, category = "exp_travel_food"),
            tx(2, 2_000, 101, category = "exp_travel_museums"),
            tx(3, 1_000, 102, category = "exp_travel_food"),
            tx(4, 1_000, 102, category = "exp_transport"),
            tx(5, 500, 103, category = "exp_travel"),
            tx(6, 500, 103, category = "deleted_category")
        )

        val s = calculator.summarize(tripA, all, categories)

        assertEquals(listOf("exp_travel", "exp_transport", TripSummaryCalculator.UNKNOWN_CATEGORY_ID), s.byCategory.map { it.categoryId })
        val travel = s.byCategory.first()
        assertEquals(9_500L, travel.amountCents)
        assertEquals(86.36, travel.percentage, 0.01)
        assertEquals(listOf("exp_travel_food", "exp_travel_museums", "exp_travel"), travel.subcategories.map { it.categoryId })
        assertEquals(7_000L, travel.subcategories.first().amountCents)
        assertEquals("Outros", s.byCategory.last().name)
        assertEquals(100.0, s.byCategory.sumOf { it.percentage }, 0.0001)
    }

    @Test
    fun budget_reportsUsageAndRemaining() {
        val trip = tripA.copy(budgetCents = 20_000)
        val s = calculator.summarize(trip, listOf(tx(1, 25_000, 101)), categories)

        assertEquals(20_000L, s.budgetCents)
        assertEquals(125.0, s.budgetUsedPercent!!, 0.0001)
        assertEquals(-5_000L, s.budgetRemainingCents)
    }

    @Test
    fun zeroOrMissingBudget_isIgnored() {
        val none = calculator.summarize(tripA, listOf(tx(1, 1_000, 101)), categories)
        val zero = calculator.summarize(tripA.copy(budgetCents = 0), listOf(tx(1, 1_000, 101)), categories)

        assertNull(none.budgetCents)
        assertNull(none.budgetUsedPercent)
        assertNull(none.budgetRemainingCents)
        assertNull(zero.budgetCents)
    }

    @Test
    fun rankByTotal_ordersDescending_emptyTripIsZero() {
        val tripB = TripEntity(id = "tripB", name = "Viagem B", createdEpochDay = 1)
        val tripC = TripEntity(id = "tripC", name = "Viagem C", createdEpochDay = 1)
        val all = listOf(tx(1, 1_000, 101), tx(2, 9_000, 50, trip = "tripB"))

        val ranked = calculator.rankByTotal(listOf(tripA, tripB, tripC).map { calculator.summarize(it, all, categories) })

        assertEquals(listOf("tripB", "tripA", "tripC"), ranked.map { it.tripId })
        assertEquals(0L, ranked.last().totalCents)
        assertEquals(0, ranked.last().expenseCount)
    }
}
