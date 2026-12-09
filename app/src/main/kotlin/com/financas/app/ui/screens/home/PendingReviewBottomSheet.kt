package com.financas.app.ui.screens.home

import com.financas.app.ui.theme.FinflowShapes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.usecase.InvestmentTransferRules
import com.financas.app.domain.usecase.TripSummaryCalculator
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.screens.addsheet.AddSheetTripChooser
import com.financas.app.ui.theme.AccentBlue
import com.financas.app.ui.theme.AccentCoral
import com.financas.app.ui.theme.AccentEmerald
import com.financas.app.ui.theme.DarkBorder
import com.financas.app.ui.theme.DarkSurface
import com.financas.app.ui.theme.DarkSurfaceHighlight
import com.financas.app.ui.theme.DarkSurfaceVariant
import com.financas.app.ui.theme.TextMuted
import com.financas.app.ui.theme.TextPrimary
import com.financas.app.ui.theme.TextSecondary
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
        containerColor = DarkSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(DarkBorder)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tr("Pendentes", "Pending"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        text = if (pendingList.isEmpty()) tr("Nada por rever", "Nothing to review") else tr("${position + 1} de ${pendingList.size}", "${position + 1} of ${pendingList.size}"),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                if (pendingList.size > 1) {
                    TextButton(onClick = onConfirmAll) {
                        Icon(Icons.Outlined.DoneAll, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("Confirmar todos", "Confirm all"), fontSize = 12.sp, color = AccentEmerald, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (current == null) {
                Text(
                    text = tr("Não tens movimentos pendentes para rever.", "You have no pending transactions to review."),
                    fontSize = 14.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 32.dp)
                )
            } else {
                val itemSuggestions = frozenSuggestions[current.id] ?: suggestions[current.id]
                if (itemSuggestions != null && current.id !in frozenSuggestions) {
                    SideEffect { frozenSuggestions = frozenSuggestions + (current.id to itemSuggestions) }
                }
                PendingItemCard(
                    item = current,
                    categories = categories,
                    suggestions = itemSuggestions ?: listOf(current.suggestedCategoryId),
                    categoryId = selectedCategories[current.id] ?: current.suggestedCategoryId,
                    contextTag = selectedContexts[current.id] ?: current.suggestedContextTag,
                    trips = trips,
                    tripId = selectedTrips[current.id],
                    investmentAssets = investmentAssets,
                    chosenAssetOverride = selectedAssets[current.id],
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
                    onDiscard = { onDiscard(current.id) }
                )

                if (pendingList.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { index = (position - 1).coerceAtLeast(0) }, enabled = position > 0) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null)
                            Text(tr("Anterior", "Previous"))
                        }
                        TextButton(onClick = { index = (position + 1).coerceAtMost(pendingList.size - 1) }, enabled = position < pendingList.size - 1) {
                            Text(tr("Seguinte", "Next"))
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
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
        AlertDialog(
            onDismissRequest = { pickingContext = false },
            title = { Text(tr("Escolher contexto", "Choose context"), color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DefaultSeed.CONTEXTS.forEach { ctx ->
                        OptionRow(label = ctx.label, isSelected = ctx.tag == currentTag) {
                            selectedContexts = selectedContexts + (current.id to ctx.tag)
                            onUpdatePending(current.copy(suggestedContextTag = ctx.tag))
                            pickingContext = false
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingContext = false }) { Text(tr("Cancelar", "Cancel"), color = AccentBlue) }
            },
            containerColor = DarkSurface,
            shape = FinflowShapes.Card
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PendingItemCard(
    item: PendingTransactionEntity,
    categories: Map<String, CategoryEntity>,
    suggestions: List<String>,
    categoryId: String,
    contextTag: String,
    trips: List<TripEntity>,
    tripId: String?,
    investmentAssets: List<InvestmentAssetEntity>,
    chosenAssetOverride: String?,
    onSelectCategory: (String) -> Unit,
    onOtherCategory: () -> Unit,
    onPickContext: () -> Unit,
    onSelectTrip: (String?) -> Unit,
    onSelectAsset: (String) -> Unit,
    onConfirm: (categoryId: String, contextTag: String, assetId: String?) -> Unit,
    onEdit: (categoryId: String, contextTag: String) -> Unit,
    onDiscard: () -> Unit
) {
    val isPrivacy = LocalPrivacyMode.current
    val isIncome = item.suggestedType.equals("INCOME", ignoreCase = true)
    val language = LocalAppLanguage.current
    val locale = if (language == AppLanguage.EN) Locale.ENGLISH else Locale.forLanguageTag("pt-PT")
    val dateLabel = LocalDate.ofEpochDay(item.detectedEpochDay)
        .format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))
        .replace(".", "")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FinflowShapes.Card)
            .background(DarkSurfaceVariant)
            .border(1.dp, DarkBorder, FinflowShapes.Card)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.rawMerchant, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("$dateLabel · ${item.sourceApp}", fontSize = 12.sp, color = TextSecondary)
            }
            Text(
                text = if (isPrivacy) MoneyCents.MASKED_STRING else "${if (isIncome) "+" else "-"} ${MoneyCents.formatCents(item.amountCents, false)}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (isIncome) AccentEmerald else AccentCoral
            )
        }
        if (item.notes.isNotBlank()) {
            Text(item.notes, fontSize = 12.sp, color = TextSecondary, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }

        Text(tr("Categoria", "Category"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        val shown = (if (categoryId in suggestions) suggestions else listOf(categoryId) + suggestions.take(2))
            .filter { categories.containsKey(it) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            shown.forEach { id ->
                val cat = categories.getValue(id)
                val parent = cat.parentId?.let { categories[it] }
                CategoryChip(name = cat.name, parentName = parent?.name, isSelected = id == categoryId) { onSelectCategory(id) }
            }
            CategoryChip(name = tr("Outra…", "Other…"), parentName = null, isSelected = false, onClick = onOtherCategory)
        }

        Row(
            modifier = Modifier
                .clip(FinflowShapes.Control)
                .clickable(onClick = onPickContext)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
            Text(tr("Contexto:", "Context:"), fontSize = 12.sp, color = TextSecondary)
            Text(
                DefaultSeed.CONTEXTS.firstOrNull { it.tag == contextTag }?.label ?: contextTag,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = AccentBlue
            )
        }

        val category = categories[categoryId]
        val isInvestment = InvestmentTransferRules.isInvestmentTransfer(item.rawMerchant, categoryId, category?.name)
        val monthlyAssetId = if (isInvestment) {
            InvestmentTransferRules.matchMonthlyAsset(item.amountCents, InvestmentTransferRules.detectPlatform(item.rawMerchant), investmentAssets)
        } else {
            null
        }
        val chosenAssetId = if (isInvestment) chosenAssetOverride ?: monthlyAssetId else null

        if (isInvestment) {
            Text(
                text = if (monthlyAssetId != null && chosenAssetOverride == null) {
                    tr("Investimento — sugerido pelo reforço mensal definido (podes mudar)", "Investment — suggested from the monthly top-up you set (you can change it)")
                } else {
                    tr("Investimento — escolhe para onde foi (ou 'Decidir depois' para alocar na Carteira)", "Investment — choose where it went (or 'Decide later' to allocate in the Portfolio)")
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary
            )
            val options = buildList {
                add(InvestmentTransferRules.XTB_HOLDING_ASSET_ID to InvestmentTransferRules.XTB_HOLDING_CHOICE_LABEL)
                investmentAssets.filter { !InvestmentTransferRules.isHoldingAsset(it) }.forEach { add(it.id to it.name) }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (assetId, assetName) ->
                    CategoryChip(name = assetName, parentName = null, isSelected = chosenAssetId == assetId) { onSelectAsset(assetId) }
                }
            }
        } else if (!isIncome) {
            val suggestedTrips = tripSuggester.suggestTripsForDay(item.detectedEpochDay, trips)
            if (suggestedTrips.isNotEmpty() || tripId != null) {
                AddSheetTripChooser(
                    trips = trips,
                    suggested = suggestedTrips,
                    selectedTripId = tripId,
                    onSelect = onSelectTrip
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onConfirm(categoryId, contextTag, chosenAssetId) },
                enabled = !isInvestment || chosenAssetId != null,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                shape = FinflowShapes.Control
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    if (isInvestment && chosenAssetId == null) tr("Escolhe o ativo", "Choose the asset") else tr("Confirmar", "Confirm"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = { onEdit(categoryId, contextTag) },
                modifier = Modifier.size(40.dp).clip(CircleShape).background(DarkSurfaceHighlight)
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = tr("Editar", "Edit"), tint = TextSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onDiscard,
                modifier = Modifier.size(40.dp).clip(CircleShape).background(AccentCoral.copy(alpha = 0.15f))
            ) {
                Icon(Icons.Outlined.Close, contentDescription = tr("Descartar", "Discard"), tint = AccentCoral, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CategoryChip(name: String, parentName: String?, isSelected: Boolean, onClick: () -> Unit) {
    val shape = FinflowShapes.Control
    Column(
        modifier = Modifier
            .clip(shape)
            .background(if (isSelected) AccentBlue.copy(alpha = 0.22f) else Color.Transparent)
            .border(1.dp, if (isSelected) AccentBlue else DarkBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(name, fontSize = 13.sp, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium, color = TextPrimary, maxLines = 1)
        if (parentName != null) {
            Text(parentName, fontSize = 10.sp, color = TextMuted, maxLines = 1)
        }
    }
}

@Composable
private fun OptionRow(label: String, isSelected: Boolean, secondary: String? = null, color: Color? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FinflowShapes.Control)
            .background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else DarkSurfaceHighlight)
            .border(1.dp, if (isSelected) AccentBlue else DarkBorder, FinflowShapes.Control)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (color != null) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = if (isSelected) AccentBlue else TextPrimary, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp)
            if (secondary != null) Text(secondary, color = TextMuted, fontSize = 11.sp)
        }
        if (isSelected) {
            Icon(Icons.Outlined.Check, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
        }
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
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(tr("Pesquisar categoria…", "Search category…"), color = TextMuted, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = DarkBorder,
                        focusedContainerColor = DarkSurfaceHighlight,
                        unfocusedContainerColor = DarkSurfaceHighlight,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = AccentBlue
                    ),
                    shape = FinflowShapes.Control,
                    modifier = Modifier.fillMaxWidth()
                )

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
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(rows, key = { it.first.id }) { (cat, secondary, opensGroup) ->
                        OptionRow(
                            label = cat.name,
                            secondary = secondary,
                            isSelected = cat.id == currentCategoryId,
                            color = runCatching { Color(cat.colorHex) }.getOrNull()
                        ) {
                            if (opensGroup) openParentId = cat.id else onSelectCategory(cat.id)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancelar", "Cancel"), color = AccentBlue) }
        },
        containerColor = DarkSurface,
        shape = FinflowShapes.Card
    )
}
