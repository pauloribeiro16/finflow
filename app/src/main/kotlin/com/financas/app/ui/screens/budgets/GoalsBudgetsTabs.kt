package com.financas.app.ui.screens.budgets

import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.usecase.BudgetProgress
import com.financas.app.domain.usecase.BudgetStatus
import com.financas.app.domain.usecase.GoalProgress
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockBar
import com.financas.app.ui.components.BlockCard
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockDialog
import com.financas.app.ui.components.BlockEmpty
import com.financas.app.ui.components.BlockInput
import com.financas.app.ui.components.BlockLabel
import com.financas.app.ui.components.BlockOptionRow
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import kotlin.math.abs

@Composable
fun GoalsTabContent(uiState: BudgetsUiState, onAddNewGoal: () -> Unit) {
    val count = uiState.goals.count { it.percentComplete < 100.0 }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    uiState.goals.isEmpty() -> tr("Sem metas", "No goals")
                    count == 0 -> tr("Metas cumpridas", "Goals reached")
                    count == 1 -> tr("1 meta a andar", "1 goal in progress")
                    else -> tr("$count metas a andar", "$count goals in progress")
                },
                fontSize = 28.sp,
                lineHeight = 33.sp,
                fontWeight = FontWeight.Bold,
                color = FinflowTextPrimary,
                modifier = Modifier.weight(1f)
            )
            BlockChip(tr("Nova", "New"), leading = Icons.Outlined.Add, onClick = onAddNewGoal)
        }
        if (uiState.goals.isEmpty()) {
            BlockEmpty(tr("Cria uma meta, como um fundo de emergência ou as férias.", "Create a goal, such as an emergency fund or a holiday."))
        } else {
            Text(tr("A cor enche o bloco à medida que poupas.", "Colour fills the block as you save."), fontSize = 15.sp, lineHeight = 21.sp, color = FinflowTextSecondary)
        }
        uiState.goals.forEachIndexed { index, goal -> GoalBlock(goal, index) }
    }
}

@Composable
private fun GoalBlock(goal: GoalProgress, index: Int) {
    val isPrivacy = LocalPrivacyMode.current
    val money: (Long) -> String = { MoneyCents.formatCents(it, isPrivacy) }
    val fill = when (index % 5) {
        0 -> BlockPalette.Mint
        1 -> BlockPalette.Sky
        2 -> BlockPalette.Sun
        3 -> BlockPalette.Pink
        else -> BlockPalette.Lilac
    }
    val isComplete = goal.percentComplete >= 100.0
    val fraction = (goal.percentComplete / 100.0).toFloat().coerceIn(0f, 1f)
    val base = lerp(fill.container, if (fill.content.luminance() < 0.5f) Color.White else Color.Black, 0.62f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 190.dp)
            .clip(FinflowShapes.Card)
            .background(base)
            .drawBehind { drawRect(fill.container, size = size.copy(width = size.width * fraction)) }
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(goal.name, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = fill.content)
            BigAmount(money(goal.accumulatedSavingsCents), size = 32.sp, color = fill.content)
            Text(tr("de ${money(goal.targetCents)}, ${MoneyCents.formatPercent(goal.percentComplete, 0)}", "of ${money(goal.targetCents)}, ${MoneyCents.formatPercent(goal.percentComplete, 0)}"), fontSize = 14.sp, color = fill.content)
        }
        Column(modifier = Modifier.padding(top = 12.dp)) {
            val remaining = (goal.targetCents - goal.accumulatedSavingsCents).coerceAtLeast(0L)
            Text(
                if (isComplete) tr("Meta cumprida", "Goal reached") else tr("Faltam ${money(remaining)}", "${money(remaining)} to go"),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = fill.content
            )
            val deadline = goal.deadlineYearMonth?.let { "${(it % 100).toString().padStart(2, '0')}/${it / 100}" }
            val lines = listOfNotNull(
                goal.averageMonthlySavingsCents.takeIf { it > 0L }?.let { tr("Poupas em média ${money(it)} por mês", "You save ${money(it)} a month on average") },
                goal.projectedMonthsToComplete?.takeIf { !isComplete }?.let { tr("Previsão: $it meses", "Forecast: $it months") },
                if (deadline == null) tr("Sem data limite", "No deadline")
                else listOfNotNull(
                    tr("Prazo $deadline", "Deadline $deadline"),
                    goal.monthsRemaining?.let { tr("$it meses restantes", "$it months left") },
                    goal.onTrack?.takeIf { !isComplete }?.let { if (it) tr("no ritmo", "on track") else tr("abaixo do ritmo", "below pace") }
                ).joinToString(", ")
            )
            lines.forEach { Text(it, fontSize = 14.sp, lineHeight = 19.sp, color = fill.content) }
        }
    }
}

