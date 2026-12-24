package com.financas.app.ui.screens.addsheet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.seed.DefaultSeed
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.usecase.InvestmentTransferRules
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockChipRow
import com.financas.app.ui.components.BlockEmpty
import com.financas.app.ui.components.BlockFieldButton
import com.financas.app.ui.components.BlockLabel
import com.financas.app.ui.components.BlockNumpad
import com.financas.app.ui.components.BlockOptionRow
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.components.BlockSegmented
import com.financas.app.ui.components.BlockSwitchRow
import com.financas.app.ui.components.BlockTextField
import com.financas.app.ui.components.DateDropdownDialog
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockInk
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionBottomSheet(
    viewModel: AddTransactionViewModel,
    onDismissRequest: () -> Unit,
    onSaveSuccess: () -> Unit = onDismissRequest,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCreateCategory by remember { mutableStateOf(false) }
    var step by rememberSaveable {
        mutableIntStateOf(if (uiState.editingTransactionId != null || uiState.amountCents > 0) 3 else 1)
    }
    val typeColors = when (uiState.type) {
        "INCOME" -> BlockPalette.Mint
        "TRANSFER" -> BlockPalette.Sky
        else -> BlockPalette.Tomato
    }
    val needsAsset = uiState.requiresInvestmentDestination() && uiState.effectiveInvestmentAssetId() == null

    BackHandler(enabled = step > 1) { step -= 1 }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = FinflowTheme.colors.background,
        shape = FinflowShapes.Sheet,
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.96f)) {
            val steps: @Composable (BlockColor) -> Unit = { colors ->
                AddSheetSteps(
                    currentStep = step,
                    colors = colors,
                    canOpenStep = { target ->
                        target <= step ||
                            (target == 2 && uiState.amountCents > 0) ||
                            (target == 3 && uiState.amountCents > 0 && uiState.selectedCategoryId.isNotBlank() && !needsAsset)
                    },
                    onStepSelected = { step = it },
                    onClose = onDismissRequest
                )
            }
            if (step == 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(FinflowShapes.Header)
                        .background(typeColors.container)
                ) {
                    steps(typeColors)
                    AmountHeader(uiState, viewModel, typeColors)
                }
            } else {
                steps(BlockColor(Color.Transparent, FinflowTheme.colors.textPrimary))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                when (step) {
                    1 -> BlockNumpad(
                        modifier = Modifier.padding(top = 16.dp),
                        onDigit = viewModel::onDigit,
                        onDoubleZero = viewModel::onDoubleZero,
                        onComma = viewModel::onComma,
                        onPlus = viewModel::onPlus,
                        onBackspace = viewModel::onBackspace,
                        onClear = viewModel::onClear
                    )
                    2 -> CategoryStep(
                        uiState = uiState,
                        viewModel = viewModel,
                        onCreateCategory = { showCreateCategory = true },
                        onDone = { if (!viewModel.uiState.value.requiresInvestmentDestination()) step = 3 }
                    )
                    else -> DetailsStep(
                        uiState = uiState,
                        viewModel = viewModel,
                        onEditAmount = { step = 1 },
                        onEditCategory = { step = 2 },
                        onDeleted = onSaveSuccess
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            BlockButton(
                label = when (step) {
                    1 -> tr("Escolher categoria", "Choose category")
                    2 -> if (needsAsset) tr("Escolhe o destino", "Choose the destination") else tr("Continuar", "Continue")
                    else -> if (uiState.editingTransactionId != null) tr("Guardar alterações", "Save changes") else tr("Guardar movimento", "Save transaction")
                },
                onClick = { if (step < 3) step += 1 else viewModel.saveTransaction(onSaveSuccess) },
                enabled = when (step) {
                    1 -> uiState.amountCents > 0
                    2 -> !needsAsset && uiState.selectedCategoryId.isNotBlank()
                    else -> !needsAsset
                },
                colors = if (step == 1) BlockPalette.Strong else BlockPalette.Tomato,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
            )
        }
    }

    if (showCreateCategory) {
        CreateCategoryDialog(
            parentCategories = uiState.parentCategories,
            initialParentId = uiState.selectedParentCategoryId,
            onDismiss = { showCreateCategory = false },
            onSave = { name, parentId -> viewModel.createCategory(name = name, parentId = parentId, type = uiState.type) }
        )
    }
}

