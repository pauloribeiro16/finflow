package com.financas.app.domain.usecase

import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.PendingTransactionEntity
import com.financas.app.data.entity.TransactionEntity

class PendingCategorySuggester {

    fun suggest(
        pending: PendingTransactionEntity,
        history: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        limit: Int = 3
    ): List<String> {
        val type = pending.suggestedType
        val valid = categories.filter { it.type.equals(type, ignoreCase = true) }.map { it.id }.toSet()
        val sameType = history.filter { it.type.equals(type, ignoreCase = true) && it.categoryId in valid }
        val merchant = pending.rawMerchant.trim()

        val byMerchant = if (merchant.isEmpty()) {
            emptyList()
        } else {
            rankByUse(sameType.filter { it.merchant.trim().equals(merchant, ignoreCase = true) })
        }

        return (listOf(pending.suggestedCategoryId) + byMerchant + rankByUse(sameType))
            .filter { it in valid }
            .distinct()
            .take(limit)
    }

    private fun rankByUse(transactions: List<TransactionEntity>): List<String> =
        transactions.groupBy { it.categoryId }
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<String, List<TransactionEntity>>> { it.value.size }
                    .thenByDescending { entry -> entry.value.maxOf { it.epochDay } }
                    .thenBy { it.key }
            )
            .map { it.key }
}
