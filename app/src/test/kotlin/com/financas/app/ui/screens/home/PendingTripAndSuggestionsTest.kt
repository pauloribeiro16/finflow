package com.financas.app.ui.screens.home

import com.financas.app.data.entity.PendingTransactionEntity
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.data.seed.DefaultSeed
import com.financas.app.domain.usecase.MonthlyAnalyticsCalculator
import com.financas.app.ui.fakes.FakeBudgetDao
import com.financas.app.ui.fakes.FakeCategoryDao
import com.financas.app.ui.fakes.FakeGoalDao
import com.financas.app.ui.fakes.FakePendingTransactionDao
import com.financas.app.ui.fakes.FakeTransactionDao
import com.financas.app.ui.fakes.FakeTripDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PendingTripAndSuggestionsTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val day = LocalDate.of(2026, 10, 15).toEpochDay()

    private lateinit var transactionDao: FakeTransactionDao
    private lateinit var viewModel: HomeViewModel

    private fun pending(id: Long, merchant: String) = PendingTransactionEntity(
        id = id, amountCents = 1250L, rawMerchant = merchant, suggestedCategoryId = "exp_food_supermarket",
        suggestedContextTag = "CASA", suggestedPaymentMethod = "CARD", sourceApp = "Banco",
        detectedEpochDay = day, receivedTimestamp = 1000L + id
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        transactionDao = FakeTransactionDao(
            listOf(
                TransactionEntity(
                    id = 10, type = "EXPENSE", amountCents = 900, yearMonth = 202609, epochDay = day - 30,
                    categoryId = "exp_food_restaurant", contextTag = "SAIDA", merchant = "Loja X", paymentMethod = "CARD"
                )
            )
        )
        viewModel = HomeViewModel(
            transactionDao = transactionDao,
            categoryDao = FakeCategoryDao(DefaultSeed.getDefaultCategories()),
            budgetDao = FakeBudgetDao(),
            goalDao = FakeGoalDao(),
            pendingTransactionDao = FakePendingTransactionDao(listOf(pending(1, "Loja X"), pending(2, "Loja Y"))),
            monthlyAnalyticsCalculator = MonthlyAnalyticsCalculator(),
            tripDao = FakeTripDao(
                transactionDao,
                listOf(TripEntity(id = "t", name = "Viagem", startEpochDay = day - 1, endEpochDay = day + 1, createdEpochDay = 1))
            ),
            initialYearMonth = 202610
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun suggestions_startWithTheParserSuggestion_thenTheMerchantHistory() = runTest {
        val suggestions = viewModel.uiState.value.pendingSuggestions
        assertEquals(listOf("exp_food_supermarket", "exp_food_restaurant"), suggestions[1L])
        assertEquals("exp_food_supermarket", suggestions[2L]!!.first())
        assertEquals(listOf("t"), viewModel.uiState.value.trips.map { it.id })
    }

    @Test
    fun confirmWithTrip_savesIt_withoutTrip_savesNull() = runTest {
        val items = viewModel.uiState.value.pendingTransactions
        viewModel.confirmPending(items.first { it.id == 1L }, tripId = "t")
        viewModel.confirmPending(items.first { it.id == 2L })

        val created = transactionDao.getAllSync().filter { it.id != 10L }.associateBy { it.merchant }
        assertEquals("t", created.getValue("Loja X").tripId)
        assertNull(created.getValue("Loja Y").tripId)
    }

    @Test
    fun confirmAll_neverAssignsATrip() = runTest {
        viewModel.confirmAllPending()

        val created = transactionDao.getAllSync().filter { it.id != 10L }
        assertEquals(2, created.size)
        created.forEach { assertNull(it.tripId) }
    }
}
