package com.financas.app.ui.screens.analytics

import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.theme.LocalAppDesign
import com.financas.app.domain.model.AppDesign
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.domain.model.MoneyCents
import com.financas.app.ui.components.BlockBar
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockCard
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.components.BlockTile
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowSurfaceContainerLow
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import kotlin.math.abs

@Composable
internal fun YearView(
    uiState: AnalyticsUiState,
    onSelectMonth: (Int) -> Unit,
    onOpenMonthInDetail: (Int) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSelectSubcategory: (String?) -> Unit,
    onSelectTrendMonth: (Int) -> Unit,
    onSelectTrendCategory: (String?) -> Unit,
    onToggleDisplay: () -> Unit,
    onShare: () -> Unit
) {
    val annual = uiState.annualAnalysis
    val saved = annual.netSavingsCents
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FinflowBackground)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            DisplayAndShareActions(uiState, onToggleDisplay, onShare)
        }
        if (LocalAppDesign.current == AppDesign.BLOCKS) {
            Row(modifier = Modifier.fillMaxWidth().height(128.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val total = (annual.totalExpenseCents + kotlin.math.abs(saved)).coerceAtLeast(1L).toFloat()
                BlockTile(
                    title = if (saved >= 0L) tr("Poupaste, ${annual.formattedSavingsRate}", "Saved, ${annual.formattedSavingsRate}") else tr("Gastaste a mais", "Overspent"),
                    value = annual.formattedNetSavings,
                    colors = if (saved >= 0L) BlockPalette.Mint else BlockPalette.Sun,
                    padding = 12.dp,
                    titleSize = 14.sp,
                    valueSize = 21.sp,
                    modifier = Modifier.weight((kotlin.math.abs(saved) / total).coerceIn(0.42f, 0.58f)).fillMaxHeight()
                )
                BlockTile(
                    title = tr("Gastaste", "Spent"),
                    value = annual.formattedTotalExpense,
                    colors = BlockPalette.Tomato,
                    padding = 12.dp,
                    titleSize = 14.sp,
                    valueSize = 21.sp,
                    modifier = Modifier.weight((annual.totalExpenseCents / total).coerceIn(0.42f, 0.58f)).fillMaxHeight()
                )
            }
            Text(
                tr("Recebeste ${annual.formattedTotalIncome}", "You received ${annual.formattedTotalIncome}"),
                fontSize = 14.sp,
                color = FinflowTextPrimary,
                modifier = Modifier.padding(top = 8.dp)
            )
        } else {
            Text(tr("Gastaste em ${annual.selectedYear}", "You spent in ${annual.selectedYear}"), fontSize = 14.sp, color = FinflowTextPrimary)
            BigAmount(annual.formattedTotalExpense, size = 40.sp)
            Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MonthFigure(tr("Recebeste", "You received"), annual.formattedTotalIncome, null, Modifier.weight(1f))
                MonthFigure(
                    if (saved >= 0L) tr("Poupaste, ${annual.formattedSavingsRate}", "You saved, ${annual.formattedSavingsRate}") else tr("Gastaste a mais", "Overspent"),
                    annual.formattedNetSavings,
                    null,
                    Modifier.weight(1f)
                )
            }
        }
        Text(
            tr("Gasto médio de ${annual.formattedMonthlyAverageExpense} por mês, em ${annual.activeMonthsCount} meses", "Average spending of ${annual.formattedMonthlyAverageExpense} a month, over ${annual.activeMonthsCount} months"),
            fontSize = 14.sp,
            color = FinflowTextPrimary
        )

        BlockSection(tr("12 meses", "12 months"), Modifier.padding(top = 18.dp, bottom = 4.dp), trailing = tr("toca num mês", "tap a month"))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ChartKey(BlockPalette.Mint.container, tr("recebido", "received"))
            ChartKey(BlockPalette.Tomato.container, tr("gasto", "spent"))
        }
        MonthColumns(annual, onSelectMonth)
        annual.selectedMonthDetail?.takeIf { it.hasActivity }?.let { month ->
            BlockCard(modifier = Modifier.padding(top = 8.dp)) {
                Text("${month.monthLabel} ${annual.selectedYear}", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
                Text(tr("Recebeste ${month.formattedIncome}", "You received ${month.formattedIncome}"), fontSize = 14.sp, color = FinflowTextPrimary)
                Text(tr("Gastaste ${month.formattedExpense}", "You spent ${month.formattedExpense}"), fontSize = 14.sp, color = FinflowTextPrimary)
                Text(tr("Poupaste ${month.formattedSavings}, ${MoneyCents.formatPercent(month.savingsRatePercent)}", "You saved ${month.formattedSavings}, ${MoneyCents.formatPercent(month.savingsRatePercent)}"), fontSize = 14.sp, color = FinflowTextPrimary)
                BlockButton(
                    tr("Ver este mês em detalhe", "Open this month"),
                    onClick = { onOpenMonthInDetail(month.yearMonth) },
                    colors = BlockPalette.Strong,
                    height = 48.dp,
                    fontSize = 15.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                )
            }
        }

        if (annual.categories.isNotEmpty()) {
            BlockSection(tr("Categorias do ano", "Categories this year"), Modifier.padding(top = 22.dp, bottom = 6.dp))
        }
        annual.categories.forEach { category ->
            YearCategory(
                category = category,
                isExpanded = category.id == annual.selectedCategoryId,
                expandedSubcategoryId = annual.expandedSubcategoryId,
                onSelectCategory = onSelectCategory,
                onSelectSubcategory = onSelectSubcategory
            )
        }

        Spacer(Modifier.height(22.dp))
        YearTrendsSection(
            uiState = uiState,
            onSelectMonth = onSelectTrendMonth,
            onSelectEvolutionCategory = onSelectTrendCategory
        )
    }
}

