package com.financas.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.domain.model.MoneyCents
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockBar
import com.financas.app.ui.components.BlockEmpty
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.components.BlockTreemap
import com.financas.app.ui.components.TreemapEntry
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowCoral
import com.financas.app.ui.theme.FinflowSecondary
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import kotlin.math.abs

@Composable
internal fun HomeBlocks(features: HomeFeatures) {
    val uiState = features.uiState
    val summary = uiState.monthlySummary
    val totalExpense = summary.totalExpenseCents
    val targetCents = features.targetCents
    val isPrivacyMode = features.isPrivacyMode

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FinflowBackground)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        Text(
            text = if (summary.totalIncomeCents > 0L) {
                tr("Gasto, de ${MoneyCents.formatCents(summary.totalIncomeCents, isPrivacyMode)} recebidos", "Spent, of ${MoneyCents.formatCents(summary.totalIncomeCents, isPrivacyMode)} received")
            } else tr("Gasto este mês", "Spent this month"),
            fontSize = 15.sp,
            color = FinflowTextPrimary,
            modifier = Modifier.padding(top = 4.dp)
        )
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BigAmount(MoneyCents.formatCents(totalExpense, isPrivacyMode), modifier = Modifier.weight(1f))
            val previous = features.previousExpenseCents
            if (previous > 0L) {
                val delta = (totalExpense - previous).toDouble() / previous.toDouble() * 100.0
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        (if (delta > 0.0) "+" else "") + MoneyCents.formatPercent(delta),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FinflowTextPrimary
                    )
                    Text(tr("vs mês anterior", "vs last month"), fontSize = 13.sp, color = FinflowTextSecondary)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        val entries = features.categories.mapNotNull { item -> item.key?.let { TreemapEntry(it, item.label, item.valueCents, item.colors) } }
        if (entries.isEmpty()) {
            BlockEmpty(tr("Sem despesas neste mês. Toca no + para registar a primeira.", "No expenses this month. Tap + to add the first one."))
        } else {
            BlockTreemap(
                entries = entries,
                formatValue = { MoneyCents.formatWhole(it, isPrivacyMode) },
                onClick = features.onOpenCategory
            )
        }

        if (summary.totalIncomeCents > 0L) {
            Spacer(Modifier.height(12.dp))
            val savings = summary.netSavingsCents
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    if (savings >= 0L) tr("Poupado", "Saved") else tr("Gastaste mais do que recebeste", "You spent more than you received"),
                    fontSize = 14.sp,
                    color = FinflowTextPrimary
                )
                Text(
                    MoneyCents.formatCents(kotlin.math.abs(savings), isPrivacyMode),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (savings >= 0L) FinflowSecondary else FinflowCoral
                )
            }
        }

        if (targetCents != null) {
            Spacer(Modifier.height(10.dp))
            val remaining = targetCents - totalExpense
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tr("Meta ${MoneyCents.formatCents(targetCents, isPrivacyMode)}", "Target ${MoneyCents.formatCents(targetCents, isPrivacyMode)}"), fontSize = 14.sp, color = FinflowTextPrimary)
                val amount = MoneyCents.formatCents(kotlin.math.abs(remaining), isPrivacyMode)
                val percent = MoneyCents.formatPercent(totalExpense.toDouble() / targetCents * 100.0, 0)
                Text(
                    if (remaining >= 0L) tr("restam $amount, $percent", "$amount left, $percent") else tr("passaste $amount, $percent", "$amount over, $percent"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (remaining >= 0L) FinflowTextPrimary else FinflowCoral
                )
            }
            Spacer(Modifier.height(6.dp))
            BlockBar(
                fraction = (totalExpense.toDouble() / targetCents).toFloat(),
                color = if (remaining >= 0L) FinflowTextPrimary else BlockPalette.Tomato.container,
                height = 12.dp
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (uiState.pendingCount > 0) {
                HomeShortcut(
                    title = tr("${uiState.pendingCount} por rever", "${uiState.pendingCount} to review"),
                    subtitle = tr("movimentos detetados", "detected entries"),
                    colors = BlockPalette.Sun,
                    modifier = Modifier.weight(1f)
                ) { features.onReviewPending() }
            }
            val portfolio = uiState.portfolioSummary
            HomeShortcut(
                title = MoneyCents.formatCents(portfolio.totalCurrentValueCents, isPrivacyMode),
                subtitle = features.wealthSubtitle(),
                colors = BlockPalette.Neutral,
                modifier = Modifier.weight(1f),
                onClick = features.onOpenWealth
            )
        }

        if (features.needsNotificationAccess) {
            Spacer(Modifier.height(8.dp))
            HomeShortcut(
                title = tr("Detetar pagamentos sozinho", "Detect payments automatically"),
                subtitle = tr("Toca para autorizar MB Way e bancos", "Tap to allow MB Way and banks"),
                colors = BlockPalette.Sky,
                modifier = Modifier.fillMaxWidth()
            ) { features.onAllowNotifications() }
        }

        Spacer(Modifier.height(8.dp))
        BlockSection(
            title = tr("Últimos movimentos", "Latest transactions"),
            trailing = tr("Ver todos (${features.transactions.size})", "View all (${features.transactions.size})"),
            onTrailing = features.onOpenTransactions
        )
        if (features.transactions.isEmpty()) {
            Text(tr("Sem movimentos em ${uiState.monthTitle}.", "No transactions this month."), fontSize = 15.sp, color = FinflowTextSecondary)
        }
        features.transactions.take(5).forEach { tx ->
            val category = uiState.categoryMap[tx.categoryId]
            FinflowTransactionRow(
                transaction = tx,
                category = category,
                refundAmountCents = uiState.refundsMap[tx.id] ?: 0L,
                onEdit = { features.onEdit(tx) }
            )
        }
    }
}

@Composable
private fun HomeShortcut(
    title: String,
    subtitle: String,
    colors: BlockColor,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = 64.dp)
            .clip(FinflowShapes.Control)
            .background(colors.container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, fontSize = 13.sp, lineHeight = 17.sp, color = colors.content, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
