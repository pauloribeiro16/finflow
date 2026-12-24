package com.financas.app.ui.screens.analytics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.financas.app.core.i18n.tr
import com.financas.app.domain.model.AppDesign
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.usecase.MonthlyAnalyticsCalculator
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockBar
import com.financas.app.ui.components.BlockCard
import com.financas.app.ui.components.BlockEmpty
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.components.BlockTile
import com.financas.app.ui.components.designFill
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowCoral
import com.financas.app.ui.theme.FinflowSecondary
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import com.financas.app.ui.theme.LocalAppDesign
import kotlin.math.abs

@Composable
internal fun MonthView(
    uiState: AnalyticsUiState,
    onSelectParentCategory: (String?) -> Unit,
    onSelectBaseline: (ComparisonBaseline) -> Unit,
    onSelectDay: (Long) -> Unit,
    onToggleDisplay: () -> Unit,
    onShare: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FinflowBackground)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BaselineMenu(uiState.comparisonBaseline, onSelectBaseline, Modifier.weight(1f))
            DisplayAndShareActions(uiState, onToggleDisplay, onShare)
        }
        MonthTotals(uiState)
        Spacer(Modifier.height(12.dp))
        when {
            uiState.parentCategories.isEmpty() -> BlockEmpty(tr("Sem despesas neste mês.", "No spending this month."))
            else -> when (LocalAppDesign.current) {
                AppDesign.BLOCKS -> MonthCategories(uiState, onSelectParentCategory)
                AppDesign.CLASSIC -> MonthCategoriesClassic(uiState, onSelectParentCategory)
                AppDesign.STATEMENT -> MonthCategoriesStatement(uiState, onSelectParentCategory)
                AppDesign.LEVEL -> MonthCategoriesLevel(uiState, onSelectParentCategory)
            }
        }
        Spacer(Modifier.height(20.dp))
        WhereSection(uiState = uiState)
        MonthStructure(uiState)
        Spacer(Modifier.height(18.dp))
        DayByDaySection(uiState = uiState, onSelectDay = onSelectDay)
        Spacer(Modifier.height(12.dp))
        ExpandableSection(tr("Subscrições e pagamentos", "Subscriptions and payments"), tr("Custos que se repetem e como pagas", "Recurring costs and how you pay")) {
            HowSection(uiState = uiState)
        }
    }
}

@Composable
private fun BaselineMenu(selected: ComparisonBaseline, onSelect: (ComparisonBaseline) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(FinflowShapes.Chip)
                .clickable(role = Role.DropdownList) { open = true },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(selected.shortLabel(), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = FinflowTextPrimary, maxLines = 1)
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = FinflowTextPrimary)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            ComparisonBaseline.entries.forEach { baseline ->
                DropdownMenuItem(
                    text = { Text(baseline.shortLabel(), fontWeight = if (baseline == selected) FontWeight.Bold else FontWeight.Normal) },
                    onClick = {
                        open = false
                        onSelect(baseline)
                    }
                )
            }
        }
    }
}

@Composable
private fun ComparisonBaseline.shortLabel(): String = when (this) {
    ComparisonBaseline.PREVIOUS_MONTH -> tr("vs mês anterior", "vs last month")
    ComparisonBaseline.MONTHLY_AVERAGE -> tr("vs média mensal", "vs monthly average")
    ComparisonBaseline.SAME_MONTH_LAST_YEAR -> tr("vs ano anterior", "vs last year")
}

private fun signedPercent(percent: String, increased: Boolean): String =
    if (increased && !percent.startsWith("+") && percent != "0,0%") "+$percent" else percent

