package com.financas.app.ui.screens.analytics

import com.financas.app.ui.theme.FinflowShapes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.usecase.MonthlyAnalyticsCalculator
import com.financas.app.ui.components.DonutSlice
import com.financas.app.ui.components.InteractiveDonutCanvas
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowBorder
import com.financas.app.ui.theme.FinflowCoral
import com.financas.app.ui.theme.FinflowSecondary
import com.financas.app.ui.theme.FinflowSurface
import com.financas.app.ui.theme.FinflowSurfaceContainer
import com.financas.app.ui.theme.FinflowSurfaceContainerLow
import com.financas.app.ui.theme.FinflowTextMuted
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary

@Composable
internal fun MonthView(
    uiState: AnalyticsUiState,
    onSelectParentCategory: (String?) -> Unit,
    onSelectBaseline: (ComparisonBaseline) -> Unit,
    onSelectDay: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FinflowBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MonthSummaryCard(uiState = uiState, onSelectBaseline = onSelectBaseline)
        MonthCategoriesCard(uiState = uiState, onSelectParentCategory = onSelectParentCategory)
        ExpandableSection(
            title = tr("Onde gastaste", "Where you spent"),
            subtitle = tr("Contextos e lojas", "Contexts and shops")
        ) {
            WhereSection(uiState = uiState)
        }
        ExpandableSection(
            title = tr("Fixos, subscrições e pagamentos", "Fixed costs, subscriptions and payments"),
            subtitle = run {
                val fixedShare = MonthlyAnalyticsCalculator.calculateExpenseShare(
                    uiState.rigidity.fixedExpenseCents,
                    uiState.rigidity.fixedExpenseCents + uiState.rigidity.variableExpenseCents
                )
                tr(
                    "${MoneyCents.formatPercent(fixedShare)} do gasto é fixo",
                    "${MoneyCents.formatPercent(fixedShare)} of spending is fixed"
                )
            }
        ) {
            HowSection(uiState = uiState)
        }
        ExpandableSection(
            title = tr("Dia a dia", "Day by day"),
            subtitle = tr("Calendário do mês", "Month calendar")
        ) {
            DayByDaySection(uiState = uiState, onSelectDay = onSelectDay)
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun MonthSummaryCard(
    uiState: AnalyticsUiState,
    onSelectBaseline: (ComparisonBaseline) -> Unit
) {
    val comparison = uiState.comparison
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = FinflowShapes.Card,
        colors = CardDefaults.cardColors(containerColor = FinflowSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = tr("Gasto em ${uiState.monthTitle}", "Spent in ${uiState.monthTitle}"),
                fontSize = 13.sp,
                color = FinflowTextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = uiState.formattedTotalExpense,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FinflowTextPrimary
                )
                if (comparison?.expenseDeltaPercent != null) {
                    DeltaText(
                        percent = comparison.expenseDeltaPercent,
                        increased = comparison.expenseDeltaPositive,
                        increaseIsBad = true,
                        fontSize = 13
                    )
                }
            }

            BaselineSelector(selected = uiState.comparisonBaseline, onSelect = onSelectBaseline)
            if (comparison == null) {
                Text(
                    text = tr("Sem dados para comparar com esta base.", "No data to compare against this baseline."),
                    fontSize = 12.sp,
                    color = FinflowTextMuted
                )
            }

            HorizontalDivider(color = FinflowBorder)

            Row(modifier = Modifier.fillMaxWidth()) {
                SummaryFigure(
                    label = tr("Recebido", "Received"),
                    value = uiState.formattedTotalIncome,
                    deltaPercent = comparison?.incomeDeltaPercent,
                    increased = comparison?.incomeDeltaPositive == true,
                    increaseIsBad = false,
                    modifier = Modifier.weight(1f)
                )
                SummaryFigure(
                    label = tr(
                        "Poupado · ${MoneyCents.formatPercent(uiState.savingsRatePercent)}",
                        "Saved · ${MoneyCents.formatPercent(uiState.savingsRatePercent)}"
                    ),
                    value = uiState.formattedNetSavings,
                    deltaPercent = comparison?.savingsDeltaPercent,
                    increased = comparison?.savingsDeltaPositive == true,
                    increaseIsBad = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BaselineSelector(
    selected: ComparisonBaseline,
    onSelect: (ComparisonBaseline) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FinflowShapes.Control)
            .border(1.dp, FinflowBorder, FinflowShapes.Control)
    ) {
        ComparisonBaseline.entries.forEach { baseline ->
            val isSelected = baseline == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (isSelected) FinflowSurfaceContainer else Color.Transparent)
                    .clickable { onSelect(baseline) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = baseline.shortLabel(),
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) FinflowTextPrimary else FinflowTextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ComparisonBaseline.shortLabel(): String = when (this) {
    ComparisonBaseline.PREVIOUS_MONTH -> tr("vs mês anterior", "vs last month")
    ComparisonBaseline.MONTHLY_AVERAGE -> tr("vs média", "vs average")
    ComparisonBaseline.SAME_MONTH_LAST_YEAR -> tr("vs ano anterior", "vs last year")
}

@Composable
private fun SummaryFigure(
    label: String,
    value: String,
    deltaPercent: String?,
    increased: Boolean,
    increaseIsBad: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, fontSize = 12.sp, color = FinflowTextSecondary)
        Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
        if (deltaPercent != null) {
            DeltaText(percent = deltaPercent, increased = increased, increaseIsBad = increaseIsBad, fontSize = 11)
        }
    }
}

@Composable
private fun DeltaText(
    percent: String,
    increased: Boolean,
    increaseIsBad: Boolean,
    fontSize: Int
) {
    val isZero = percent.trimStart('-') == "0,0%"
    val text = when {
        isZero -> "= $percent"
        increased && !percent.startsWith("+") -> "+$percent"
        else -> percent
    }
    val color = when {
        isZero -> FinflowTextMuted
        increased == increaseIsBad -> FinflowCoral
        else -> FinflowSecondary
    }
    Text(text = text, fontSize = fontSize.sp, fontWeight = FontWeight.Medium, color = color)
}

@Composable
private fun MonthCategoriesCard(
    uiState: AnalyticsUiState,
    onSelectParentCategory: (String?) -> Unit
) {
    var expandedSubcategoryId by remember { mutableStateOf<String?>(null) }
    val deltas = uiState.comparison?.deltaByCategory.orEmpty()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = FinflowShapes.Card,
        colors = CardDefaults.cardColors(containerColor = FinflowSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = tr("Categorias", "Categories"),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = FinflowTextPrimary
            )

            if (uiState.parentCategories.isEmpty()) {
                Text(
                    text = tr("Sem despesas neste mês.", "No spending this month."),
                    fontSize = 13.sp,
                    color = FinflowTextMuted
                )
                return@Column
            }

            val selectedParent = uiState.parentCategories.find { it.id == uiState.selectedParentCategoryId }
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                InteractiveDonutCanvas(
                    slices = uiState.parentCategories.map { parent ->
                        DonutSlice(
                            id = parent.id,
                            name = parent.name,
                            amountCents = parent.amountCents,
                            percentage = parent.percentageOfExpense,
                            color = Color(parent.colorHex)
                        )
                    },
                    selectedSliceId = uiState.selectedParentCategoryId,
                    onSelectSlice = onSelectParentCategory,
                    centerTitle = selectedParent?.name ?: tr("Total", "Total"),
                    centerValue = selectedParent?.formattedValue ?: uiState.formattedTotalExpense,
                    centerSubtitle = selectedParent?.let { MoneyCents.formatPercent(it.percentageOfExpense) },
                    modifier = Modifier.size(200.dp)
                )
            }

            val maxAmount = uiState.parentCategories.maxOf { it.amountCents }.coerceAtLeast(1L)
            Column {
                uiState.parentCategories.forEachIndexed { index, parent ->
                    if (index > 0) HorizontalDivider(color = FinflowBorder)
                    val isExpanded = parent.id == uiState.selectedParentCategoryId
                    val delta = deltas[parent.id]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectParentCategory(if (isExpanded) null else parent.id) }
                            .padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(parent.colorHex))
                            )
                            Text(
                                text = parent.name,
                                fontSize = 14.sp,
                                color = FinflowTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (delta?.deltaPercent != null && delta.deltaCents != 0L) {
                                DeltaText(
                                    percent = delta.deltaPercent,
                                    increased = delta.deltaCents > 0L,
                                    increaseIsBad = true,
                                    fontSize = 11
                                )
                            }
                            Text(
                                text = parent.formattedValue,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FinflowTextPrimary
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (isExpanded) tr("Recolher", "Collapse") else tr("Expandir", "Expand"),
                                tint = FinflowTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(FinflowSurfaceContainerLow)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((parent.amountCents.toFloat() / maxAmount).coerceIn(0f, 1f))
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(parent.colorHex))
                                )
                            }
                            Text(
                                text = tr(
                                    "${MoneyCents.formatPercent(parent.percentageOfExpense)} · ${parent.transactionCount} mov.",
                                    "${MoneyCents.formatPercent(parent.percentageOfExpense)} · ${parent.transactionCount} txns"
                                ),
                                fontSize = 11.sp,
                                color = FinflowTextMuted
                            )
                        }
                    }

                    AnimatedVisibility(visible = isExpanded && parent.subcategories.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(FinflowShapes.Control)
                                .background(FinflowSurfaceContainerLow)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            parent.subcategories.forEach { sub ->
                                val isSubExpanded = expandedSubcategoryId == sub.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedSubcategoryId = if (isSubExpanded) null else sub.id }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = sub.name,
                                        fontSize = 13.sp,
                                        color = FinflowTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = tr("${sub.transactionCount} mov.", "${sub.transactionCount} txns"),
                                        fontSize = 11.sp,
                                        color = FinflowTextMuted
                                    )
                                    Text(
                                        text = sub.formattedValue,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = FinflowTextPrimary
                                    )
                                }
                                if (isSubExpanded) {
                                    Column(
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        sub.transactions.forEach { tx ->
                                            DiscriminatedTransactionRow(
                                                transaction = tx,
                                                categoryName = sub.name,
                                                displayMode = uiState.displayMode,
                                                totalIncomeCents = uiState.totalIncomeCents
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableSection(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(FinflowShapes.Card)
                .clickable { expanded = !expanded },
            shape = FinflowShapes.Card,
            colors = CardDefaults.cardColors(containerColor = FinflowSurface),
            border = if (expanded) BorderStroke(1.dp, FinflowBorder) else null
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
                    Text(text = subtitle, fontSize = 12.sp, color = FinflowTextSecondary)
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) tr("Recolher", "Collapse") else tr("Expandir", "Expand"),
                    tint = FinflowTextMuted
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            content()
        }
    }
}
