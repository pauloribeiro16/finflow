package com.financas.app.domain.model

import com.financas.app.data.entity.TransactionEntity

data class TripCategoryShare(
    val categoryId: String,
    val name: String,
    val colorHex: Long,
    val amountCents: Long,
    val percentage: Double,
    val subcategories: List<TripCategoryShare> = emptyList()
)

data class TripDayTotal(
    val epochDay: Long,
    val amountCents: Long
)

enum class TripPhase { BEFORE, DURING, AFTER }

data class TripDayGroup(
    val epochDay: Long,
    val phase: TripPhase,
    val totalCents: Long,
    val expenses: List<TransactionEntity>
)

data class TripComparisonRow(
    val tripId: String,
    val name: String,
    val totalCents: Long,
    val days: Int?,
    val duringPerDayCents: Long?,
    val topLeafName: String?,
    val topLeafPercent: Double?
)

data class TripSummary(
    val tripId: String,
    val totalCents: Long,
    val expenseCount: Int,
    val days: Int?,
    val perDayCents: Long?,
    val beforeStartCents: Long,
    val duringCents: Long,
    val afterEndCents: Long,
    val byCategory: List<TripCategoryShare>,
    val daily: List<TripDayTotal>,
    val expenses: List<TransactionEntity>,
    val firstEpochDay: Long?,
    val lastEpochDay: Long?,
    val budgetCents: Long?,
    val budgetUsedPercent: Double?,
    val budgetRemainingCents: Long?,
    val byLeafCategory: List<TripCategoryShare> = emptyList(),
    val duringPerDayCents: Long? = null,
    val topDay: TripDayTotal? = null,
    val dayGroups: List<TripDayGroup> = emptyList()
)
