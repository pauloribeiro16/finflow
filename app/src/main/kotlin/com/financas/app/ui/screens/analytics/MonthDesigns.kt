package com.financas.app.ui.screens.analytics

import com.financas.app.domain.model.MoneyCents
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.ui.components.BlockCard
import com.financas.app.ui.components.DonutSlice
import com.financas.app.ui.components.InteractiveDonutCanvas
import com.financas.app.ui.components.LevelTanks
import com.financas.app.ui.components.ShareItem
import com.financas.app.ui.components.ShareRows
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.screens.home.ClassicCard
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowCoral
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowSurfaceContainerLow
import com.financas.app.ui.theme.FinflowTextPrimary

@Composable
internal fun monthShares(uiState: AnalyticsUiState): List<ShareItem> {
    val language = LocalAppLanguage.current
    val deltas = uiState.comparison?.deltaByCategory.orEmpty()
    return uiState.parentCategories.map { parent ->
        val delta = deltas[parent.id]
        val percent = MoneyCents.formatPercent(parent.percentageOfExpense)
        ShareItem(
            key = parent.id,
            label = CategoryTranslator.translateCategory(parent.name, language),
            valueCents = parent.amountCents,
            colors = BlockPalette.forCategory(parent.id),
            detail = tr("$percent dos gastos", "$percent of spending"),
            trailing = delta?.let { if (it.deltaCents == 0L) tr("igual", "same") else it.delta },
            baselineCents = delta?.let { parent.amountCents - it.deltaCents },
            valueText = parent.formattedValue
        )
    }
}

@Composable
internal fun monthHeadline(uiState: AnalyticsUiState): String {
    val comparison = uiState.comparison ?: return tr("Sem dados para comparar.", "No data to compare.")
    val language = LocalAppLanguage.current
    val change = comparison.expenseDelta.trimStart('-', '−', '+', ' ')
    val deltas = comparison.deltaByCategory.values.filter { it.deltaCents != 0L }
    val driver = if (comparison.expenseDeltaPositive) deltas.maxByOrNull { it.deltaCents } else deltas.minByOrNull { it.deltaCents }
    val name = driver?.let { CategoryTranslator.translateCategory(it.categoryName, language) }
    val movement = when {
        comparison.expenseDeltaPositive -> tr("Gastaste $change a mais.", "You spent $change more.")
        deltas.isEmpty() || change == MoneyCents.formatCents(0L, false) -> tr("Gastaste o mesmo.", "You spent the same.")
        else -> tr("Gastaste $change a menos.", "You spent $change less.")
    }
    return when {
        name == null -> movement
        comparison.expenseDeltaPositive -> tr("$movement $name foi o que mais subiu.", "$movement $name rose the most.")
        else -> tr("$movement $name foi o que mais desceu.", "$movement $name fell the most.")
    }
}

@Composable
internal fun MonthCategoriesStatement(uiState: AnalyticsUiState, onSelectParentCategory: (String?) -> Unit) {
    Text(monthHeadline(uiState), fontSize = 16.sp, lineHeight = 22.sp, color = FinflowTextPrimary, modifier = Modifier.padding(bottom = 12.dp))
    HorizontalDivider(thickness = 1.5.dp, color = FinflowTextPrimary)
    ShareRows(
        items = monthShares(uiState),
        formatValue = { MoneyCents.formatWhole(it) },
        selectedKey = uiState.selectedParentCategoryId,
        onClick = onSelectParentCategory
    ) { id ->
        val parent = uiState.parentCategories.find { it.id == id } ?: return@ShareRows
        SubcategoryList(parent, FinflowTextPrimary, Modifier.background(FinflowSurfaceContainerLow).padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

@Composable
internal fun MonthCategoriesLevel(uiState: AnalyticsUiState, onSelectParentCategory: (String?) -> Unit) {
    val shares = monthShares(uiState)
    Text(monthHeadline(uiState), fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, color = FinflowTextPrimary)
    if (shares.any { it.baselineCents != null }) {
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(18.dp, 3.dp).background(FinflowCoral))
            Text(tr("nível com que estás a comparar", "level you are comparing with"), fontSize = 14.sp, color = FinflowTextPrimary)
        }
    }
    shares.chunked(6).forEach { group ->
        LevelTanks(
            items = group.map { item -> item.copy(valueText = item.valueText?.takeIf { it.endsWith("%") } ?: MoneyCents.formatWhole(item.valueCents)) },
            formatValue = { MoneyCents.formatWhole(it) },
            modifier = Modifier.padding(top = 16.dp),
            selectedKey = uiState.selectedParentCategoryId,
            onClick = onSelectParentCategory
        )
    }
    SelectedCategoryCard(uiState, Modifier.padding(top = 14.dp))
}

@Composable
internal fun MonthCategoriesClassic(uiState: AnalyticsUiState, onSelectParentCategory: (String?) -> Unit) {
    val language = LocalAppLanguage.current
    val selected = uiState.parentCategories.find { it.id == uiState.selectedParentCategoryId }
    val shares = monthShares(uiState)
    ClassicCard {
        Text(tr("Categorias", "Categories"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            InteractiveDonutCanvas(
                slices = uiState.parentCategories.mapIndexed { index, parent ->
                    DonutSlice(parent.id, parent.name, parent.amountCents, parent.percentageOfExpense, shares[index].colors.container)
                },
                selectedSliceId = uiState.selectedParentCategoryId,
                onSelectSlice = onSelectParentCategory,
                centerTitle = selected?.let { CategoryTranslator.translateCategory(it.name, language) } ?: tr("Total", "Total"),
                centerValue = selected?.formattedValue ?: uiState.formattedTotalExpense,
                centerSubtitle = selected?.let { MoneyCents.formatPercent(it.percentageOfExpense) },
                modifier = Modifier.size(200.dp)
            )
        }
        ShareRows(
            items = shares,
            formatValue = { MoneyCents.formatWhole(it) },
            selectedKey = uiState.selectedParentCategoryId,
            onClick = onSelectParentCategory
        ) { id ->
            val parent = uiState.parentCategories.find { it.id == id } ?: return@ShareRows
            SubcategoryList(parent, FinflowTextPrimary, Modifier.clip(FinflowShapes.Control).background(FinflowSurfaceContainerLow).padding(horizontal = 12.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun SelectedCategoryCard(uiState: AnalyticsUiState, modifier: Modifier = Modifier) {
    val language = LocalAppLanguage.current
    val shown = uiState.parentCategories.find { it.id == uiState.selectedParentCategoryId } ?: uiState.parentCategories.first()
    val colors = BlockPalette.Strong
    BlockCard(modifier = modifier, colors = colors) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(CategoryTranslator.translateCategory(shown.name, language), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.content, modifier = Modifier.weight(1f))
            Text(shown.formattedValue, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = colors.content)
        }
        Text(
            listOfNotNull(
                tr("${MoneyCents.formatPercent(shown.percentageOfExpense)} dos gastos", "${MoneyCents.formatPercent(shown.percentageOfExpense)} of spending"),
                uiState.comparison?.deltaByCategory?.get(shown.id)?.takeIf { it.deltaCents != 0L }?.delta
            ).joinToString(", "),
            fontSize = 14.sp,
            color = colors.content
        )
        SubcategoryList(shown, colors.content)
    }
}
