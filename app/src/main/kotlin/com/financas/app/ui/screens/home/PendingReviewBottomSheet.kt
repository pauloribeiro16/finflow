package com.financas.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.InvestmentAssetEntity
import com.financas.app.data.entity.PendingTransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.data.seed.DefaultSeed
import com.financas.app.domain.usecase.InvestmentTransferRules
import com.financas.app.domain.usecase.TripSummaryCalculator
import com.financas.app.domain.model.MoneyCents
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockChipRow
import com.financas.app.ui.components.BlockEmpty
import com.financas.app.ui.components.BlockLabel
import com.financas.app.ui.components.BlockOptionRow
import com.financas.app.ui.components.BlockTextField
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.screens.addsheet.AddSheetTripChooser
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockInk
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.DarkSurface
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTheme
import com.financas.app.ui.theme.TextMuted
import com.financas.app.ui.theme.TextPrimary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val tripSuggester = TripSummaryCalculator()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingReviewBottomSheet(
    sheetState: SheetState,
    pendingList: List<PendingTransactionEntity>,
    categories: Map<String, CategoryEntity>,
    onDismiss: () -> Unit,
    suggestions: Map<Long, List<String>> = emptyMap(),
    trips: List<TripEntity> = emptyList(),
    investmentAssets: List<InvestmentAssetEntity> = emptyList(),
    onConfirmInvestment: (PendingTransactionEntity, String, String) -> Unit = { _, _, _ -> },
    onConfirm: (PendingTransactionEntity, String, String, String?) -> Unit,
    onEditFull: (PendingTransactionEntity) -> Unit,
    onDiscard: (Long) -> Unit,
    onConfirmAll: () -> Unit,
    onUpdatePending: (PendingTransactionEntity) -> Unit = {}
) {
    var index by remember { mutableIntStateOf(0) }
    var pickingCategory by remember { mutableStateOf(false) }
    var pickingContext by remember { mutableStateOf(false) }
    var selectedCategories by remember { mutableStateOf(mapOf<Long, String>()) }
    var selectedContexts by remember { mutableStateOf(mapOf<Long, String>()) }
    var selectedAssets by remember { mutableStateOf(mapOf<Long, String>()) }
    var selectedTrips by remember { mutableStateOf(mapOf<Long, String?>()) }
    var frozenSuggestions by remember { mutableStateOf(mapOf<Long, List<String>>()) }

    val current = pendingList.getOrNull(index.coerceIn(0, (pendingList.size - 1).coerceAtLeast(0)))
    val position = if (current == null) 0 else pendingList.indexOf(current)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FinflowTheme.colors.background,
        shape = FinflowShapes.Sheet,
        dragHandle = null
    ) {
        if (current == null) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                PendingHeaderRow(tr("Por rever", "To review"), FinflowTheme.colors.textPrimary, onDismiss)
                BlockEmpty(tr("Não tens movimentos por rever.", "You have nothing to review."))
                Spacer(Modifier.height(16.dp))
            }
        } else {
            val itemSuggestions = frozenSuggestions[current.id] ?: suggestions[current.id]
            if (itemSuggestions != null && current.id !in frozenSuggestions) {
                SideEffect { frozenSuggestions = frozenSuggestions + (current.id to itemSuggestions) }
            }
            PendingItemContent(
                item = current,
                position = position,
                count = pendingList.size,
                categories = categories,
                suggestions = itemSuggestions ?: listOf(current.suggestedCategoryId),
                categoryId = selectedCategories[current.id] ?: current.suggestedCategoryId,
                contextTag = selectedContexts[current.id] ?: current.suggestedContextTag,
                trips = trips,
                tripId = selectedTrips[current.id],
                investmentAssets = investmentAssets,
                chosenAssetOverride = selectedAssets[current.id],
                onPrevious = { index = (position - 1).coerceAtLeast(0) },
                onNext = { index = (position + 1).coerceAtMost(pendingList.size - 1) },
                onClose = onDismiss,
                onSelectCategory = { id ->
                    selectedCategories = selectedCategories + (current.id to id)
                    onUpdatePending(current.copy(suggestedCategoryId = id))
                },
                onOtherCategory = { pickingCategory = true },
                onPickContext = { pickingContext = true },
                onSelectTrip = { selectedTrips = selectedTrips + (current.id to it) },
                onSelectAsset = { selectedAssets = selectedAssets + (current.id to it) },
                onConfirm = { categoryId, contextTag, assetId ->
                    if (assetId != null) {
                        onConfirmInvestment(current, assetId, categoryId)
                    } else {
                        onConfirm(current, categoryId, contextTag, selectedTrips[current.id])
                    }
                },
                onEdit = { categoryId, contextTag ->
                    onEditFull(current.copy(suggestedCategoryId = categoryId, suggestedContextTag = contextTag))
                },
                onDiscard = { onDiscard(current.id) },
                onConfirmAll = onConfirmAll
            )
        }
    }

    if (pickingCategory && current != null) {
        CategoryPickerDialog(
            currentCategoryId = selectedCategories[current.id] ?: current.suggestedCategoryId,
            type = current.suggestedType,
            categories = categories,
            onSelectCategory = { chosenId ->
                selectedCategories = selectedCategories + (current.id to chosenId)
                onUpdatePending(current.copy(suggestedCategoryId = chosenId))
                pickingCategory = false
            },
            onDismiss = { pickingCategory = false }
        )
    }

    if (pickingContext && current != null) {
        val currentTag = selectedContexts[current.id] ?: current.suggestedContextTag
        val language = LocalAppLanguage.current
        AlertDialog(
            onDismissRequest = { pickingContext = false },
            title = { Text(tr("Onde foi?", "Where was it?")) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DefaultSeed.CONTEXTS.forEach { ctx ->
                        BlockOptionRow(CategoryTranslator.translateContext(ctx.label, language), selected = ctx.tag == currentTag) {
                            selectedContexts = selectedContexts + (current.id to ctx.tag)
                            onUpdatePending(current.copy(suggestedContextTag = ctx.tag))
                            pickingContext = false
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickingContext = false }) { Text(tr("Cancelar", "Cancel")) } },
            containerColor = FinflowTheme.colors.surface
        )
    }
}

