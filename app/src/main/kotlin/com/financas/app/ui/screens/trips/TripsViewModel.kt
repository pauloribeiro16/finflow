package com.financas.app.ui.screens.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.financas.app.data.db.CategoryDao
import com.financas.app.data.db.TransactionDao
import com.financas.app.data.db.TripDao
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.prefs.UserProfileStore
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.model.TripComparisonRow
import com.financas.app.domain.model.TripSummary
import com.financas.app.domain.usecase.TravelStats
import com.financas.app.domain.usecase.TravelStatsCalculator
import com.financas.app.domain.usecase.TripSummaryCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TripWithSummary(
    val trip: TripEntity,
    val summary: TripSummary,
    val dailyBudgetLeftCents: Long? = null
)

data class TripsUiState(
    val trips: List<TripWithSummary> = emptyList(),
    val expenses: List<TransactionEntity> = emptyList(),
    val categories: Map<String, CategoryEntity> = emptyMap(),
    val selectedTripId: String? = null,
    val comparison: List<TripComparisonRow> = emptyList(),
    val isLoaded: Boolean = false,
    val travel: TravelStats = TravelStats()
) {
    val selected: TripWithSummary? get() = trips.firstOrNull { it.trip.id == selectedTripId }
    val tripNames: Map<String, String> get() = trips.associate { it.trip.id to "${it.trip.emoji} ${it.trip.name}".trim() }
}

class TripsViewModel(
    private val tripDao: TripDao,
    private val transactionDao: TransactionDao,
    categoryDao: CategoryDao,
    private val userProfileStore: UserProfileStore? = null,
    private val calculator: TripSummaryCalculator = TripSummaryCalculator(),
    private val today: () -> Long = { LocalDate.now().toEpochDay() }
) : ViewModel() {

    private val selectedTripId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TripsUiState> = combine(
        tripDao.getAll(),
        transactionDao.getAll(),
        categoryDao.getAll(),
        selectedTripId,
        userProfileStore?.visitedCountriesFlow ?: flowOf(emptySet())
    ) { trips, transactions, categories, selected, visited ->
        val now = today()
        val summaries = trips.map { trip ->
            val summary = calculator.summarize(trip, transactions, categories)
            TripWithSummary(trip, summary, calculator.dailyBudgetLeftCents(trip, summary, now))
        }
        TripsUiState(
            trips = summaries,
            expenses = transactions.filter { it.type.equals("EXPENSE", ignoreCase = true) },
            categories = categories.associateBy { it.id },
            selectedTripId = selected?.takeIf { id -> trips.any { it.id == id } },
            comparison = trips.filterNot { TravelStatsCalculator.isPlanned(it, now) }.let { started ->
                calculator.compare(started, summaries.filter { item -> started.any { it.id == item.trip.id } }.map { it.summary })
            },
            travel = TravelStatsCalculator.calculate(trips, now, visited),
            isLoaded = true
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TripsUiState())

    fun shareText(tripId: String, masked: Boolean): String? {
        val item = uiState.value.trips.firstOrNull { it.trip.id == tripId } ?: return null
        return calculator.shareText(item.trip, item.summary, masked)
    }

    fun toggleVisited(iso: String) {
        val store = userProfileStore ?: return
        val current = store.visitedCountriesFlow.value
        store.setVisitedCountries(if (iso in current) current - iso else current + iso)
    }

    fun setVisited(isos: Set<String>) {
        userProfileStore?.setVisitedCountries(isos)
    }

    fun openTrip(id: String?) {
        selectedTripId.value = id
    }

    fun saveTrip(
        existing: TripEntity?,
        name: String,
        emoji: String,
        startEpochDay: Long?,
        endEpochDay: Long?,
        budgetCents: Long?
    ) {
        val cleanName = name.trim().take(80).ifEmpty { return }
        val (start, end) = if (startEpochDay != null && endEpochDay != null && endEpochDay < startEpochDay) {
            endEpochDay to startEpochDay
        } else {
            startEpochDay to endEpochDay
        }
        val trip = (existing ?: TripEntity(name = cleanName, createdEpochDay = today())).copy(
            name = cleanName,
            emoji = emoji.trim().take(16).ifEmpty { "✈️" },
            startEpochDay = start,
            endEpochDay = end,
            budgetCents = budgetCents?.takeIf { it > 0L }
        )
        viewModelScope.launch {
            tripDao.upsert(trip)
            if (existing == null) selectedTripId.value = trip.id
        }
    }

    fun deleteTrip(id: String) {
        viewModelScope.launch {
            tripDao.deleteTrip(id)
            if (selectedTripId.value == id) selectedTripId.value = null
        }
    }

    fun applySelection(tripId: String, selectedIds: Set<Long>) {
        val current = uiState.value.expenses.filter { it.tripId == tripId }.map { it.id }.toSet()
        val add = (selectedIds - current).toList()
        val remove = (current - selectedIds).toList()
        if (add.isEmpty() && remove.isEmpty()) return
        viewModelScope.launch {
            tripDao.setTripTransactions(tripId, add = add, remove = remove)
        }
    }

    fun removeFromTrip(tripId: String, transactionId: Long) {
        viewModelScope.launch {
            tripDao.setTripTransactions(tripId, add = emptyList(), remove = listOf(transactionId))
        }
    }

    companion object {
        fun provideFactory(
            tripDao: TripDao,
            transactionDao: TransactionDao,
            categoryDao: CategoryDao,
            userProfileStore: UserProfileStore? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TripsViewModel(tripDao, transactionDao, categoryDao, userProfileStore) as T
        }
    }
}