@Composable
private fun AddSheetSteps(
    currentStep: Int,
    colors: BlockColor,
    canOpenStep: (Int) -> Boolean,
    onStepSelected: (Int) -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(tr("Valor", "Amount"), tr("Categoria", "Category"), tr("Detalhes", "Details")).forEachIndexed { index, label ->
            val number = index + 1
            val isActive = number == currentStep
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(FinflowShapes.Chip)
                    .semantics { selected = isActive }
                    .clickable(enabled = !isActive && canOpenStep(number), role = Role.Tab) { onStepSelected(number) }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 15.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                    textDecoration = if (isActive) TextDecoration.Underline else null,
                    color = colors.content
                )
            }
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onClose) {
            Icon(Icons.Outlined.Close, contentDescription = tr("Fechar", "Close"), tint = colors.content)
        }
    }
}

@Composable
private fun AmountHeader(uiState: AddTransactionUiState, viewModel: AddTransactionViewModel, colors: BlockColor) {
    val overlay = BlockInk.copy(alpha = 0.12f)
    Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
        BlockSegmented(
            options = listOf(
                "EXPENSE" to tr("Despesa", "Expense"),
                "INCOME" to tr("Receita", "Income"),
                "TRANSFER" to tr("Transferência", "Transfer")
            ),
            selected = uiState.type,
            onSelect = viewModel::onTypeChanged,
            track = overlay,
            active = BlockPalette.Ink,
            content = colors.content
        )
        Text(
            text = if ('+' in uiState.rawAmount) uiState.rawAmount.replace("+", " + ") else "",
            fontSize = 18.sp,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
            modifier = Modifier.padding(top = 20.dp)
        )
        BigAmount("${MoneyCents.formatForInput(uiState.amountCents)} €", size = 60.sp, color = colors.content)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(500L to "+5", 1000L to "+10", 2000L to "+20", 5000L to "+50").forEach { (delta, label) ->
                BlockChip(label, modifier = Modifier.weight(1f), colors = BlockColor(overlay, colors.content)) { viewModel.addQuickAmountCents(delta) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryStep(
    uiState: AddTransactionUiState,
    viewModel: AddTransactionViewModel,
    onCreateCategory: () -> Unit,
    onDone: () -> Unit
) {
    val language = LocalAppLanguage.current
    var query by remember { mutableStateOf("") }
    val parents = uiState.parentCategories
    val amount = "${MoneyCents.formatForInput(uiState.amountCents)} €"

    Text(
        tr("$amount em quê?", "$amount on what?"),
        fontSize = 30.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        color = FinflowTheme.colors.textPrimary
    )
    BlockTextField(query, { query = it }, tr("Pesquisar categoria", "Search category"), Modifier.padding(top = 14.dp), search = true)

    if (query.isNotBlank()) {
        val parentIds = parents.map { it.id }.toSet()
        val matches = uiState.allCategories.filter {
            (it.id in parentIds || it.parentId in parentIds) && it.name.contains(query.trim(), ignoreCase = true)
        }
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (matches.isEmpty()) BlockEmpty(tr("Nenhuma categoria com esse nome.", "No category with that name."))
            matches.forEach { category ->
                BlockOptionRow(
                    label = CategoryTranslator.translateCategory(category.name, language),
                    secondary = parents.find { it.id == category.parentId }?.let { CategoryTranslator.translateCategory(it.name, language) },
                    selected = category.id == uiState.selectedCategoryId,
                    colors = BlockPalette.forCategory(category)
                ) {
                    viewModel.onParentCategorySelected(category.parentId ?: category.id)
                    viewModel.onSubcategorySelected(category.id)
                    query = ""
                    onDone()
                }
            }
        }
        return
    }

    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        parents.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pair.forEach { parent ->
                    val isSelected = parent.id == uiState.selectedParentCategoryId
                    val colors = BlockPalette.forCategory(parent)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(80.dp)
                            .then(if (isSelected) Modifier.border(3.dp, FinflowTheme.colors.textPrimary, FinflowShapes.Card).padding(5.dp) else Modifier)
                            .clip(FinflowShapes.Control)
                            .background(colors.container)
                            .semantics { selected = isSelected }
                            .clickable(role = Role.Button) {
                                viewModel.onParentCategorySelected(parent.id)
                                if (uiState.allCategories.none { it.parentId == parent.id }) onDone()
                            }
                            .padding(if (isSelected) 9.dp else 14.dp)
                    ) {
                        Text(
                            CategoryTranslator.translateCategory(parent.name, language),
                            fontSize = 16.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.content,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.content, modifier = Modifier.size(22.dp))
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }

    val parent = parents.find { it.id == uiState.selectedParentCategoryId }
    BlockSection(
        title = parent?.let { CategoryTranslator.translateCategory(it.name, language) } ?: tr("Categorias", "Categories"),
        trailing = tr("+ Nova", "+ New"),
        onTrailing = onCreateCategory,
        modifier = Modifier.padding(top = 12.dp)
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        uiState.subcategories.forEach { sub ->
            BlockChip(CategoryTranslator.translateCategory(sub.name, language), selected = sub.id == uiState.selectedCategoryId) {
                viewModel.onSubcategorySelected(sub.id)
                onDone()
            }
        }
    }

    if (uiState.requiresInvestmentDestination()) InvestmentDestination(uiState, viewModel)
}

@Composable
private fun InvestmentDestination(uiState: AddTransactionUiState, viewModel: AddTransactionViewModel) {
    val selectedId = uiState.effectiveInvestmentAssetId()
    BlockLabel(
        tr("Investimento: para onde vai?", "Investment: where does it go?"),
        Modifier.padding(top = 16.dp, bottom = 6.dp)
    )
    BlockChipRow {
        BlockChip(InvestmentTransferRules.XTB_HOLDING_CHOICE_LABEL, selected = selectedId == InvestmentTransferRules.XTB_HOLDING_ASSET_ID) {
            viewModel.onInvestmentAssetSelected(InvestmentTransferRules.XTB_HOLDING_ASSET_ID)
        }
        uiState.investmentAssets.filter { !InvestmentTransferRules.isHoldingAsset(it) }.forEach { asset ->
            BlockChip(asset.name, selected = selectedId == asset.id) { viewModel.onInvestmentAssetSelected(asset.id) }
        }
    }
}

@Composable
private fun DetailsStep(
    uiState: AddTransactionUiState,
    viewModel: AddTransactionViewModel,
    onEditAmount: () -> Unit,
    onEditCategory: () -> Unit,
    onDeleted: () -> Unit
) {
    val language = LocalAppLanguage.current
    var pickingDate by remember { mutableStateOf(false) }
    var pickingContext by remember { mutableStateOf(false) }
    var pickingMethod by remember { mutableStateOf(false) }
    var pickingRefund by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }
    val category = uiState.allCategories.find { it.id == uiState.selectedCategoryId }
    val isIncome = uiState.type == "INCOME"
    val colors = when (uiState.type) {
        "INCOME" -> BlockPalette.Mint
        "TRANSFER" -> BlockPalette.Sky
        else -> BlockPalette.forCategory(category)
    }

    Row(
        modifier = Modifier.fillMaxWidth().clip(FinflowShapes.Card).background(colors.container).padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(
                modifier = Modifier.heightIn(min = 44.dp).clickable(role = Role.Button, onClickLabel = tr("Alterar categoria", "Change category"), onClick = onEditCategory),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    category?.let { CategoryTranslator.translateCategory(it.name, language) } ?: tr("Sem categoria", "No category"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.content
                )
                Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = colors.content)
            }
            BigAmount("${MoneyCents.formatForInput(uiState.amountCents)} €", size = 34.sp, color = colors.content)
        }
        IconButton(onClick = onEditAmount) {
            Icon(Icons.Outlined.Edit, contentDescription = tr("Alterar valor", "Change amount"), tint = colors.content)
        }
    }

    BlockLabel(tr("Descrição ou loja", "Description or store"), Modifier.padding(top = 14.dp, bottom = 6.dp))
    BlockTextField(uiState.merchant, viewModel::onMerchantChanged, tr("Ex.: Café Central", "E.g. Café Central"))
    val recents = uiState.recentMerchants.filter { it != uiState.merchant }.take(6)
    if (uiState.editingTransactionId == null && recents.isNotEmpty()) {
        BlockChipRow(Modifier.padding(top = 6.dp)) {
            recents.forEach { merchant -> BlockChip(merchant) { viewModel.onMerchantChipSelected(merchant) } }
        }
    }

    BlockLabel(tr("Quando", "When"), Modifier.padding(top = 14.dp, bottom = 6.dp))
    val today = LocalDate.now().toEpochDay()
    val presets = listOf(today to tr("Hoje", "Today"), today - 1 to tr("Ontem", "Yesterday"), today - 2 to tr("Anteontem", "2 days ago"))
    val isPreset = presets.any { it.first == uiState.epochDay }
    BlockChipRow {
        presets.forEach { (day, label) -> BlockChip(label, selected = uiState.epochDay == day) { viewModel.onDateSelected(day) } }
        val other = LocalDate.ofEpochDay(uiState.epochDay)
            .format(DateTimeFormatter.ofPattern(if (language == AppLanguage.EN) "EEE, MMM d yyyy" else "EEE, d MMM yyyy", language.locale))
            .replace(".", "")
        BlockChip(if (isPreset) tr("Outra", "Other") else other, selected = !isPreset, leading = Icons.Outlined.CalendarMonth) { pickingDate = true }
    }

    Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        BlockFieldButton(tr("Onde", "Where"), contextLabel(uiState.selectedContextTag, language), Icons.Outlined.ArrowDropDown, Modifier.weight(1f)) { pickingContext = true }
        BlockFieldButton(tr("Como", "How"), paymentLabel(uiState.selectedPaymentMethod, language), Icons.Outlined.ArrowDropDown, Modifier.weight(1f)) { pickingMethod = true }
    }

    if (uiState.type == "EXPENSE" && (uiState.trips.isNotEmpty() || uiState.tripId != null)) {
        AddSheetTripChooser(
            trips = uiState.trips,
            suggested = uiState.suggestedTrips(),
            selectedTripId = uiState.tripId,
            onSelect = viewModel::onTripSelected,
            modifier = Modifier.padding(top = 14.dp)
        )
    }

    if (uiState.requiresInvestmentDestination()) InvestmentDestination(uiState, viewModel)

    BlockSwitchRow(
        title = tr("Movimento fixo", "Fixed transaction"),
        subtitle = tr("Só para a análise. Não cria nada sozinho.", "Only for analysis. It never creates anything by itself."),
        checked = uiState.isFixed,
        onCheckedChange = viewModel::onFixedToggled,
        modifier = Modifier.padding(top = 12.dp)
    )

    if (isIncome) {
        BlockSwitchRow(
            title = tr("É um reembolso", "It is a refund"),
            subtitle = tr("Abate à despesa original em vez de contar como rendimento.", "It lowers the original expense instead of counting as income."),
            checked = uiState.isRefund,
            onCheckedChange = viewModel::onRefundToggled
        )
        if (uiState.isRefund) {
            val linked = uiState.recentExpenses.find { it.id == uiState.linkedTransactionId }
            BlockFieldButton(
                label = tr("Despesa original", "Original expense"),
                value = when {
                    linked != null -> expenseLabel(linked)
                    uiState.linkedTransactionId != null -> tr("Despesa já ligada", "Expense already linked")
                    else -> tr("Escolher despesa", "Choose expense")
                },
                icon = Icons.Outlined.ArrowDropDown,
                modifier = Modifier.fillMaxWidth()
            ) { pickingRefund = true }
        }
    }

    if (uiState.editingTransactionId != null) {
        TextButton(onClick = { confirmingDelete = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Icon(Icons.Outlined.Delete, contentDescription = null, tint = FinflowTheme.colors.coral, modifier = Modifier.size(20.dp))
            Text(tr("Eliminar movimento", "Delete transaction"), color = FinflowTheme.colors.coral, fontSize = 15.sp, modifier = Modifier.padding(start = 6.dp))
        }
    }

    if (pickingDate) {
        DateDropdownDialog(
            initialEpochDay = uiState.epochDay,
            onDismiss = { pickingDate = false },
            onDateSelected = {
                viewModel.onDateSelected(it)
                pickingDate = false
            }
        )
    }
    if (pickingContext) {
        val options = DefaultSeed.CONTEXTS.map { it.tag } + uiState.customContextTags.filter { tag -> DefaultSeed.CONTEXTS.none { it.tag == tag } }.sorted()
        OptionsDialog(
            title = tr("Onde foi?", "Where was it?"),
            options = options.map { it to contextLabel(it, language) },
            selected = uiState.selectedContextTag,
            onDismiss = { pickingContext = false },
            onSelect = viewModel::onContextSelected
        )
    }
    if (pickingMethod) {
        OptionsDialog(
            title = tr("Como pagaste?", "How did you pay?"),
            options = PAYMENT_CODES.map { it to paymentLabel(it, language) },
            selected = normalizedPayment(uiState.selectedPaymentMethod),
            onDismiss = { pickingMethod = false },
            onSelect = viewModel::onPaymentMethodSelected
        )
    }
    if (pickingRefund) {
        OptionsDialog(
            title = tr("Qual foi a despesa?", "Which expense was it?"),
            options = uiState.recentExpenses.map { it.id to expenseLabel(it) },
            selected = uiState.linkedTransactionId,
            onDismiss = { pickingRefund = false },
            onSelect = viewModel::onLinkedTransactionSelected
        )
    }
    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            containerColor = FinflowTheme.colors.surface,
            title = { Text(tr("Eliminar movimento?", "Delete transaction?")) },
            text = {
                Text(
                    tr("Esta ação não pode ser anulada.", "This action cannot be undone.") +
                        if (uiState.hasLinkedRefunds) tr(" As devoluções ligadas passam a receitas normais.", " Linked refunds become regular income.") else ""
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    viewModel.deleteTransaction(onDeleted)
                }) { Text(tr("Eliminar", "Delete"), color = FinflowTheme.colors.coral) }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) { Text(tr("Cancelar", "Cancel")) }
            }
        )
    }
}

