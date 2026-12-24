package com.financas.app.ui.screens.account

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.BudgetEntity
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.domain.model.MoneyCents
import com.financas.app.ui.components.BlockBar
import com.financas.app.ui.components.BlockMarker
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun BudgetRowItem(budget: BudgetEntity, category: CategoryEntity?, onEdit: () -> Unit, onDelete: () -> Unit) {
    val isPrivacy = LocalPrivacyMode.current
    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        BlockMarker(BlockPalette.forCategory(category).container)
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Text(CategoryTranslator.translateCategory(category?.name ?: budget.categoryId, LocalAppLanguage.current), fontSize = 16.sp, fontWeight = FontWeight.Medium, color = FinflowTextPrimary)
            Text(tr("até ${MoneyCents.formatCents(budget.limitCents, isPrivacy)} por mês", "up to ${MoneyCents.formatCents(budget.limitCents, isPrivacy)} a month"), fontSize = 13.sp, color = FinflowTextSecondary)
        }
        IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = tr("Editar orçamento", "Edit budget"), tint = FinflowTextPrimary, modifier = Modifier.size(20.dp)) }
        IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, contentDescription = tr("Eliminar orçamento", "Delete budget"), tint = FinflowTextPrimary, modifier = Modifier.size(20.dp)) }
    }
}

@Composable
internal fun GoalRowItem(item: GoalWithProgress, onArchive: () -> Unit, onDelete: () -> Unit) {
    val goal = item.goal
    val isPrivacy = LocalPrivacyMode.current
    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(goal.name + if (goal.archived) tr(" (arquivada)", " (archived)") else "", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = FinflowTextPrimary)
            BlockBar((item.progress.percentComplete / 100.0).toFloat(), if (goal.archived) BlockPalette.Stone.container else BlockPalette.Mint.container)
            Text(
                listOf(
                    tr("${MoneyCents.formatPercent(item.progress.percentComplete)} de ${MoneyCents.formatCents(goal.targetCents, isPrivacy)}", "${MoneyCents.formatPercent(item.progress.percentComplete)} of ${MoneyCents.formatCents(goal.targetCents, isPrivacy)}"),
                    goal.deadlineYearMonth?.let { tr("prazo ${formatMonthYear(it)}", "due ${formatMonthYear(it)}") } ?: tr("sem prazo", "no deadline")
                ).joinToString(", "),
                fontSize = 13.sp,
                color = FinflowTextSecondary
            )
        }
        if (!goal.archived) {
            IconButton(onClick = onArchive) { Icon(Icons.Outlined.Archive, contentDescription = tr("Arquivar meta", "Archive goal"), tint = FinflowTextPrimary, modifier = Modifier.size(20.dp)) }
        }
        IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, contentDescription = tr("Eliminar meta", "Delete goal"), tint = FinflowTextPrimary, modifier = Modifier.size(20.dp)) }
    }
}

internal fun parseEurosToCents(raw: String): Long? {
    val cleaned = raw.trim().replace("€", "").trim()
    if (cleaned.isEmpty()) return null
    val value = cleaned.replace(',', '.').toDoubleOrNull() ?: return null
    if (value <= 0.0) return null
    return Math.round(value * 100.0)
}

internal fun parseDeadlineYearMonth(yearInput: String, monthInput: String): Int? {
    val year = yearInput.trim().toIntOrNull() ?: return null
    val month = monthInput.trim().toIntOrNull() ?: return null
    if (month !in 1..12) return null
    if (year !in 1900..2999) return null
    return year * 100 + month
}

internal fun formatMonthYear(yearMonth: Int): String {
    val ym = YearMonth.of(yearMonth / 100, yearMonth % 100)
    return ym.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.forLanguageTag("pt-PT")))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.forLanguageTag("pt-PT")) else it.toString() }
}

@Composable
internal fun CategoryGroup(
    parent: CategoryEntity,
    subcategories: List<CategoryEntity>,
    onAddSubcategory: () -> Unit,
    onDeleteSubcategory: (CategoryEntity) -> Unit
) {
    var isExpanded by rememberSaveable(parent.id) { mutableStateOf(false) }
    val language = LocalAppLanguage.current
    val colors = BlockPalette.forCategory(parent)
    Column(modifier = Modifier.fillMaxWidth().clip(FinflowShapes.Control).background(colors.container)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button) { isExpanded = !isExpanded }.padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(CategoryTranslator.translateCategory(parent.name, language), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.content)
                Text(
                    tr("${subcategories.size} subcategorias", "${subcategories.size} subcategories") + if (parent.type == "INCOME") tr(", receita", ", income") else tr(", despesa", ", expense"),
                    fontSize = 13.sp,
                    color = colors.content
                )
            }
            IconButton(onClick = onAddSubcategory) { Icon(Icons.Outlined.Add, contentDescription = tr("Adicionar subcategoria", "Add subcategory"), tint = colors.content) }
            Icon(
                if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (isExpanded) tr("Recolher", "Collapse") else tr("Expandir", "Expand"),
                tint = colors.content,
                modifier = Modifier.padding(end = 10.dp)
            )
        }
        AnimatedVisibility(visible = isExpanded) {
            Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, bottom = 8.dp)) {
                if (subcategories.isEmpty()) Text(tr("Sem subcategorias.", "No subcategories."), fontSize = 14.sp, color = colors.content)
                subcategories.forEach { sub ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            CategoryTranslator.translateCategory(sub.name, language) + if (sub.isDefaultFixed) tr(", fixo", ", fixed") else "",
                            fontSize = 15.sp,
                            color = colors.content,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onDeleteSubcategory(sub) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = tr("Eliminar ${sub.name}", "Delete ${sub.name}"), tint = colors.content, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}
