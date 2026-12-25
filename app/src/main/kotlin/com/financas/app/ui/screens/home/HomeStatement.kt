package com.financas.app.ui.screens.home

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import com.financas.app.domain.model.MoneyCents
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.domain.usecase.CumulativeSpendingCalculator
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.components.ShareRows
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowBorder
import com.financas.app.ui.theme.FinflowCoral
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun HomeStatement(features: HomeFeatures) {
    val summary = features.uiState.monthlySummary
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FinflowBackground)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            BigAmount(features.money(features.expenseCents), size = 58.sp, modifier = Modifier.padding(top = 10.dp))
            Text(
                if (features.incomeCents > 0L) {
                    val share = MoneyCents.formatPercent(summary.expenseIncomeRatioPercent)
                    tr("gastos, $share dos ${features.money(features.incomeCents)} que recebeste.", "spent, $share of the ${features.money(features.incomeCents)} you received.")
                } else tr("gastos este mês.", "spent this month."),
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = FinflowTextPrimary
            )
            features.comparisonSentence()?.let { Text(it, fontSize = 16.sp, lineHeight = 22.sp, color = FinflowTextPrimary) }
            if (features.incomeCents > 0L) {
                Text(
                    if (features.savingsCents >= 0L) tr("Poupaste ${features.money(features.savingsCents)}.", "You saved ${features.money(features.savingsCents)}.")
                    else tr("Gastaste ${features.money(-features.savingsCents)} a mais.", "You overspent by ${features.money(-features.savingsCents)}."),
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (features.savingsCents >= 0L) FinflowTextPrimary else FinflowCoral
                )
            }
            SpendingLine(features, Modifier.padding(top = 18.dp))
        }
        if (features.uiState.pendingCount > 0) {
            StatementBand(features.pendingLabel(), features.onReviewPending, Modifier.padding(top = 14.dp))
        }
        if (features.needsNotificationAccess) {
            StatementLink(tr("Detetar pagamentos sozinho", "Detect payments automatically"), tr("MB Way e bancos", "MB Way and banks"), features.onAllowNotifications)
        }
        StatementTransactions(features)
        StatementLink(tr("Património", "Wealth"), listOfNotNull(features.money(features.uiState.portfolioSummary.totalCurrentValueCents), features.wealthGain()).joinToString("  "), features.onOpenWealth)
        if (features.categories.isNotEmpty()) {
            Text(tr("Para onde foi", "Where it went"), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = FinflowTextPrimary, modifier = Modifier.padding(start = 24.dp, top = 24.dp, bottom = 10.dp))
            ShareRows(features.categories, features::money, onClick = features.onOpenCategory)
        }
    }
}

@Composable
private fun SpendingLine(features: HomeFeatures, modifier: Modifier = Modifier) {
    val yearMonth = features.uiState.monthlySummary.yearMonth
    val today = LocalDate.now()
    val daily = remember(yearMonth, features.uiState.allMonthTransactions, features.uiState.refundsMap, today) {
        CumulativeSpendingCalculator.daily(yearMonth, features.uiState.allMonthTransactions, features.uiState.refundsMap, today)
    }
    val days = YearMonth.of(yearMonth / 100, yearMonth % 100).lengthOfMonth()
    val target = features.targetCents
    val max = maxOf(daily.lastOrNull() ?: 0L, target ?: 0L).coerceAtLeast(1L) * 1.08f
    val line = BlockPalette.Tomato.container
    val fill = BlockPalette.heat(1).container
    val ink = FinflowTextPrimary
    if (target != null) {
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(features.targetLabel(target), fontSize = 13.sp, color = FinflowTextPrimary)
            Text(features.remainingLabel(target), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (features.expenseCents <= target) FinflowTextPrimary else FinflowCoral)
        }
    }
    val description = tr("Gasto acumulado ao longo do mês", "Spending building up over the month")
    Canvas(
        (if (target == null) modifier else Modifier.padding(top = 4.dp))
            .fillMaxWidth()
            .height(116.dp)
            .semantics { contentDescription = description }
    ) {
        val step = size.width / (days - 1)
        val y = { cents: Long -> size.height - cents / max * size.height }
        if (target != null) {
            drawLine(ink, Offset(0f, y(target)), Offset(size.width, y(target)), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx())))
        }
        if (daily.isNotEmpty()) {
            val path = Path().apply {
                moveTo(0f, y(daily.first()))
                daily.forEachIndexed { index, value ->
                    if (index > 0) {
                        lineTo(index * step, y(daily[index - 1]))
                        lineTo(index * step, y(value))
                    }
                }
            }
            val end = Offset((daily.size - 1) * step, y(daily.last()))
            val area = Path().apply {
                addPath(path)
                lineTo(end.x, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(area, fill)
            drawPath(path, line, style = Stroke(2.5.dp.toPx()))
            drawCircle(line, 5.dp.toPx(), end)
        }
        drawLine(ink, Offset(0f, size.height), Offset(size.width, size.height), 1.5.dp.toPx())
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("1", fontSize = 13.sp, color = FinflowTextSecondary)
        if (today.year * 100 + today.monthValue == yearMonth) Text(tr("hoje, ${today.dayOfMonth}", "today, ${today.dayOfMonth}"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FinflowTextPrimary)
        Text(days.toString(), fontSize = 13.sp, color = FinflowTextSecondary)
    }
}

@Composable
private fun StatementBand(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = BlockPalette.Strong
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(colors.container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.content, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = colors.content)
    }
}

@Composable
private fun StatementLink(title: String, detail: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 24.dp)) {
        HorizontalDivider(thickness = 1.5.dp, color = FinflowTextPrimary)
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = FinflowTextPrimary, modifier = Modifier.weight(1f))
            Text(detail, fontSize = 15.sp, color = FinflowTextPrimary)
        }
    }
}

@Composable
private fun StatementTransactions(features: HomeFeatures) {
    Column(Modifier.padding(horizontal = 24.dp, vertical = 6.dp)) {
        BlockSection(title = tr("Últimos movimentos", "Latest transactions"), trailing = features.allTransactionsLabel(), onTrailing = features.onOpenTransactions)
        if (features.transactions.isEmpty()) Text(features.emptyLabel(), fontSize = 15.sp, color = FinflowTextSecondary)
        var previousDay: Long? = null
        features.transactions.take(5).forEach { tx ->
            val isNewDay = tx.epochDay != previousDay
            if (isNewDay && previousDay != null) HorizontalDivider(color = FinflowBorder)
            previousDay = tx.epochDay
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (isNewDay) LocalDate.ofEpochDay(tx.epochDay).dayOfMonth.toString() else "",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = FinflowTextPrimary,
                    modifier = Modifier.width(38.dp)
                )
                Box(Modifier.weight(1f)) {
                    FinflowTransactionRow(
                        transaction = tx,
                        category = features.uiState.categoryMap[tx.categoryId],
                        refundAmountCents = features.uiState.refundsMap[tx.id] ?: 0L,
                        showDate = false,
                        onEdit = { features.onEdit(tx) }
                    )
                }
            }
        }
    }
}