@Composable
private fun PendingHeaderRow(title: String, color: Color, onClose: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = color, modifier = Modifier.weight(1f))
        IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, contentDescription = tr("Fechar", "Close"), tint = color) }
    }
}

@Composable
private fun PendingItemContent(
    item: PendingTransactionEntity,
    position: Int,
    count: Int,
    categories: Map<String, CategoryEntity>,
    suggestions: List<String>,
    categoryId: String,
    contextTag: String,
    trips: List<TripEntity>,
    tripId: String?,
    investmentAssets: List<InvestmentAssetEntity>,
    chosenAssetOverride: String?,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onOtherCategory: () -> Unit,
    onPickContext: () -> Unit,
    onSelectTrip: (String?) -> Unit,
    onSelectAsset: (String) -> Unit,
    onConfirm: (categoryId: String, contextTag: String, assetId: String?) -> Unit,
    onEdit: (categoryId: String, contextTag: String) -> Unit,
    onDiscard: () -> Unit,
    onConfirmAll: () -> Unit
) {
    val isPrivacy = LocalPrivacyMode.current
    val language = LocalAppLanguage.current
    val isIncome = item.suggestedType.equals("INCOME", ignoreCase = true)
    val header = if (isIncome) BlockPalette.Mint else BlockPalette.Sun
    val dateLabel = LocalDate.ofEpochDay(item.detectedEpochDay)
        .format(DateTimeFormatter.ofPattern(if (language == AppLanguage.EN) "EEE, MMM d" else "EEE, d MMM", language.locale))
        .replace(".", "")
    val category = categories[categoryId]
    val isInvestment = InvestmentTransferRules.isInvestmentTransfer(item.rawMerchant, categoryId, category?.name)
    val monthlyAssetId = if (isInvestment) {
        InvestmentTransferRules.matchMonthlyAsset(item.amountCents, InvestmentTransferRules.detectPlatform(item.rawMerchant), investmentAssets)
    } else null
    val chosenAssetId = if (isInvestment) chosenAssetOverride ?: monthlyAssetId else null

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(FinflowShapes.Header)
                .background(header.container)
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 16.dp)
        ) {
            PendingHeaderRow(tr("Por rever, ${position + 1} de $count", "To review, ${position + 1} of $count"), header.content, onClose)
            Text("${item.sourceApp}, $dateLabel", fontSize = 15.sp, color = header.content, modifier = Modifier.padding(top = 6.dp))
            BigAmount((if (isIncome && !isPrivacy) "+" else "") + MoneyCents.formatCents(item.amountCents, isPrivacy), size = 52.sp, color = header.content)
            Text(item.rawMerchant, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = header.content, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (item.notes.isNotBlank()) {
                Text(item.notes, fontSize = 14.sp, lineHeight = 19.sp, color = header.content, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
            if (count > 1) {
                val overlay = BlockColor(BlockInk.copy(alpha = 0.12f), header.content)
                Row(modifier = Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (position > 0) BlockChip(tr("Anterior", "Previous"), colors = overlay, onClick = onPrevious)
                    if (position < count - 1) BlockChip(tr("Seguinte", "Next"), colors = overlay, onClick = onNext)
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BlockLabel(tr("Categoria", "Category"), hint = tr("Nada é gravado sem confirmares", "Nothing is saved until you confirm"))
            val shown = (if (categoryId in suggestions) suggestions else listOf(categoryId) + suggestions.take(2)).filter { categories.containsKey(it) }
            shown.forEach { id ->
                val option = categories.getValue(id)
                BlockOptionRow(
                    label = CategoryTranslator.translateCategory(option.name, language),
                    secondary = option.parentId?.let { categories[it] }?.let { CategoryTranslator.translateCategory(it.name, language) },
                    selected = id == categoryId,
                    colors = BlockPalette.forCategory(option)
                ) { onSelectCategory(id) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BlockChip(tr("Outra", "Other"), onClick = onOtherCategory)
                val contextName = CategoryTranslator.translateContext(DefaultSeed.CONTEXTS.firstOrNull { it.tag == contextTag }?.label ?: contextTag, language)
                BlockChip(tr("Onde: $contextName", "Where: $contextName"), onClick = onPickContext)
            }

            if (isInvestment) {
                BlockLabel(tr("Investimento: para onde foi?", "Investment: where did it go?"), Modifier.padding(top = 8.dp))
                if (monthlyAssetId != null && chosenAssetOverride == null) {
                    Text(tr("Sugerido pelo reforço mensal que definiste. Podes mudar.", "Suggested from the monthly top-up you set. You can change it."), fontSize = 13.sp, color = FinflowTheme.colors.textSecondary)
                }
                BlockChipRow {
                    BlockChip(InvestmentTransferRules.XTB_HOLDING_CHOICE_LABEL, selected = chosenAssetId == InvestmentTransferRules.XTB_HOLDING_ASSET_ID) {
                        onSelectAsset(InvestmentTransferRules.XTB_HOLDING_ASSET_ID)
                    }
                    investmentAssets.filter { !InvestmentTransferRules.isHoldingAsset(it) }.forEach { asset ->
                        BlockChip(asset.name, selected = chosenAssetId == asset.id) { onSelectAsset(asset.id) }
                    }
                }
            } else if (!isIncome) {
                val suggestedTrips = tripSuggester.suggestTripsForDay(item.detectedEpochDay, trips)
                if (suggestedTrips.isNotEmpty() || tripId != null) {
                    AddSheetTripChooser(
                        trips = trips,
                        suggested = suggestedTrips,
                        selectedTripId = tripId,
                        onSelect = onSelectTrip,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BlockButton(
                label = if (isInvestment && chosenAssetId == null) tr("Escolhe o ativo", "Choose the asset") else tr("Confirmar", "Confirm"),
                onClick = { onConfirm(categoryId, contextTag, chosenAssetId) },
                enabled = !isInvestment || chosenAssetId != null,
                modifier = Modifier.weight(1.8f)
            )
            BlockButton(tr("Editar", "Edit"), { onEdit(categoryId, contextTag) }, Modifier.weight(1.1f), BlockPalette.Neutral, fontSize = 15.sp)
            BlockButton(tr("Descartar", "Discard"), onDiscard, Modifier.weight(1.4f), BlockPalette.Neutral, fontSize = 15.sp)
        }
        if (count > 1) {
            TextButton(onClick = onConfirmAll, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(tr("Confirmar todos ($count)", "Confirm all ($count)"), fontSize = 15.sp, color = FinflowTheme.colors.textPrimary)
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun CategoryPickerDialog(
    currentCategoryId: String,
    type: String,
    categories: Map<String, CategoryEntity>,
    onSelectCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val language = LocalAppLanguage.current
    var openParentId by remember { mutableStateOf<String?>(null) }

    val relevant = remember(categories, type) { categories.values.filter { it.type.equals(type, ignoreCase = true) } }
    val parents = remember(relevant) { relevant.filter { it.parentId == null }.sortedBy { it.sortOrder } }
    val subsByParent = remember(relevant) { relevant.filter { it.parentId != null }.groupBy { it.parentId!! } }
    val openParent = parents.firstOrNull { it.id == openParentId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (openParent != null && query.isBlank()) {
                    IconButton(onClick = { openParentId = null }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Voltar", "Back"), tint = TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    openParent?.takeIf { query.isBlank() }?.name ?: tr("Escolher categoria", "Choose category"),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BlockTextField(query, { query = it }, tr("Pesquisar categoria", "Search category"), search = true)

                val rows: List<Triple<CategoryEntity, String?, Boolean>> = when {
                    query.isNotBlank() -> {
                        val q = query.trim().lowercase(Locale.ROOT)
                        relevant.filter { it.name.lowercase(Locale.ROOT).contains(q) }
                            .sortedBy { it.name }
                            .map { cat -> Triple(cat, cat.parentId?.let { categories[it]?.name }, false) }
                    }
                    openParent != null -> listOf(Triple(openParent, tr("Geral", "General"), false)) +
                        (subsByParent[openParent.id].orEmpty().sortedBy { it.sortOrder }.map { Triple(it, null, false) })
                    else -> parents.map { parent ->
                        val count = subsByParent[parent.id]?.size ?: 0
                        Triple(parent, if (count > 0) tr("$count subcategorias", "$count subcategories") else null, count > 0)
                    }
                }

                if (rows.isEmpty()) {
                    Text(tr("Nenhuma categoria encontrada", "No category found"), color = TextMuted, fontSize = 13.sp)
                }
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(rows, key = { it.first.id }) { (cat, secondary, opensGroup) ->
                        BlockOptionRow(
                            label = CategoryTranslator.translateCategory(cat.name, language),
                            secondary = secondary,
                            selected = cat.id == currentCategoryId,
                            colors = BlockPalette.forCategory(cat)
                        ) {
                            if (opensGroup) openParentId = cat.id else onSelectCategory(cat.id)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancelar", "Cancel")) }
        },
        containerColor = DarkSurface
    )
}
