package com.financas.app.domain

import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.PendingTransactionEntity
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.domain.usecase.PendingCategorySuggester
import org.junit.Assert.assertEquals
import org.junit.Test

class PendingCategorySuggesterTest {

    private val suggester = PendingCategorySuggester()

    private val categories = listOf(
        CategoryEntity("food", null, "Alimentação", "food", 0xFF000001, "EXPENSE"),
        CategoryEntity("food_super", "food", "Supermercado", "cart", 0xFF000002, "EXPENSE"),
        CategoryEntity("food_rest", "food", "Restaurantes", "rest", 0xFF000003, "EXPENSE"),
        CategoryEntity("transport", null, "Transportes", "bus", 0xFF000004, "EXPENSE"),
        CategoryEntity("fuel", "transport", "Combustível", "fuel", 0xFF000005, "EXPENSE"),
        CategoryEntity("salary", null, "Salário", "work", 0xFF000006, "INCOME")
    )

    private fun pending(merchant: String = "Continente", suggested: String = "food", type: String = "EXPENSE") =
        PendingTransactionEntity(
            id = 1, amountCents = 1000, rawMerchant = merchant, suggestedType = type,
            suggestedCategoryId = suggested, suggestedContextTag = "CASA", suggestedPaymentMethod = "CARD",
            sourceApp = "Banco", detectedEpochDay = 100, receivedTimestamp = 0
        )

    private var nextId = 1L
    private fun tx(category: String, merchant: String = "Outro", day: Long = 50, type: String = "EXPENSE") =
        TransactionEntity(
            id = nextId++, type = type, amountCents = 500, yearMonth = 202612, epochDay = day,
            categoryId = category, contextTag = "CASA", merchant = merchant, paymentMethod = "CARD"
        )

    @Test
    fun order_isSuggestedThenSameMerchantThenMostUsed() {
        val history = listOf(
            tx("food_super", merchant = " continente "),
            tx("food_super", merchant = "CONTINENTE"),
            tx("food_rest", merchant = "Continente"),
            tx("fuel"), tx("fuel"), tx("fuel"), tx("fuel")
        )

        val result = suggester.suggest(pending(), history, categories)

        assertEquals(listOf("food", "food_super", "food_rest"), result)
    }

    @Test
    fun fillsWithMostUsedOfTheSameType_breakingTiesByRecency() {
        val history = listOf(
            tx("food_rest", day = 10), tx("fuel", day = 90), tx("salary", type = "INCOME"),
            tx("salary", type = "INCOME"), tx("salary", type = "INCOME")
        )

        val result = suggester.suggest(pending(merchant = "Nova Loja"), history, categories)

        assertEquals(listOf("food", "fuel", "food_rest"), result)
    }

    @Test
    fun skipsUnknownOrWrongTypeCategories_andRespectsLimit() {
        val history = listOf(tx("gone"), tx("gone"), tx("salary"), tx("food_super"), tx("fuel"))

        val result = suggester.suggest(pending(suggested = "gone"), history, categories, limit = 2)

        assertEquals(2, result.size)
        assertEquals(listOf("food_super", "fuel"), result)
    }

    @Test
    fun incomePending_onlyGetsIncomeCategories_andBlankMerchantIsIgnored() {
        val history = listOf(tx("food", merchant = ""), tx("salary", merchant = "", type = "INCOME"))

        val result = suggester.suggest(pending(merchant = "  ", suggested = "food", type = "INCOME"), history, categories)

        assertEquals(listOf("salary"), result)
    }

    @Test
    fun emptyHistory_returnsOnlyTheSuggestion() {
        assertEquals(listOf("food"), suggester.suggest(pending(), emptyList(), categories))
    }
}
