package com.financas.app.ui.screens.addsheet

import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.data.seed.DefaultSeed
import com.financas.app.domain.usecase.SmartPrefillEngine
import com.financas.app.ui.fakes.FakeCategoryDao
import com.financas.app.ui.fakes.FakeContextTagsStore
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
class TripChoiceTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val day = LocalDate.of(2026, 10, 10).toEpochDay()

    private val tripA = TripEntity(id = "a", name = "Viagem A", startEpochDay = day - 2, endEpochDay = day + 2, createdEpochDay = day - 30)
    private val tripB = TripEntity(id = "b", name = "Viagem B", startEpochDay = day + 20, endEpochDay = day + 25, createdEpochDay = day - 30)

    private val tripTx = TransactionEntity(
        id = 7L, type = "EXPENSE", amountCents = 2450L, yearMonth = 202610, epochDay = day,
        categoryId = "exp_food_supermarket", contextTag = "FERIAS", merchant = "Mercado",
        paymentMethod = "CARD", tripId = "a"
    )

    private lateinit var transactionDao: FakeTransactionDao
    private lateinit var viewModel: AddTransactionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        transactionDao = FakeTransactionDao(listOf(tripTx))
        viewModel = AddTransactionViewModel(
            transactionDao = transactionDao,
            categoryDao = FakeCategoryDao(DefaultSeed.getDefaultCategories()),
            smartPrefillEngine = SmartPrefillEngine(transactionDao),
            contextTagsStore = FakeContextTagsStore(),
            tripDao = FakeTripDao(transactionDao, listOf(tripA, tripB))
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun saved(): TransactionEntity = transactionDao.getAllSync().first { it.id == tripTx.id }

    @Test
    fun editingOnlyTheAmount_keepsTheTrip() = runTest {
        viewModel.startEdit(tripTx)
        assertEquals("a", viewModel.uiState.value.tripId)

        viewModel.setRawAmount("30,00")
        viewModel.saveTransaction()

        assertEquals(3000L, saved().amountCents)
        assertEquals("a", saved().tripId)
    }

    @Test
    fun choosingAnotherTripOrNone_isSaved() = runTest {
        viewModel.startEdit(tripTx)
        viewModel.onTripSelected("b")
        viewModel.saveTransaction()
        assertEquals("b", saved().tripId)

        viewModel.startEdit(saved())
        viewModel.onTripSelected(null)
        viewModel.saveTransaction()
        assertNull(saved().tripId)
    }

    @Test
    fun newEntry_suggestsTheTripForTheDate_butDoesNotPickIt() = runTest {
        viewModel.startNewEntry()
        viewModel.onDateSelected(day)

        val state = viewModel.uiState.value
        assertEquals(listOf("a", "b"), state.trips.map { it.id }.sorted())
        assertEquals(listOf("a"), state.suggestedTrips().map { it.id })
        assertNull(state.tripId)

        viewModel.onDateSelected(day + 10)
        assertEquals(emptyList<String>(), viewModel.uiState.value.suggestedTrips().map { it.id })
    }

    @Test
    fun newEntry_savesTheChosenTrip_andTheNextEntryStartsWithout() = runTest {
        viewModel.startNewEntry()
        viewModel.onDateSelected(day)
        viewModel.setRawAmount("12,00")
        viewModel.onTripSelected("a")
        viewModel.saveTransaction()

        val created = transactionDao.getAllSync().first { it.id != tripTx.id }
        assertEquals("a", created.tripId)

        viewModel.startNewEntry()
        assertNull(viewModel.uiState.value.tripId)
    }
}
