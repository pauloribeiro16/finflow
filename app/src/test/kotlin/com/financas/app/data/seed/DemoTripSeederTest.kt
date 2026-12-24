package com.financas.app.data.seed

import com.financas.app.domain.model.Countries
import com.financas.app.domain.usecase.TravelStatsCalculator
import com.financas.app.ui.fakes.FakeTransactionDao
import com.financas.app.ui.fakes.FakeTripDao
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoTripSeederTest {
    private val today = LocalDate.of(2026, 6, 15)
    private val transactions = FakeTransactionDao()
    private val trips = FakeTripDao(transactions)

    @Test
    fun seeds_tripsWithCountriesAndExpenses_neverInTheFuture() = runTest {
        DemoTripSeeder.seedIfMissing(trips, transactions, today = today)
        val all = trips.getAllSync()
        val expenses = transactions.getAllSync()
        val categories = DefaultSeed.getDefaultCategories().map { it.id }.toSet()
        assertEquals(10, all.size)
        all.forEach { trip ->
            assertTrue(trip.name, Countries.inEmoji(trip.emoji).isNotEmpty())
            assertTrue(trip.name, expenses.any { it.tripId == trip.id })
        }
        assertTrue(expenses.all { it.epochDay <= today.toEpochDay() && it.amountCents > 0 && it.categoryId in categories })
        val stats = TravelStatsCalculator.calculate(all, today.toEpochDay())
        assertEquals(10, stats.visitedCount)
        assertEquals(1, stats.plannedCount)
        assertEquals(5, stats.continentCount)
    }

    @Test
    fun seedingTwice_addsNothing_evenAfterDeletingTheTrips() = runTest {
        DemoTripSeeder.seedIfMissing(trips, transactions, today = today)
        val count = transactions.getAllSync().size
        DemoTripSeeder.seedIfMissing(trips, transactions, today = today)
        trips.getAllSync().forEach { trips.deleteTrip(it.id) }
        DemoTripSeeder.seedIfMissing(trips, transactions, today = today)
        assertEquals(0, trips.getAllSync().size)
        assertEquals(count, transactions.getAllSync().size)
    }
}
