package com.financas.app.ui.screens.analytics

import com.financas.app.ui.components.TreemapEntry
import com.financas.app.ui.components.ShareRows
import com.financas.app.ui.components.ShareItem
import com.financas.app.ui.components.LevelTanks
import com.financas.app.ui.components.BlockTreemap
import com.financas.app.ui.components.BlockSegmented
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.theme.FinflowSurfaceContainerLow
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.LocalAppDesign
import com.financas.app.domain.model.AppDesign
import com.financas.app.data.entity.TransactionEntity
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.model.SubscriptionReport
import com.financas.app.ui.components.BlockBar
import com.financas.app.ui.components.BlockCard
import com.financas.app.ui.components.BlockMarker
import com.financas.app.ui.components.BlockTile
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowCoral
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary

private enum class WhereMode { CONTEXTS, SHOPS }

private const val SHOPS_COLLAPSED = 5

@Composable
internal fun WhereSection(uiState: AnalyticsUiState) {
    var mode by rememberSaveable { mutableStateOf(WhereMode.CONTEXTS) }
    var showAllShops by rememberSaveable { mutableStateOf(false) }
    val language = LocalAppLanguage.current
    val noContext = tr("Sem contexto", "No context")
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BlockSection(tr("Onde gastaste", "Where you spent"))
        if (uiState.contexts.isEmpty() && uiState.topMerchants.isEmpty()) {
            EmptyLine()
            return@Column
        }
        BlockSegmented(
            options = listOf(WhereMode.CONTEXTS to tr("Contextos", "Contexts"), WhereMode.SHOPS to tr("Lojas", "Shops")),
            selected = mode,
            onSelect = { mode = it }
        )
        if (mode == WhereMode.CONTEXTS) {
            val items = uiState.contexts.mapIndexed { index, context ->
                RankedSpend(
                    ShareItem(
                        key = context.tag,
                        label = CategoryTranslator.translateContext(context.label, language).ifBlank { noContext },
                        valueCents = context.amountCents,
                        colors = BlockPalette.byIndex(index),
                        detail = tr("${MoneyCents.formatPercent(context.percentageOfExpense)} dos gastos", "${MoneyCents.formatPercent(context.percentageOfExpense)} of spending"),
                        trailing = transactionCountLabel(context.transactionCount),
                        valueText = context.formattedValue
                    ),
                    context.transactions
                )
            }
            RankedSpending(items, showChart = true)
        } else {
            val shops = if (showAllShops) uiState.topMerchants else uiState.topMerchants.take(SHOPS_COLLAPSED)
            val items = shops.mapIndexed { index, shop ->
                RankedSpend(
                    ShareItem(
                        key = shop.merchant,
                        label = shop.merchant,
                        valueCents = shop.amountCents,
                        colors = BlockPalette.byIndex(index),
                        detail = if (shop.transactionCount == 1) tr("1 compra", "1 purchase")
                        else tr("${shop.transactionCount} compras, cerca de ${shop.formattedAverageTicket} cada", "${shop.transactionCount} purchases, about ${shop.formattedAverageTicket} each"),
                        valueText = shop.formattedValue
                    ),
                    shop.transactions
                )
            }
            if (items.isEmpty()) EmptyLine() else RankedSpending(items, showChart = false)
            if (uiState.topMerchants.size > SHOPS_COLLAPSED) {
                BlockChip(if (showAllShops) tr("Ver menos", "Show fewer") else tr("Ver as ${uiState.topMerchants.size} lojas", "See all ${uiState.topMerchants.size} shops")) { showAllShops = !showAllShops }
            }
        }
    }
}

@Composable
private fun transactionCountLabel(count: Int): String =
    if (count == 1) tr("1 movimento", "1 transaction") else tr("$count movimentos", "$count transactions")

private data class RankedSpend(val item: ShareItem, val transactions: List<TransactionEntity>)

@Composable
private fun RankedSpending(items: List<RankedSpend>, showChart: Boolean) {
    var openKey by remember(items.map { it.item.key }) { mutableStateOf<String?>(null) }
    val toggle: (String?) -> Unit = { key -> openKey = if (key == openKey) null else key }
    val details: @Composable (String?) -> Unit = { key ->
        items.find { it.item.key == key }?.let { spend ->
            Column(Modifier.fillMaxWidth().clip(FinflowShapes.Control).background(FinflowSurfaceContainerLow).padding(horizontal = 12.dp, vertical = 6.dp)) {
                spend.transactions.forEach { DiscriminatedTransactionRow(transaction = it, categoryName = null) }
            }
        }
    }
    val money: (Long) -> String = { MoneyCents.formatWhole(it) }
    val shares = items.map { it.item }
    when (LocalAppDesign.current) {
        AppDesign.CLASSIC, AppDesign.STATEMENT -> ShareRows(shares, money, selectedKey = openKey, onClick = toggle, expanded = details)
        AppDesign.BLOCKS -> {
            if (showChart && shares.size > 1) {
                BlockTreemap(
                    entries = shares.mapNotNull { share -> share.key?.let { TreemapEntry(it, share.label, share.valueCents, share.colors) } },
                    formatValue = money,
                    height = 190.dp,
                    onClick = { key -> if (key != null) toggle(key) }
                )
            }
            RankedRows(shares, openKey, toggle, details)
        }
        AppDesign.LEVEL -> {
            if (showChart && shares.size > 1) {
                LevelTanks(
                    items = shares.take(6).map { it.copy(valueText = it.valueText?.takeIf { text -> text.endsWith("%") } ?: MoneyCents.formatWhole(it.valueCents)) },
                    formatValue = money,
                    tankHeight = 130.dp,
                    selectedKey = openKey,
                    onClick = toggle
                )
            }
            RankedRows(shares, openKey, toggle, details)
        }
    }
}

