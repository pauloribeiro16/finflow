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
    val budgetRemainingCents: Long?
)
