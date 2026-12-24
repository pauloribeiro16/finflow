package com.financas.app.ui.screens.account

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.domain.model.MoneyCents
import com.financas.app.data.entity.BudgetEntity
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.GoalEntity
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockConfirmDelete
import com.financas.app.ui.components.BlockDialog
import com.financas.app.ui.components.BlockInput
import com.financas.app.ui.components.BlockLabel
import com.financas.app.ui.components.BlockSwitchRow
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import java.time.Month

private val DecimalKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal)
private val NumberKeyboard = KeyboardOptions(keyboardType = KeyboardType.Number)

@Composable
private fun permanentWarning(): String = tr("Esta ação é definitiva e não pode ser anulada.", "This action is permanent and cannot be undone.")

@Composable
internal fun AddSubcategoryDialog(
    viewModel: AccountViewModel,
    uiState: AccountUiState,
    targetParentForSubcategory: CategoryEntity?,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    var name by remember { mutableStateOf("") }
    var isFixed by remember { mutableStateOf(false) }
    var parentId by remember { mutableStateOf(targetParentForSubcategory?.id ?: uiState.parentCategories.firstOrNull()?.id ?: "") }

    BlockDialog(
        title = tr("Nova subcategoria", "New subcategory"),
        onDismiss = onDismiss,
        confirmLabel = tr("Adicionar", "Add"),
        confirmEnabled = name.isNotBlank() && parentId.isNotBlank(),
        onConfirm = {
            viewModel.addSubcategory(parentId = parentId, name = name, isFixed = isFixed)
            onDismiss()
        }
    ) {
        BlockInput(tr("Nome da subcategoria", "Subcategory name"), name, { name = it })
        BlockSwitchRow(tr("Repete-se todos os meses", "Repeats every month"), isFixed, { isFixed = it }, subtitle = tr("Só uma etiqueta para a análise", "Just a label for the analysis"))
        BlockLabel(tr("Dentro de", "Inside"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            uiState.parentCategories.forEach { parent ->
                BlockChip(CategoryTranslator.translateCategory(parent.name, language), selected = parent.id == parentId) { parentId = parent.id }
            }
        }
    }
}

@Composable
internal fun DeleteSubcategoryDialog(viewModel: AccountViewModel, sub: CategoryEntity, onDismiss: () -> Unit) {
    BlockConfirmDelete(tr("Apagar ${sub.name}?", "Delete ${sub.name}?"), permanentWarning(), onDismiss) {
        viewModel.deleteSubcategory(sub)
        onDismiss()
    }
}

@Composable
internal fun AddContextDialog(viewModel: AccountViewModel, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    BlockDialog(
        title = tr("Novo contexto", "New context"),
        subtitle = tr("Onde gastas: escritório, férias, casa…", "Where you spend: office, holidays, home…"),
        onDismiss = onDismiss,
        confirmLabel = tr("Guardar", "Save"),
        confirmEnabled = name.isNotBlank(),
        onConfirm = {
            viewModel.addContextTag(name)
            onDismiss()
        }
    ) {
        BlockInput(tr("Nome do contexto", "Context name"), name, { name = it })
    }
}

@Composable
internal fun RestoreBackupDialog(onPickFile: () -> Unit, onRestoreText: (String) -> Unit, onDismiss: () -> Unit) {
    var json by remember { mutableStateOf("") }
    BlockDialog(
        title = tr("Restaurar uma cópia", "Restore a copy"),
        onDismiss = onDismiss,
        confirmLabel = tr("Restaurar texto", "Restore text"),
        confirmEnabled = json.isNotBlank(),
        onConfirm = {
            val content = json
            onDismiss()
            json = ""
            onRestoreText(content)
        }
    ) {
        BlockButton(
            tr("Escolher ficheiro", "Choose file"),
            onClick = {
                onDismiss()
                onPickFile()
            },
            modifier = Modifier.fillMaxWidth(),
            colors = BlockPalette.Strong,
            leading = Icons.Outlined.FileDownload
        )
        Text(tr("Aceita .finflow e .json", "Accepts .finflow and .json"), fontSize = 13.sp, color = FinflowTextSecondary)
        BlockInput(tr("Ou cola o texto JSON", "Or paste the JSON text"), json, { json = it }, Modifier.heightIn(max = 160.dp), singleLine = false, minHeight = 110.dp)
    }
}

@Composable
internal fun AddBudgetDialog(viewModel: AccountViewModel, categoriesAvailableForBudget: List<CategoryEntity>, onDismiss: () -> Unit) {
    val language = LocalAppLanguage.current
    var categoryId by remember { mutableStateOf(categoriesAvailableForBudget.firstOrNull()?.id ?: "") }
    var limitText by remember { mutableStateOf("") }
    val limitCents = parseEurosToCents(limitText)

    BlockDialog(
        title = tr("Novo orçamento", "New budget"),
        onDismiss = onDismiss,
        confirmLabel = tr("Criar", "Create"),
        confirmEnabled = categoryId.isNotBlank() && limitCents != null,
        onConfirm = {
            if (limitCents != null) {
                viewModel.addBudget(categoryId, limitCents)
                onDismiss()
            }
        }
    ) {
        if (categoriesAvailableForBudget.isEmpty()) {
            Text(tr("Todas as categorias de despesa já têm orçamento.", "All expense categories already have a budget."), fontSize = 15.sp, color = FinflowTextPrimary)
        } else {
            BlockInput(tr("Limite por mês (€)", "Monthly limit (€)"), limitText, { limitText = it }, keyboardOptions = DecimalKeyboard)
            BlockLabel(tr("Categoria", "Category"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                categoriesAvailableForBudget.forEach { category ->
                    BlockChip(CategoryTranslator.translateCategory(category.name, language), selected = category.id == categoryId) { categoryId = category.id }
                }
            }
        }
    }
}

@Composable
internal fun EditBudgetDialog(viewModel: AccountViewModel, budget: BudgetEntity, categoriesById: Map<String, CategoryEntity>, onDismiss: () -> Unit) {
    var limitText by remember(budget.id) { mutableStateOf(MoneyCents.formatForInput(budget.limitCents)) }
    val limitCents = parseEurosToCents(limitText)
    BlockDialog(
        title = tr("Editar orçamento", "Edit budget"),
        subtitle = CategoryTranslator.translateCategory(categoriesById[budget.categoryId]?.name ?: budget.categoryId, LocalAppLanguage.current),
        onDismiss = onDismiss,
        confirmLabel = tr("Guardar", "Save"),
        confirmEnabled = limitCents != null,
        onConfirm = {
            if (limitCents != null) {
                viewModel.updateBudgetLimit(budget, limitCents)
                onDismiss()
            }
        }
    ) {
        BlockInput(tr("Limite por mês (€)", "Monthly limit (€)"), limitText, { limitText = it }, keyboardOptions = DecimalKeyboard)
    }
}

@Composable
internal fun DeleteBudgetDialog(viewModel: AccountViewModel, budget: BudgetEntity, onDismiss: () -> Unit) {
    BlockConfirmDelete(tr("Apagar orçamento?", "Delete budget?"), permanentWarning(), onDismiss) {
        viewModel.deleteBudget(budget)
        onDismiss()
    }
}

@Composable
internal fun AddGoalDialog(viewModel: AccountViewModel, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var hasDeadline by remember { mutableStateOf(false) }
    var yearText by remember { mutableStateOf("") }
    var monthText by remember { mutableStateOf("") }
    val targetCents = parseEurosToCents(targetText)
    val deadline = if (hasDeadline) parseDeadlineYearMonth(yearText, monthText) else null

    BlockDialog(
        title = tr("Nova meta", "New goal"),
        onDismiss = onDismiss,
        confirmLabel = tr("Criar", "Create"),
        confirmEnabled = name.isNotBlank() && targetCents != null && (!hasDeadline || deadline != null),
        onConfirm = {
            if (targetCents != null) {
                viewModel.createGoal(name, targetCents, deadline)
                onDismiss()
            }
        }
    ) {
        BlockInput(tr("Nome da meta", "Goal name"), name, { name = it })
        BlockInput(tr("Quanto queres juntar (€)", "How much to save (€)"), targetText, { targetText = it }, keyboardOptions = DecimalKeyboard)
        BlockSwitchRow(tr("Definir prazo", "Set a deadline"), hasDeadline, { hasDeadline = it })
        if (hasDeadline) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BlockInput(tr("Mês (1 a 12)", "Month (1 to 12)"), monthText, { monthText = it }, Modifier.weight(1f), keyboardOptions = NumberKeyboard)
                BlockInput(tr("Ano (AAAA)", "Year (YYYY)"), yearText, { yearText = it }, Modifier.weight(1f), keyboardOptions = NumberKeyboard)
            }
        }
    }
}

@Composable
internal fun DeleteGoalDialog(viewModel: AccountViewModel, goal: GoalEntity, onDismiss: () -> Unit) {
    BlockConfirmDelete(tr("Apagar ${goal.name}?", "Delete ${goal.name}?"), permanentWarning(), onDismiss) {
        viewModel.deleteGoal(goal)
        onDismiss()
    }
}
