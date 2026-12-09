package com.financas.app.ui.screens.transactions

import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.data.seed.DefaultSeed
import com.financas.app.ui.fakes.FakeCategoryDao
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
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionFiltersTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val day = LocalDate.of(2026, 10, 10).toEpochDay()

    private fun tx(id: Long, category: String, trip: String? = null, type: String = "EXPENSE", cents: Long = 1000) =
        TransactionEntity(
            id = id, type = type, amountCents = cents, yearMonth = 202610, epochDay = day,
            categoryId = category, contextTag = "CASA", merchant = "m$id", paymentMethod = "CARD", tripId = trip
        )

    private val transactions = listOf(
        tx(1, "exp_food"),
        tx(2, "exp_food_supermarket", trip = "a"),
        tx(3, "exp_food_restaurant", trip = "b"),
        tx(4, "exp_housing_rent"),
        tx(5, "inc_base_salary", type = "INCOME", cents = 200000)
    )

    private lateinit var viewModel: TransactionsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val transactionDao = FakeTransactionDao(transactions)
        viewModel = TransactionsViewModel(
            transactionDao = transactionDao,
            categoryDao = FakeCategoryDao(DefaultSeed.getDefaultCategories()),
            tripDao = FakeTripDao(transactionDao, listOf(TripEntity(id = "a", name = "A", createdEpochDay = 1))),
            initialYearMonth = 202610
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun ids() = viewModel.uiState.value.filteredTransactions.map { it.id }.sorted()

    @Test
    fun categoryFilter_matchesParentAndItsSubcategories_andTogglesOff() = runTest {
        viewModel.onCategoryFilterChanged("exp_food")
        assertEquals(listOf(1L, 2L, 3L), ids())

        viewModel.onCategoryFilterChanged("exp_food")
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), ids())
    }

    @Test
    fun tripFilter_keepsOnlyThatTrip_andLoadsTrips() = runTest {
        assertEquals(listOf("a"), viewModel.uiState.value.trips.map { it.id })

        viewModel.onTripFilterChanged("b")
        assertEquals(listOf(3L), ids())

        viewModel.onTripFilterChanged("a")
        assertEquals(listOf(2L), ids())

        viewModel.onTripFilterChanged("a")
        assertEquals(5, ids().size)
    }

    @Test
    fun activeFilterCount_andClearFilters_keepPeriodAndSearch() = runTest {
        viewModel.onPeriodFilterChanged(PeriodFilter.YEAR)
        viewModel.onSearchQueryChanged("m")
        assertEquals(0, viewModel.uiState.value.activeFilterCount)

        viewModel.onFlowFilterChanged(FlowFilter.VARIABLE)
        viewModel.onContextFilterChanged("CASA")
        viewModel.onMethodFilterChanged("CARD")
        viewModel.onAmountFilterChanged(AmountFilter.UP_TO_10)
        viewModel.onCategoryFilterChanged("exp_food")
        viewModel.onTripFilterChanged("a")
        assertEquals(6, viewModel.uiState.value.activeFilterCount)
        assertEquals(listOf(2L), ids())

        viewModel.clearFilters()

        val state = viewModel.uiState.value
        assertEquals(0, state.activeFilterCount)
        assertEquals(PeriodFilter.YEAR, state.periodFilter)
        assertEquals("m", state.searchQuery)
        assertEquals(5, ids().size)
    }
}