@Composable
private fun ChartKey(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(10.dp).clip(FinflowShapes.Small).background(color))
        Text(label, fontSize = 13.sp, color = FinflowTextSecondary)
    }
}

@Composable
private fun MonthColumns(annual: AnnualAnalysisUi, onSelectMonth: (Int) -> Unit) {
    val max = annual.months.maxOfOrNull { maxOf(it.incomeCents, it.expenseCents) }?.coerceAtLeast(1L) ?: return
    val isPrivacy = LocalPrivacyMode.current
    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        annual.months.forEach { month ->
            val isSelected = month.yearMonth == annual.selectedMonthDetail?.yearMonth
            val description = "${month.monthLabel}, " + tr("recebido ${month.formattedIncome}, gasto ${month.formattedExpense}", "received ${month.formattedIncome}, spent ${month.formattedExpense}")
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(FinflowShapes.Chip)
                    .background(if (isSelected) FinflowSurfaceContainerLow else Color.Transparent)
                    .clearAndSetSemantics {
                        contentDescription = if (isPrivacy) month.monthLabel else description
                        selected = isSelected
                    }
                    .clickable { onSelectMonth(month.yearMonth) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(modifier = Modifier.height(132.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                    MonthColumn(month.incomeCents, max, BlockPalette.Mint.container)
                    MonthColumn(month.expenseCents, max, BlockPalette.Tomato.container)
                }
                Text(month.monthLabel.take(1), fontSize = 13.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, color = FinflowTextPrimary)
            }
        }
    }
}

@Composable
private fun MonthColumn(cents: Long, max: Long, color: Color) {
    val fraction = (cents.toFloat() / max).coerceIn(0f, 1f)
    Box(
        Modifier
            .width(10.dp)
            .height(if (cents > 0L) (130 * fraction).dp.coerceAtLeast(3.dp) else 0.dp)
            .clip(FinflowShapes.Small)
            .background(color)
    )
}

@Composable
private fun YearCategory(
    category: AnnualCategoryUi,
    isExpanded: Boolean,
    expandedSubcategoryId: String?,
    onSelectCategory: (String?) -> Unit,
    onSelectSubcategory: (String?) -> Unit
) {
    val language = LocalAppLanguage.current
    val colors = BlockPalette.forCategory(category.id)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FinflowShapes.Control)
            .background(if (isExpanded) colors.container else Color.Transparent)
            .clickable(role = Role.Button) { onSelectCategory(category.id) }
            .padding(horizontal = if (isExpanded) 14.dp else 0.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val content = if (isExpanded) colors.content else FinflowTextPrimary
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(CategoryTranslator.translateCategory(category.name, language), fontSize = 16.sp, fontWeight = FontWeight.Medium, color = content)
                Text(
                    tr("${category.transactionCount} movimentos, ${MoneyCents.formatPercent(category.percentageOfExpense)}", "${category.transactionCount} transactions, ${MoneyCents.formatPercent(category.percentageOfExpense)}"),
                    fontSize = 13.sp,
                    color = if (isExpanded) content else FinflowTextSecondary
                )
            }
            Text(category.formattedValue, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = content)
        }
        if (!isExpanded) {
            BlockBar((category.percentageOfExpense / 100.0).toFloat(), colors.container)
        } else {
            category.subcategories.forEach { sub ->
                val isOpen = sub.id == expandedSubcategoryId
                Column(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectSubcategory(sub.id) }.padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row {
                        Text("${CategoryTranslator.translateCategory(sub.name, language)} (${sub.transactionCount})", fontSize = 15.sp, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(sub.formattedValue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = content)
                    }
                    if (isOpen) sub.transactions.forEach { DiscriminatedTransactionRow(transaction = it, categoryName = sub.name, color = content) }
                }
            }
        }
    }
}