private val PAYMENT_CODES = listOf("MBWAY", "CARD", "CASH", "TRANSFER", "DIRECT_DEBIT")

private fun normalizedPayment(code: String): String = when (code.uppercase()) {
    "DINHEIRO" -> "CASH"
    "DEBITO" -> "CARD"
    "TRANSFERENCIA" -> "TRANSFER"
    "DEBITO_DIRETO" -> "DIRECT_DEBIT"
    else -> code.uppercase()
}

private fun paymentLabel(code: String, language: AppLanguage): String {
    val normalized = normalizedPayment(code)
    val label = DefaultSeed.PAYMENT_METHODS.firstOrNull { it.code == normalized }?.label ?: when (normalized) {
        "CASH" -> tr("Dinheiro", "Cash")
        "TRANSFER" -> tr("Transferência", "Transfer")
        else -> code
    }
    return CategoryTranslator.translatePayment(label, language)
}

private fun contextLabel(tag: String, language: AppLanguage): String =
    CategoryTranslator.translateContext(DefaultSeed.CONTEXTS.firstOrNull { it.tag == tag }?.label ?: tag, language)

private fun expenseLabel(expense: TransactionEntity): String =
    "${expense.merchant.ifBlank { tr("Despesa", "Expense") }}, ${MoneyCents.formatCents(expense.amountCents)}"

@Composable
private fun <T> OptionsDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T?,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FinflowTheme.colors.surface,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEach { (value, label) ->
                    BlockOptionRow(label, selected = value == selected) {
                        onSelect(value)
                        onDismiss()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Fechar", "Close")) } }
    )
}

@Composable
private fun CreateCategoryDialog(
    parentCategories: List<CategoryEntity>,
    initialParentId: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, parentId: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var parentId by remember { mutableStateOf(initialParentId) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FinflowTheme.colors.surface,
        title = { Text(if (parentId != null) tr("Nova subcategoria", "New subcategory") else tr("Nova categoria", "New category")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BlockTextField(name, { name = it }, tr("Nome, ex.: Farmácia", "Name, e.g. Pharmacy"))
                BlockLabel(tr("Pertence a", "Belongs to"))
                BlockChipRow {
                    BlockChip(tr("Principal", "Main"), selected = parentId == null) { parentId = null }
                    parentCategories.forEach { parent -> BlockChip(parent.name, selected = parentId == parent.id) { parentId = parent.id } }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(name.trim(), parentId)
                    onDismiss()
                }
            ) { Text(tr("Criar e selecionar", "Create and select")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancelar", "Cancel")) } }
    )
}