@Composable
private fun MonthTotals(uiState: AnalyticsUiState) {
    val comparison = uiState.comparison
    Text(tr("Gastaste", "You spent"), fontSize = 14.sp, color = FinflowTextPrimary)
    Row(verticalAlignment = Alignment.CenterVertically) {
        BigAmount(uiState.formattedTotalExpense, size = 36.sp, modifier = Modifier.weight(1f))
        comparison?.expenseDeltaPercent?.let {
            Text(
                signedPercent(it, comparison.expenseDeltaPositive),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (comparison.expenseDeltaPositive) FinflowCoral else FinflowSecondary
            )
        }
    }
    if (comparison == null) {
        Text(tr("Sem dados para comparar.", "No data to compare."), fontSize = 13.sp, color = FinflowTextSecondary)
    }
    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MonthFigure(
            tr("Recebeste", "You received"),
            uiState.formattedTotalIncome,
            comparison?.incomeDeltaPercent?.let { signedPercent(it, comparison.incomeDeltaPositive) },
            Modifier.weight(1f)
        )
        MonthFigure(
            tr("Poupaste, ${MoneyCents.formatPercent(uiState.savingsRatePercent)}", "You saved, ${MoneyCents.formatPercent(uiState.savingsRatePercent)}"),
            uiState.formattedNetSavings,
            comparison?.savingsDeltaPercent?.let { signedPercent(it, comparison.savingsDeltaPositive) },
            Modifier.weight(1f)
        )
    }
}

@Composable
internal fun MonthFigure(label: String, value: String, delta: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, fontSize = 13.sp, color = FinflowTextSecondary)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary, maxLines = 1)
        if (delta != null) Text(delta, fontSize = 13.sp, color = FinflowTextSecondary)
    }
}

@Composable
private fun MonthCategories(uiState: AnalyticsUiState, onSelectParentCategory: (String?) -> Unit) {
    val language = LocalAppLanguage.current
    val shown = uiState.parentCategories.find { it.id == uiState.selectedParentCategoryId } ?: uiState.parentCategories.firstOrNull()
    if (shown == null) {
        BlockEmpty(tr("Sem despesas neste mês.", "No spending this month."))
        return
    }
    val colors = BlockPalette.forCategory(shown.id)
    val delta = uiState.comparison?.deltaByCategory?.get(shown.id)
    BlockCard(colors = colors) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(CategoryTranslator.translateCategory(shown.name, language), fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = colors.content)
                val percent = MoneyCents.formatPercent(shown.percentageOfExpense)
                Text(
                    listOfNotNull(
                        tr("$percent dos gastos", "$percent of spending"),
                        delta?.delta?.takeIf { delta.deltaCents != 0L }
                    ).joinToString(", "),
                    fontSize = 14.sp,
                    color = colors.content
                )
            }
            Text(shown.formattedValue, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = colors.content)
        }
        SubcategoryList(shown, colors.content)
    }
    uiState.parentCategories.filter { it.id != shown.id }.chunked(3).forEach { row ->
        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(72.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row.forEach { parent ->
                BlockTile(
                    title = CategoryTranslator.translateCategory(parent.name, language),
                    value = parent.formattedValue,
                    colors = BlockPalette.forCategory(parent.id),
                    padding = 8.dp,
                    valueSize = 14.sp,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = { onSelectParentCategory(parent.id) }
                )
            }
        }
    }
}

@Composable
internal fun SubcategoryList(parent: ParentCategoryItem, color: Color, modifier: Modifier = Modifier) {
    val language = LocalAppLanguage.current
    var openSubcategory by remember(parent.id) { mutableStateOf<String?>(null) }
    Column(modifier.fillMaxWidth()) {
        parent.subcategories.forEach { sub ->
            val isOpen = openSubcategory == sub.id
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clickable(onClickLabel = tr("Ver movimentos", "See transactions")) { openSubcategory = if (isOpen) null else sub.id }
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${CategoryTranslator.translateCategory(sub.name, language)} (${sub.transactionCount})",
                        fontSize = 15.sp,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(sub.formattedValue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = color)
                }
                BlockBar((sub.percentageOfParent / 100.0).toFloat(), color, height = 6.dp, track = color.copy(alpha = 0.18f))
                if (isOpen) {
                    sub.transactions.forEach { DiscriminatedTransactionRow(transaction = it, categoryName = sub.name, color = color) }
                }
            }
        }
    }
}