@Composable
private fun RankedRows(items: List<ShareItem>, openKey: String?, onClick: (String?) -> Unit, expanded: @Composable (String?) -> Unit) {
    val max = items.maxOfOrNull { it.valueCents }?.coerceAtLeast(1L) ?: 1L
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.forEach { item ->
            val isOpen = item.key == openKey
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(FinflowShapes.Control)
                    .semantics { selected = isOpen }
                    .clickable(role = Role.Button, onClickLabel = tr("Ver movimentos", "See transactions")) { onClick(item.key) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(item.label, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = FinflowTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(item.valueText.orEmpty(), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary, maxLines = 1)
                    }
                    BlockBar(item.valueCents.toFloat() / max, item.colors.container, height = 8.dp)
                    Text(listOfNotNull(item.detail, item.trailing).joinToString(", "), fontSize = 13.sp, color = FinflowTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(if (isOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null, tint = FinflowTextSecondary)
            }
            if (isOpen) expanded(item.key)
        }
    }
}

@Composable
internal fun HowSection(uiState: AnalyticsUiState) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        SubscriptionsCard(subscriptionReport = uiState.subscriptionReport, categoryMap = uiState.categoryMap)
        AnalyticsPanel(tr("Como pagaste", "How you paid")) {
            if (uiState.paymentMethods.isEmpty()) EmptyLine()
            else {
                val items = uiState.paymentMethods.mapIndexed { index, method ->
                    RankedSpend(
                        ShareItem(
                            key = method.code,
                            label = method.label,
                            valueCents = method.amountCents,
                            colors = BlockPalette.byIndex(index),
                            detail = tr("${MoneyCents.formatPercent(method.percentageOfExpense)} dos gastos", "${MoneyCents.formatPercent(method.percentageOfExpense)} of spending"),
                            trailing = transactionCountLabel(method.transactionCount),
                            valueText = method.formattedValue
                        ),
                        method.transactions
                    )
                }
                RankedSpending(items, showChart = false)
            }
        }
    }
}

@Composable
private fun EmptyLine() {
    Text(tr("Sem gastos neste mês.", "No spending this month."), fontSize = 14.sp, color = FinflowTextSecondary)
}

@Composable
fun SubscriptionsCard(
    subscriptionReport: SubscriptionReport,
    categoryMap: Map<String, CategoryEntity>
) {
    val isPrivacy = LocalPrivacyMode.current
    val language = LocalAppLanguage.current
    val money: (Long) -> String = { MoneyCents.formatCents(it, isPrivacy) }
    AnalyticsPanel(tr("Subscrições e custos que se repetem", "Subscriptions and recurring costs")) {
        if (subscriptionReport.subscriptions.isEmpty()) {
            Text(tr("Nenhum custo recorrente detetado.", "No recurring costs detected."), fontSize = 14.sp, color = FinflowTextSecondary)
            return@AnalyticsPanel
        }
        Row(modifier = Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            BlockTile(tr("${subscriptionReport.subscriptions.size} por mês", "${subscriptionReport.subscriptions.size} a month"), money(subscriptionReport.totalMonthlyCents), BlockPalette.Lilac, Modifier.weight(1f).fillMaxHeight(), padding = 12.dp, valueSize = 18.sp)
            BlockTile(tr("Num ano", "In a year"), money(subscriptionReport.totalAnnualCents), BlockPalette.Neutral, Modifier.weight(1f).fillMaxHeight(), padding = 12.dp, valueSize = 18.sp)
        }
        if (subscriptionReport.hikesCount > 0) {
            BlockCard(colors = BlockPalette.Sun) {
                val increase = money(subscriptionReport.totalHikeIncreaseCents)
                Text(
                    if (subscriptionReport.hikesCount == 1) tr("1 subscrição ficou mais cara: mais $increase por mês", "1 subscription got more expensive: $increase more a month")
                    else tr("${subscriptionReport.hikesCount} subscrições ficaram mais caras: mais $increase por mês", "${subscriptionReport.hikesCount} subscriptions got more expensive: $increase more a month"),
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = BlockPalette.Sun.content
                )
            }
        }
        subscriptionReport.subscriptions.forEach { sub ->
            val category = categoryMap[sub.categoryId]
            Row(modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                BlockMarker(BlockPalette.forCategory(category).container)
                Column(modifier = Modifier.weight(1f)) {
                    Text(sub.merchant, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = FinflowTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val previous = sub.previousAmountCents
                    Text(
                        listOfNotNull(
                            CategoryTranslator.translateCategory(category?.name ?: sub.categoryId, language),
                            tr("fixo", "fixed").takeIf { sub.isFixed },
                            previous?.takeIf { sub.isPriceHike }?.let { tr("antes ${money(it)}", "was ${money(it)}") }
                        ).joinToString(", "),
                        fontSize = 13.sp,
                        color = if (sub.isPriceHike) FinflowCoral else FinflowTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(tr("${money(sub.monthlyAmountCents)}/mês", "${money(sub.monthlyAmountCents)}/mo"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
                    Text(tr("${money(sub.annualizedCostCents)}/ano", "${money(sub.annualizedCostCents)}/yr"), fontSize = 13.sp, color = FinflowTextSecondary)
                }
            }
        }
    }
}
