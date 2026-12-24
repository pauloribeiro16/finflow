package com.financas.app.ui.screens.budgets

import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.Update
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.InvestmentAssetEntity
import com.financas.app.domain.model.InvestmentType
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.usecase.InvestmentTransferRules
import com.financas.app.domain.usecase.XtbTickerMapper
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockChipRow
import com.financas.app.ui.components.BlockConfirmDelete
import com.financas.app.ui.components.BlockEmpty
import com.financas.app.ui.components.BlockMarker
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.components.BlockTile
import com.financas.app.ui.components.BlockTreemap
import com.financas.app.ui.components.TreemapEntry
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowCoral
import com.financas.app.ui.theme.FinflowSecondary
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowSurfaceContainer
import com.financas.app.ui.theme.FinflowSurfaceContainerLow
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import java.util.Locale

@Composable
fun InvestmentsTabContent(
    uiState: BudgetsUiState,
    onSelectFilter: (InvestmentType?) -> Unit,
    onAddNewAsset: () -> Unit,
    onImportXtb: () -> Unit = {},
    onSyncMarket: () -> Unit = {},
    onEditAsset: (InvestmentAssetEntity) -> Unit,
    onQuickUpdate: (InvestmentAssetEntity) -> Unit,
    onAllocate: (InvestmentAssetEntity) -> Unit = {},
    onAddMoney: (InvestmentAssetEntity) -> Unit = {},
    onDeleteAsset: (InvestmentAssetEntity) -> Unit
) {
    val portfolio = uiState.portfolioSummary
    val isPrivacy = LocalPrivacyMode.current
    val money: (Long) -> String = { MoneyCents.formatCents(it, isPrivacy) }
    var openAssetId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<InvestmentAssetEntity?>(null) }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tr("Vale hoje", "Worth today"), fontSize = 15.sp, color = FinflowTextPrimary)
                BigAmount(money(portfolio.totalCurrentValueCents), size = 40.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(signedMoney(portfolio.totalProfitLossCents, isPrivacy), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = resultColor(portfolio.totalProfitLossCents))
                Text(signedPercent(portfolio.totalProfitLossPercentage, isPrivacy), fontSize = 14.sp, color = resultColor(portfolio.totalProfitLossCents))
            }
        }
        Text(
            listOfNotNull(
                tr("Investiste ${money(portfolio.totalInvestedCents)}", "You invested ${money(portfolio.totalInvestedCents)}"),
                portfolio.totalMonthlyContributionCents.takeIf { it > 0L }?.let { tr("reforço de ${money(it)} por mês", "topping up ${money(it)} a month") }
            ).joinToString(", "),
            fontSize = 14.sp,
            lineHeight = 19.sp,
            color = FinflowTextSecondary
        )

        if (portfolio.allocations.any { it.totalValueCents > 0L }) {
            BlockTreemap(
                entries = portfolio.allocations.filter { it.totalValueCents > 0L }.map {
                    TreemapEntry(it.type.key, "${it.type.localizedLabel()}, ${MoneyCents.formatPercent(it.percentage, 0)}", it.totalValueCents, blockForInvestmentType(it.type))
                },
                formatValue = { MoneyCents.formatWhole(it, isPrivacy) },
                height = 206.dp,
                modifier = Modifier.padding(top = 6.dp),
                onClick = { key ->
                    val type = key?.let(InvestmentType::fromKey)
                    onSelectFilter(if (type == uiState.selectedAssetTypeFilter) null else type)
                }
            )
        }

        val holding = uiState.unallocatedHoldingAsset
        if (uiState.unallocatedBalanceCents > 0L && holding != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(FinflowShapes.Control)
                    .background(BlockPalette.Sun.container)
                    .clickable(role = Role.Button) { onAllocate(holding) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tr("${money(uiState.unallocatedBalanceCents)} por alocar", "${money(uiState.unallocatedBalanceCents)} to allocate"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = BlockPalette.Sun.content)
                    Text(tr("Em espera em ${holding.institution}", "On hold at ${holding.institution}"), fontSize = 13.sp, color = BlockPalette.Sun.content)
                }
                Text(tr("Alocar", "Allocate"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = BlockPalette.Sun.content)
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = BlockPalette.Sun.content)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BlockButton(tr("Nova aplicação", "New holding"), onAddNewAsset, Modifier.weight(1.3f), BlockPalette.Strong, height = 52.dp, fontSize = 14.sp)
            BlockButton(tr("Importar XTB", "Import XTB"), onImportXtb, Modifier.weight(1.1f), BlockPalette.Neutral, height = 52.dp, fontSize = 14.sp)
            BlockButton(
                if (uiState.isSyncingMarket) tr("A ver…", "Checking…") else tr("Cotações", "Quotes"),
                onSyncMarket,
                Modifier.weight(1f),
                BlockPalette.Neutral,
                enabled = !uiState.isSyncingMarket,
                height = 52.dp,
                fontSize = 14.sp
            )
        }
        if (!uiState.lastMarketSyncMessage.isNullOrBlank()) {
            Text(uiState.lastMarketSyncMessage, fontSize = 14.sp, lineHeight = 19.sp, color = FinflowTextPrimary)
        }

        Row(modifier = Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            BlockTile(tr("Reserva segura, capital garantido", "Safe reserve, guaranteed capital"), money(uiState.safeSavingsTotalCents), BlockPalette.Neutral, Modifier.weight(1f).fillMaxHeight())
            BlockTile(
                tr("Longo prazo, ${signedMoney(uiState.longTermProfitLossCents, isPrivacy)}", "Long term, ${signedMoney(uiState.longTermProfitLossCents, isPrivacy)}") + signedPercent(uiState.longTermProfitLossPct, isPrivacy).let { if (it.isEmpty()) "" else " ($it)" },
                money(uiState.longTermCurrentValueCents),
                BlockPalette.Neutral,
                Modifier.weight(1f).fillMaxHeight()
            )
        }

        BlockSection(tr("Aplicações", "Holdings"), Modifier.padding(top = 12.dp), trailing = uiState.filteredInvestmentAssets.size.toString())
        val countByType = uiState.investmentAssets
            .filter { !it.archived && !InvestmentTransferRules.isHoldingAsset(it) }
            .groupingBy { InvestmentType.fromKey(it.type) }
            .eachCount()
        if (countByType.size > 1 || uiState.selectedAssetTypeFilter != null) {
            BlockChipRow {
                BlockChip(tr("Todas (${portfolio.totalAssetsCount})", "All (${portfolio.totalAssetsCount})"), selected = uiState.selectedAssetTypeFilter == null) { onSelectFilter(null) }
                InvestmentType.entries.filter { it in countByType || it == uiState.selectedAssetTypeFilter }.forEach { type ->
                    val isSelected = uiState.selectedAssetTypeFilter == type
                    BlockChip("${type.localizedLabel()} (${countByType[type] ?: 0})", selected = isSelected) { onSelectFilter(if (isSelected) null else type) }
                }
            }
        }

        if (uiState.filteredInvestmentAssets.isEmpty()) {
            BlockEmpty(
                if (uiState.investmentAssets.isEmpty()) tr("Ainda não tens aplicações. Junta os teus PPR, ETF, certificados ou depósitos para veres tudo aqui.", "No holdings yet. Add your PPR, ETFs, certificates or deposits to see everything here.")
                else tr("Nenhuma aplicação deste tipo.", "No holdings of this type.")
            )
        }
        uiState.filteredInvestmentAssets.forEach { asset ->
            InvestmentAssetRow(
                asset = asset,
                isOpen = openAssetId == asset.id,
                onToggle = { openAssetId = if (openAssetId == asset.id) null else asset.id },
                onEdit = { onEditAsset(asset) },
                onQuickUpdate = { onQuickUpdate(asset) },
                onAddMoney = { onAddMoney(asset) },
                onAllocate = if (InvestmentTransferRules.isHoldingAsset(asset) && asset.currentValueCents > 0L) ({ onAllocate(asset) }) else null,
                onDelete = { pendingDelete = asset }
            )
        }
    }

    pendingDelete?.let { asset ->
        BlockConfirmDelete(
            title = tr("Apagar ${asset.name}?", "Delete ${asset.name}?"),
            message = tr("Esta ação é definitiva e não pode ser anulada.", "This action is permanent and cannot be undone."),
            onDismiss = { pendingDelete = null },
            onConfirm = {
                pendingDelete = null
                onDeleteAsset(asset)
            }
        )
    }
}