@Composable
private fun MonthStructure(uiState: AnalyticsUiState) {
    val rigidity = uiState.rigidity
    if (rigidity.fixedExpenseCents == 0L && rigidity.variableExpenseCents == 0L) return
    val hasIncome = uiState.totalIncomeCents > 0L
    val fixedShare = MonthlyAnalyticsCalculator.calculateExpenseShare(rigidity.fixedExpenseCents, rigidity.fixedExpenseCents + rigidity.variableExpenseCents)
    BlockSection(
        title = if (hasIncome) tr("Do que recebeste", "Out of what you received") else tr("Fixos e variáveis", "Fixed and variable"),
        trailing = tr("${MoneyCents.formatPercent(fixedShare)} do gasto é fixo", "${MoneyCents.formatPercent(fixedShare)} of spending is fixed"),
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)
    )
    if (LocalAppDesign.current != AppDesign.BLOCKS) {
        val isOver = rigidity.netSavingsCents < 0L
        SplitBar(
            listOfNotNull(
                SplitPart(tr("Fixos", "Fixed"), rigidity.formattedFixed, rigidity.fixedExpenseCents, rigidity.fixedPercentOfIncome, BlockPalette.Plum),
                SplitPart(tr("Variáveis", "Variable"), rigidity.formattedVariable, rigidity.variableExpenseCents, rigidity.variablePercentOfIncome, BlockPalette.Tomato),
                if (hasIncome) SplitPart(
                    if (isOver) tr("A mais", "Overspent") else tr("Poupado", "Saved"),
                    rigidity.formattedSavings,
                    rigidity.netSavingsCents.coerceAtLeast(0L),
                    rigidity.savingsPercentOfIncome,
                    if (isOver) BlockPalette.Sun else BlockPalette.Mint
                ) else null
            ),
            showPercent = hasIncome
        )
        return
    }
    Row(modifier = Modifier.fillMaxWidth().height(76.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        StructureTile(tr("Fixos", "Fixed"), rigidity.formattedFixed, rigidity.fixedPercentOfIncome, hasIncome, BlockPalette.Plum)
        StructureTile(tr("Variáveis", "Variable"), rigidity.formattedVariable, rigidity.variablePercentOfIncome, hasIncome, BlockPalette.Tomato)
        if (hasIncome) {
            StructureTile(
                if (rigidity.netSavingsCents >= 0L) tr("Poupado", "Saved") else tr("A mais", "Overspent"),
                rigidity.formattedSavings,
                rigidity.savingsPercentOfIncome,
                true,
                if (rigidity.netSavingsCents >= 0L) BlockPalette.Mint else BlockPalette.Sun
            )
        }
    }
}

private data class SplitPart(val label: String, val value: String, val cents: Long, val percent: Double, val colors: BlockColor)

@Composable
private fun SplitBar(parts: List<SplitPart>, showPercent: Boolean) {
    Row(Modifier.fillMaxWidth().height(22.dp).clip(FinflowShapes.Small), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        parts.filter { it.cents > 0L }.forEach { Box(Modifier.weight(it.cents.toFloat()).fillMaxHeight().background(it.colors.container)) }
    }
    parts.forEach { part ->
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(12.dp).clip(FinflowShapes.Small).background(part.colors.container))
            Text(part.label, fontSize = 15.sp, color = FinflowTextPrimary, modifier = Modifier.weight(1f))
            if (showPercent) Text(MoneyCents.formatPercent(part.percent), fontSize = 14.sp, color = FinflowTextSecondary)
            Text(part.value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
        }
    }
}

@Composable
private fun RowScope.StructureTile(title: String, value: String, percent: Double, showPercent: Boolean, colors: BlockColor) {
    BlockTile(
        title = if (showPercent) "$title, ${MoneyCents.formatPercent(percent)}" else title,
        value = value,
        colors = colors,
        padding = 8.dp,
        valueSize = 14.sp,
        modifier = Modifier.weight(kotlin.math.abs(percent).toFloat().coerceIn(28f, 60f)).fillMaxHeight()
    )
}

@Composable
private fun ExpandableSection(title: String, subtitle: String, content: @Composable () -> Unit) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(FinflowShapes.Control)
            .designFill(BlockPalette.Neutral, FinflowShapes.Control)
            .clickable(role = Role.Button) { expanded = !expanded }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
            Text(subtitle, fontSize = 13.sp, color = FinflowTextSecondary)
        }
        Icon(
            if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            contentDescription = if (expanded) tr("Recolher", "Collapse") else tr("Expandir", "Expand"),
            tint = FinflowTextPrimary
        )
    }
    AnimatedVisibility(visible = expanded) {
        Box(Modifier.padding(vertical = 12.dp)) { content() }
    }
}
