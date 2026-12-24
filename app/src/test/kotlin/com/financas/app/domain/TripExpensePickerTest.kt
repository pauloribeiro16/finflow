package com.financas.app.domain

import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.usecase.TripExpensePicker
import com.financas.app.domain.usecase.TripPickScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripExpensePickerTest {

    private fun trip(start: Long?, end: Long?) =
        TripEntity(name = "Teste", emoji = "", startEpochDay = start, endEpochDay = end, budgetCents = null, createdEpochDay = 0L)

    private fun tx(id: Long, day: Long, cents: Long) = TransactionEntity(
        id = id, type = "EXPENSE", amountCents = cents, yearMonth = 202601, epochDay = day,
        categoryId = "c", contextTag = "", merchant = "Café Central", paymentMethod = "CARD"
    )

    @Test
    fun scopes_dependOnTripDates() {
        assertEquals(listOf(TripPickScope.ALL), TripExpensePicker.scopes(trip(null, null)))
        assertFalse(TripPickScope.AFTER in TripExpensePicker.scopes(trip(10, null)))
        assertEquals(4, TripExpensePicker.scopes(trip(10, 12)).size)
    }

    @Test
    fun scope_includesBothTravelDays() {
        val t = trip(10, 12)
        assertTrue(TripExpensePicker.matchesScope(t, 10, TripPickScope.DURING))
        assertTrue(TripExpensePicker.matchesScope(t, 12, TripPickScope.DURING))
        assertTrue(TripExpensePicker.matchesScope(t, 9, TripPickScope.BEFORE))
        assertTrue(TripExpensePicker.matchesScope(t, 13, TripPickScope.AFTER))
        assertFalse(TripExpensePicker.matchesScope(t, 13, TripPickScope.DURING))
        assertTrue(TripExpensePicker.matchesScope(t, 999, TripPickScope.ALL))
    }

    @Test
    fun groupByDay_sumsAndOrders() {
        val list = listOf(tx(1, 10, 100), tx(2, 11, 300), tx(3, 10, 250))
        val days = TripExpensePicker.groupByDay(list, oldestFirst = true)
        assertEquals(listOf(10L, 11L), days.map { it.epochDay })
        assertEquals(350L, days.first().totalCents)
        assertEquals(listOf(3L, 1L), days.first().expenses.map { it.id })
        assertEquals(listOf(11L, 10L), TripExpensePicker.groupByDay(list, oldestFirst = false).map { it.epochDay })
    }

    @Test
    fun toggle_completesThenEmptiesADay() {
        val full = TripExpensePicker.toggle(setOf(1L, 9L), listOf(1L, 2L))
        assertEquals(setOf(1L, 2L, 9L), full)
        assertEquals(setOf(9L), TripExpensePicker.toggle(full, listOf(1L, 2L)))
        assertEquals(setOf(9L), TripExpensePicker.toggle(setOf(9L), emptyList()))
    }
}
