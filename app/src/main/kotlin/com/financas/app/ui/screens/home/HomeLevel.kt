package com.financas.app.ui.screens.home

import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import com.financas.app.domain.model.MoneyCents
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockBar
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.components.BlockTreemap
import com.financas.app.ui.components.LevelDepth
import com.financas.app.ui.components.LevelWave
import com.financas.app.ui.components.TreemapEntry
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowBorder
import com.financas.app.ui.theme.FinflowCoral
import com.financas.app.ui.theme.FinflowPrimary
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import com.financas.app.ui.theme.LevelDepthColors
import kotlin.math.abs

@Composable
internal fun HomeLevel(features: HomeFeatures) {
    val summary = features.uiState.monthlySummary
    val deep = LevelDepthColors.background
    val hasIncome = features.incomeCents > 0L
    val overspent = hasIncome && features.savingsCents < 0L
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(deep)
            .verticalScroll(rememberScrollState())
    ) {
        Column(Modifier.fillMaxWidth().background(FinflowBackground).padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 26.dp)) {
            Text(
                when {
                    !hasIncome -> tr("Ainda não registaste rendimento", "No income recorded yet")
                    overspent -> tr("Passaste", "Over by")
                    else -> tr("Sobram", "Left")
                },
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = FinflowTextPrimary
            )
            if (hasIncome) {
                BigAmount(features.money(kotlin.math.abs(features.savingsCents)), size = 54.sp, color = if (overspent) FinflowCoral else FinflowTextPrimary)
                val share = MoneyCents.formatPercent(kotlin.math.abs(summary.savingsRatePercent))
                Text(tr("$share dos ${features.money(features.incomeCents)} que recebeste.", "$share of the ${features.money(features.incomeCents)} you received."), fontSize = 16.sp, lineHeight = 23.sp, color = FinflowTextPrimary)
            }
            features.comparisonSentence()?.let { Text(it, fontSize = 16.sp, lineHeight = 23.sp, color = FinflowTextPrimary) }
        }
        LevelWave(FinflowBackground, deep)
        LevelDepth {
            Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
                LevelSpent(features)
                if (features.uiState.pendingCount > 0) LevelPill(features.pendingLabel(), BlockPalette.Tomato, features.onReviewPending)
                if (features.needsNotificationAccess) LevelPill(tr("Detetar pagamentos sozinho", "Detect payments automatically"), BlockPalette.Neutral, features.onAllowNotifications)
                BlockSection(
                    title = tr("Últimos movimentos", "Latest transactions"),
                    trailing = features.allTransactionsLabel(),
                    onTrailing = features.onOpenTransactions,
                    modifier = Modifier.padding(top = 12.dp)
                )
                if (features.transactions.isEmpty()) Text(features.emptyLabel(), fontSize = 15.sp, color = FinflowTextSecondary)
                features.transactions.take(5).forEach { tx ->
                    FinflowTransactionRow(
                        transaction = tx,
                        category = features.uiState.categoryMap[tx.categoryId],
                        refundAmountCents = features.uiState.refundsMap[tx.id] ?: 0L,
                        onEdit = { features.onEdit(tx) }
                    )
                }
                HorizontalDivider(color = FinflowBorder, modifier = Modifier.padding(top = 8.dp))
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable(role = Role.Button, onClick = features.onOpenWealth).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(tr("Património", "Wealth"), fontSize = 15.sp, color = FinflowTextPrimary, modifier = Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(features.money(features.uiState.portfolioSummary.totalCurrentValueCents), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = FinflowTextPrimary)
                        features.wealthGain()?.let { Text(it, fontSize = 13.sp, color = FinflowTextSecondary) }
                    }
                }
                HorizontalDivider(color = FinflowBorder)
                if (features.categories.isNotEmpty()) {
                    BlockSection(title = tr("Por categoria", "By category"), modifier = Modifier.padding(top = 18.dp, bottom = 12.dp))
                    BlockTreemap(
                        entries = features.categories.mapNotNull { item -> item.key?.let { TreemapEntry(it, item.label, item.valueCents, item.colors) } },
                        formatValue = { MoneyCents.formatWhole(it, features.isPrivacyMode) },
                        onClick = features.onOpenCategory
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelSpent(features: HomeFeatures) {
    Text(tr("Gastaste", "You spent"), fontSize = 16.sp, color = FinflowTextSecondary)
    BigAmount(features.money(features.expenseCents), size = 36.sp)
    val target = features.targetCents ?: return
    val isWithin = features.expenseCents <= target
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(features.targetLabel(target), fontSize = 14.sp, color = FinflowTextSecondary)
        Text(features.remainingLabel(target), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (isWithin) FinflowTextPrimary else FinflowCoral)
    }
    BlockBar(
        fraction = (features.expenseCents.toDouble() / target).toFloat(),
        color = if (isWithin) FinflowPrimary else BlockPalette.Tomato.container,
        modifier = Modifier.padding(top = 6.dp),
        height = 8.dp
    )
}

@Composable
private fun LevelPill(label: String, colors: BlockColor, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(top = 14.dp)
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(FinflowShapes.Button)
            .background(colors.container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.content, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = colors.content)
    }
}