@Composable
fun BudgetsTabContent(uiState: BudgetsUiState, onAddNewBudget: () -> Unit) {
    val isPrivacy = LocalPrivacyMode.current
    val money: (Long) -> String = { MoneyCents.formatCents(it, isPrivacy) }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (uiState.categoryBudgets.isNotEmpty()) {
            val isOver = uiState.totalRemainingCents < 0L
            val colors = if (isOver) BlockPalette.Tomato else BlockPalette.Mint
            BlockCard(colors = colors) {
                Text(if (isOver) tr("Passaste o orçamento", "Over budget") else tr("Ainda disponível", "Still available"), fontSize = 15.sp, color = colors.content)
                BigAmount(money(kotlin.math.abs(uiState.totalRemainingCents)), size = 42.sp, color = colors.content)
                BlockBar((uiState.percentUsed / 100.0).toFloat(), colors.content, Modifier.padding(vertical = 8.dp), track = colors.content.copy(alpha = 0.18f))
                Text(
                    tr("${money(uiState.totalSpentCents)} de ${money(uiState.totalLimitCents)}, ${MoneyCents.formatPercent(uiState.percentUsed)}", "${money(uiState.totalSpentCents)} of ${money(uiState.totalLimitCents)}, ${MoneyCents.formatPercent(uiState.percentUsed)}"),
                    fontSize = 14.sp,
                    color = colors.content
                )
                Text(
                    tr("Faltam ${uiState.daysRemainingInMonth} dias, ${money(uiState.dailyBudgetRemainingCents)} por dia", "${uiState.daysRemainingInMonth} days left, ${money(uiState.dailyBudgetRemainingCents)} a day"),
                    fontSize = 14.sp,
                    color = colors.content
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Por categoria", "By category"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary, modifier = Modifier.weight(1f))
            BlockChip(tr("Novo", "New"), leading = Icons.Outlined.Add, onClick = onAddNewBudget)
        }
        if (uiState.categoryBudgets.isEmpty()) {
            BlockEmpty(tr("Ainda não tens orçamentos. Define um limite por mês para uma categoria.", "No budgets yet. Set a monthly limit for a category."))
        }
        uiState.categoryBudgets.forEach { BudgetRow(it) }
    }
}

@Composable
private fun BudgetRow(item: BudgetProgress) {
    val isPrivacy = LocalPrivacyMode.current
    val language = LocalAppLanguage.current
    val badge = when (item.status) {
        BudgetStatus.EXCEEDED -> tr("Ultrapassado", "Exceeded") to BlockPalette.Tomato
        BudgetStatus.WARNING -> tr("Atenção", "Warning") to BlockPalette.Sun
        BudgetStatus.OK -> null
    }
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                CategoryTranslator.translateCategory(item.categoryName, language),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = FinflowTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (badge != null) {
                Text(
                    badge.first,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badge.second.content,
                    modifier = Modifier.clip(FinflowShapes.Small).background(badge.second.container).padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            Text(MoneyCents.formatPercent(item.percentUsed), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
        }
        BlockBar((item.percentUsed / 100.0).toFloat(), BlockPalette.forCategory(item.categoryId).container, height = 14.dp)
        Text(
            tr("${MoneyCents.formatCents(item.spentCents, isPrivacy)} de ${MoneyCents.formatCents(item.limitCents, isPrivacy)}", "${MoneyCents.formatCents(item.spentCents, isPrivacy)} of ${MoneyCents.formatCents(item.limitCents, isPrivacy)}"),
            fontSize = 14.sp,
            color = FinflowTextSecondary
        )
    }
}

@Composable
fun AddBudgetDialog(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirm: (categoryId: String, limitCents: Long) -> Unit
) {
    val language = LocalAppLanguage.current
    var selected by remember { mutableStateOf(categories.firstOrNull()) }
    var limitText by remember { mutableStateOf("") }
    val cents = parseEuroToCents(limitText)

    BlockDialog(
        title = tr("Novo orçamento", "New budget"),
        onDismiss = onDismiss,
        confirmLabel = tr("Criar", "Create"),
        confirmEnabled = selected != null && cents > 0L,
        onConfirm = { selected?.let { onConfirm(it.id, cents) } }
    ) {
        BlockInput(tr("Limite por mês (€)", "Monthly limit (€)"), limitText, { limitText = it }, placeholder = tr("Ex.: 350", "E.g. 350"), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        BlockLabel(tr("Categoria", "Category"))
        categories.forEach { category ->
            BlockOptionRow(CategoryTranslator.translateCategory(category.name, language), selected = category.id == selected?.id) { selected = category }
        }
    }
}

@Composable
fun AddGoalDialog(onDismiss: () -> Unit, onConfirm: (name: String, targetCents: Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    val cents = parseEuroToCents(targetText)

    BlockDialog(
        title = tr("Nova meta", "New goal"),
        onDismiss = onDismiss,
        confirmLabel = tr("Criar", "Create"),
        confirmEnabled = name.isNotBlank() && cents > 0L,
        onConfirm = { onConfirm(name.trim(), cents) }
    ) {
        BlockInput(tr("Nome da meta", "Goal name"), name, { name = it }, placeholder = tr("Ex.: Férias de verão", "E.g. Summer holiday"))
        BlockInput(tr("Quanto queres juntar (€)", "How much to save (€)"), targetText, { targetText = it }, placeholder = tr("Ex.: 1500", "E.g. 1500"), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
    }
}
