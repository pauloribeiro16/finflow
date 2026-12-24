package com.financas.app.ui.screens.home

import androidx.compose.runtime.Composable
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.domain.model.MoneyCents
import com.financas.app.ui.components.ShareItem

internal data class HomeFeatures(
    val uiState: HomeUiState,
    val targetCents: Long?,
    val transactions: List<TransactionEntity>,
    val categories: List<ShareItem>,
    val needsNotificationAccess: Boolean,
    val isPrivacyMode: Boolean,
    val onReviewPending: () -> Unit,
    val onAllowNotifications: () -> Unit,
    val onOpenWealth: () -> Unit,
    val onOpenTransactions: () -> Unit,
    val onOpenCategory: (String?) -> Unit,
    val onEdit: (TransactionEntity) -> Unit
) {
    val expenseCents: Long get() = uiState.monthlySummary.totalExpenseCents
    val incomeCents: Long get() = uiState.monthlySummary.totalIncomeCents
    val savingsCents: Long get() = uiState.monthlySummary.netSavingsCents
    val previousExpenseCents: Long get() = uiState.previousMonthExpenseCents

    val expenseDeltaPercent: Double?
        get() = previousExpenseCents.takeIf { it > 0L }?.let { (expenseCents - it).toDouble() / it * 100.0 }

    fun money(cents: Long): String = MoneyCents.formatCents(cents, isPrivacyMode)

    fun wealthGain(): String? {
        val portfolio = uiState.portfolioSummary
        if (portfolio.totalAssetsCount == 0) return null
        val sign = if (portfolio.totalProfitLossCents > 0L) "+" else ""
        val percent = "$sign${MoneyCents.formatPercent(portfolio.totalProfitLossPercentage)}"
        return if (isPrivacyMode) percent else "$sign${MoneyCents.formatCents(portfolio.totalProfitLossCents, false)} ($percent)"
    }

    @Composable
    fun wealthSubtitle(): String = listOfNotNull(tr("Património", "Wealth"), wealthGain()).joinToString(", ")

    @Composable
    fun targetLabel(target: Long): String = tr("Meta ${money(target)}", "Target ${money(target)}")

    @Composable
    fun remainingLabel(target: Long): String {
        val amount = money(kotlin.math.abs(target - expenseCents))
        val percent = MoneyCents.formatPercent(expenseCents.toDouble() / target * 100.0, 0)
        return if (expenseCents <= target) tr("restam $amount, $percent", "$amount left, $percent") else tr("passaste $amount, $percent", "$amount over, $percent")
    }

    @Composable
    fun comparisonSentence(): String? {
        val previous = previousExpenseCents
        if (previous <= 0L) return null
        val difference = money(kotlin.math.abs(expenseCents - previous))
        return when {
            expenseCents < previous -> tr("Menos $difference do que no mês anterior.", "$difference less than last month.")
            expenseCents > previous -> tr("Mais $difference do que no mês anterior.", "$difference more than last month.")
            else -> tr("O mesmo do que no mês anterior.", "The same as last month.")
        }
    }

    @Composable
    fun pendingLabel(): String = if (uiState.pendingCount == 1) tr("1 movimento por rever", "1 entry to review")
    else tr("${uiState.pendingCount} movimentos por rever", "${uiState.pendingCount} entries to review")

    @Composable
    fun allTransactionsLabel(): String = tr("Ver todos (${transactions.size})", "View all (${transactions.size})")

    @Composable
    fun emptyLabel(): String = tr("Sem movimentos neste mês. Toca no + para registar o primeiro.", "No transactions this month. Tap + to add the first one.")
}
