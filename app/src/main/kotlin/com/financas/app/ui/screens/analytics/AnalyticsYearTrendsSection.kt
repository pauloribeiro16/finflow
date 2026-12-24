package com.financas.app.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.usecase.ChartScale
import com.financas.app.ui.components.BlockCard
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockChipRow
import com.financas.app.ui.components.InteractiveLineChart
import com.financas.app.ui.components.InteractiveYearComparisonChart
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowSecondary
import com.financas.app.ui.theme.FinflowTextPrimary
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
internal fun YearTrendsSection(
    uiState: AnalyticsUiState,
    onSelectMonth: (Int) -> Unit,
    onSelectEvolutionCategory: (String?) -> Unit
) {
    val language = LocalAppLanguage.current
    val selectedYear = uiState.annualAnalysis.selectedYear
    val selectedIndex = uiState.selectedEvolutionMonth?.takeIf { it / 100 == selectedYear }?.let { (it % 100) - 1 }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        val trend = uiState.categoryTrend
        if (trend != null && uiState.trendChips.isNotEmpty()) {
            AnalyticsPanel(tr("Evolução por categoria", "Category over time")) {
                BlockChipRow {
                    uiState.trendChips.forEach { chip ->
                        BlockChip(CategoryTranslator.translateCategory(chip.name, language), selected = chip.selected) { onSelectEvolutionCategory(chip.categoryId) }
                    }
                }
                InteractiveLineChart(
                    points = trend.points,
                    selectedIndex = selectedIndex,
                    onSelectIndex = { onSelectMonth(selectedYear * 100 + it + 1) },
                    averageValue = trend.averageExpenseCents.toDouble().takeIf { it > 0.0 },
                    averageLabel = tr("Média", "Average"),
                    tickFormatter = { ChartScale.formatCompactCents(it.roundToLong()) },
                    lineColor = BlockPalette.Tomato.container
                )
                if (trend.selectedMonthDetail != null) {
                    val deviation = trend.selectedMonthDeviation?.let {
                        val percent = MoneyCents.formatPercent(abs(it))
                        if (it > 0.0) tr(", $percent acima da média do ano", ", $percent above this year's average")
                        else tr(", $percent abaixo da média do ano", ", $percent below this year's average")
                    }.orEmpty()
                    Text(trend.selectedMonthDetail + deviation, fontSize = 14.sp, color = FinflowTextPrimary)
                }
            }
        }

        uiState.savingsRateTrend?.let { savings ->
            AnalyticsPanel(tr("Quanto poupas do que recebes", "How much of your income you save"), tr("Meta de 20%. Média de ${savings.formattedAverage}.", "20% goal. Average of ${savings.formattedAverage}.")) {
                InteractiveLineChart(
                    points = savings.points,
                    selectedIndex = selectedIndex,
                    onSelectIndex = { onSelectMonth(selectedYear * 100 + it + 1) },
                    averageValue = savings.averageRatePercent.takeIf { it != 0.0 },
                    averageLabel = tr("Média", "Average"),
                    referenceValue = 20.0,
                    referenceLabel = tr("Meta 20%", "Goal 20%"),
                    tickFormatter = { ChartScale.formatCompactPercent(it) },
                    lineColor = FinflowSecondary
                )
            }
        }

        val yearPalette = listOf(BlockPalette.Sky, BlockPalette.Tomato, BlockPalette.Sun, BlockPalette.Mint).map { it.container }
        if (uiState.yearComparison.isNotEmpty() || uiState.yearTotals.isNotEmpty()) {
            AnalyticsPanel(tr("Entre anos", "Across years"), tr("Gasto de cada mês, por ano", "Spending each month, by year")) {
                if (uiState.yearComparison.isNotEmpty()) InteractiveYearComparisonChart(years = uiState.yearComparison.mapIndexed { index, year -> year.copy(color = yearPalette[index % yearPalette.size]) }, modifier = Modifier.fillMaxWidth())
                uiState.yearTotals.forEach { totals ->
                    val colors = if (totals.year == selectedYear) BlockPalette.Strong else BlockPalette.Neutral
                    BlockCard(colors = colors) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(totals.year.toString(), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.content, modifier = Modifier.weight(1f))
                            Text(tr("gasto ${totals.formattedExpense}", "spent ${totals.formattedExpense}"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.content)
                        }
                        Text(
                            tr("Recebido ${totals.formattedIncome}, poupado ${totals.formattedSavings} (${totals.formattedRate})", "Received ${totals.formattedIncome}, saved ${totals.formattedSavings} (${totals.formattedRate})"),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = colors.content
                        )
                    }
                }
            }
        }
    }
}