@Composable
private fun InvestmentAssetRow(
    asset: InvestmentAssetEntity,
    isOpen: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onQuickUpdate: () -> Unit,
    onAddMoney: () -> Unit,
    onAllocate: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val type = InvestmentType.fromKey(asset.type)
    val isPrivacy = LocalPrivacyMode.current
    val money: (Long) -> String = { MoneyCents.formatCents(it, isPrivacy) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FinflowShapes.Card)
            .background(if (isOpen) FinflowSurfaceContainerLow else Color.Transparent)
            .padding(horizontal = if (isOpen) 14.dp else 0.dp, vertical = if (isOpen) 6.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp).clickable(role = Role.Button, onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BlockMarker(blockForInvestmentType(type).container)
            Column(modifier = Modifier.weight(1f)) {
                Text(asset.name, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = FinflowTextPrimary, maxLines = if (isOpen) 3 else 1, overflow = TextOverflow.Ellipsis)
                Text(tr("investido ${money(asset.investedCents)}", "invested ${money(asset.investedCents)}"), fontSize = 13.sp, color = FinflowTextSecondary, maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(money(asset.currentValueCents), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
                Text(signedPercent(asset.profitLossPercentage, isPrivacy), fontSize = 13.sp, color = resultColor(asset.profitLossCents))
            }
        }
        if (isOpen) {
            val leveraged = XtbTickerMapper.isLeveragedInstrument(asset.name, asset.ticker ?: "")
            DetailLine(tr("Tipo", "Type"), type.localizedLabel() + if (leveraged) tr(", alavancado", ", leveraged") else "")
            DetailLine(tr("Entidade", "Provider"), asset.institution)
            DetailLine(tr("Resultado", "Result"), signedMoney(asset.profitLossCents, isPrivacy))
            if (asset.monthlyContributionCents > 0L) DetailLine(tr("Reforço por mês", "Monthly top-up"), money(asset.monthlyContributionCents))
            asset.units?.takeIf { it > 0.0 }?.let { units ->
                val averageCents = kotlin.math.round((asset.averageBuyPriceEuros ?: 0.0) * 100.0).toLong()
                DetailLine(tr("Unidades", "Units"), String.format(Locale.ROOT, "%.4f", units))
                DetailLine(tr("Preço médio de compra", "Average buy price"), money(averageCents))
                if (!asset.ticker.isNullOrBlank()) {
                    val priceCents = kotlin.math.round((asset.currentPriceEuros ?: 0.0) * 100.0).toLong()
                    DetailLine(tr("Cotação ${asset.ticker} (Yahoo)", "${asset.ticker} quote (Yahoo)"), money(priceCents))
                }
            }
            if (asset.notes.isNotBlank()) Text(asset.notes, fontSize = 14.sp, lineHeight = 19.sp, color = FinflowTextSecondary)
            val inner = BlockColor(FinflowSurfaceContainer, FinflowTextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BlockButton(tr("Reforçar", "Top up"), onAddMoney, Modifier.weight(1f), BlockPalette.Strong, height = 48.dp, fontSize = 14.sp)
                BlockButton(tr("Atualizar saldo", "Update balance"), onQuickUpdate, Modifier.weight(1.3f), inner, height = 48.dp, fontSize = 14.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                if (onAllocate != null) BlockButton(tr("Alocar", "Allocate"), onAllocate, Modifier.weight(1f), BlockPalette.Sun, height = 48.dp, fontSize = 14.sp)
                BlockButton(tr("Editar", "Edit"), onEdit, Modifier.weight(1f), inner, height = 48.dp, fontSize = 14.sp)
                BlockButton(tr("Apagar", "Delete"), onDelete, Modifier.weight(1f), inner, height = 48.dp, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, fontSize = 14.sp, color = FinflowTextSecondary, modifier = Modifier.weight(1f))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = FinflowTextPrimary)
    }
}

internal fun signedMoney(cents: Long, isPrivacy: Boolean): String =
    (if (cents > 0L && !isPrivacy) "+" else "") + MoneyCents.formatCents(cents, isPrivacy)

internal fun signedPercent(percent: Double, isPrivacy: Boolean): String =
    if (isPrivacy) "" else (if (percent > 0.0) "+" else "") + MoneyCents.formatPercent(percent)

@Composable
internal fun resultColor(cents: Long): Color = if (cents >= 0L) FinflowSecondary else FinflowCoral
