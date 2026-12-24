package com.financas.app.domain.usecase

object HomeTargetResolver {
    fun targetCents(totalBudgetCents: Long, incomeCents: Long): Long? = when {
        totalBudgetCents > 0L -> totalBudgetCents
        incomeCents > 0L -> incomeCents
        else -> null
    }
}
