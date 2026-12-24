package com.financas.app.ui.screens.trips

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.model.AppDesign
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.usecase.TripExpensePicker
import com.financas.app.domain.usecase.TripPickDay
import com.financas.app.domain.usecase.TripPickScope
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockChipRow
import com.financas.app.ui.components.BlockDialog
import com.financas.app.ui.components.BlockEmpty
import com.financas.app.ui.components.BlockSegmented
import com.financas.app.ui.components.BlockTextField
import com.financas.app.ui.components.BlockTreemap
import com.financas.app.ui.components.FinflowTopBar
import com.financas.app.ui.components.TreemapEntry
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowSurfaceContainerLow
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import com.financas.app.ui.theme.LocalAppDesign
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
internal fun TripExpensePickerDialog(
    trip: TripEntity,
    state: TripsUiState,
    onDismiss: () -> Unit,
    onConfirm: (Set<Long>) -> Unit
) {
    val isPrivacy = LocalPrivacyMode.current
    val language = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val initial = remember(trip.id) { state.expenses.filter { it.tripId == trip.id }.map { it.id }.toSet() }
    val scopes = remember(trip) { TripExpensePicker.scopes(trip) }
    var selected by remember(trip.id) { mutableStateOf(initial) }
    var scope by remember(trip.id) { mutableStateOf(scopes.first()) }
    var query by remember { mutableStateOf("") }
    var monthFilter by remember { mutableStateOf<Int?>(null) }
    var contextFilter by remember { mutableStateOf<String?>(null) }
    var onlySelected by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }

    val months = remember(state.expenses) { state.expenses.map { it.yearMonth }.distinct().sortedDescending() }
    val contexts = remember(state.expenses) { state.expenses.map { it.contextTag }.filter { it.isNotBlank() }.distinct().sorted() }
    val needle = query.trim()
    val days = remember(state.expenses, state.categories, scope, needle, monthFilter, contextFilter, onlySelected, if (onlySelected) selected else null) {
        val visible = state.expenses.filter { tx ->
            (if (onlySelected) tx.id in selected else TripExpensePicker.matchesScope(trip, tx.epochDay, scope)) &&
                (monthFilter == null || tx.yearMonth == monthFilter) &&
                (contextFilter == null || tx.contextTag == contextFilter) &&
                (needle.isEmpty() || tx.merchant.contains(needle, ignoreCase = true) ||
                    state.categories[tx.categoryId]?.name?.contains(needle, ignoreCase = true) == true)
        }
        TripExpensePicker.groupByDay(visible, oldestFirst = !onlySelected && scope == TripPickScope.DURING)
    }
    val visibleIds = remember(days) { days.flatMap { day -> day.expenses.map { it.id } } }
    val packed = remember(state.expenses, selected) { state.expenses.filter { it.id in selected } }
    val listState = rememberLazyListState()
    val isCompact by remember { derivedStateOf { listState.firstVisibleItemIndex > 1 } }
    val close = { if (selected != initial) confirmExit = true else onDismiss() }
    val toggle: (Collection<Long>) -> Unit = { ids ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selected = TripExpensePicker.toggle(selected, ids)
    }
    val monthLabel: (Int) -> String = { ym ->
        YearMonth.of(ym / 100, ym % 100).format(DateTimeFormatter.ofPattern("MMM yyyy", language.locale)).replace(".", "")
    }

    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(modifier = Modifier.fillMaxSize().background(FinflowBackground).imePadding()) {
            FinflowTopBar(title = tr("Fazer a mala", "Pack the bag"), onBack = close)
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TripBag(
                    trip = trip,
                    packed = packed,
                    state = state,
                    isCompact = isCompact || needle.isNotEmpty(),
                    isOpen = onlySelected,
                    onClick = { onlySelected = !onlySelected }
                )
                if (!onlySelected && scopes.size > 1) {
                    BlockSegmented(
                        options = scopes.map { it to scopeLabel(it) },
                        selected = scope,
                        onSelect = { scope = it }
                    )
                }
                BlockTextField(query, { query = it.take(60) }, tr("Descrição ou categoria", "Description or category"), search = true)
                BlockChipRow {
                    PickerMenu(
                        label = monthFilter?.let(monthLabel) ?: tr("Mês", "Month"),
                        isActive = monthFilter != null,
                        options = listOf<Pair<Int?, String>>(null to tr("Todos os meses", "All months")) + months.map { it to monthLabel(it) }
                    ) { monthFilter = it }
                    PickerMenu(
                        label = contextFilter?.let { CategoryTranslator.translateContext(it, language) } ?: tr("Contexto", "Context"),
                        isActive = contextFilter != null,
                        options = listOf<Pair<String?, String>>(null to tr("Todos os contextos", "All contexts")) +
                            contexts.map { it to CategoryTranslator.translateContext(it, language) }
                    ) { contextFilter = it }
                    if (visibleIds.isNotEmpty()) {
                        val allIn = selected.containsAll(visibleIds)
                        BlockChip(
                            if (allIn) tr("Tirar os ${visibleIds.size} visíveis", "Remove the ${visibleIds.size} shown")
                            else tr("Pôr os ${visibleIds.size} visíveis", "Add the ${visibleIds.size} shown")
                        ) { toggle(visibleIds) }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (days.isEmpty()) {
                    item {
                        BlockEmpty(
                            when {
                                onlySelected -> tr("A mala está vazia.", "The bag is empty.")
                                scope == TripPickScope.ALL -> tr("Nenhum gasto encontrado.", "No expenses found.")
                                else -> tr("Nenhum gasto nestas datas. Vê em \"Tudo\".", "No expenses on these dates. Look under \"All\".")
                            }
                        )
                    }
                }
                days.forEach { day ->
                    item(key = "day-${day.epochDay}") {
                        PickerDayHeader(day, isPacked = day.expenses.all { it.id in selected }, isPrivacy = isPrivacy) {
                            toggle(day.expenses.map { it.id })
                        }
                    }
                    items(day.expenses, key = { it.id }) { tx ->
                        PickerRow(
                            tx = tx,
                            category = state.categories[tx.categoryId],
                            otherTrip = tx.tripId?.takeIf { it != trip.id }?.let { state.tripNames[it] },
                            isPacked = tx.id in selected,
                            isPrivacy = isPrivacy
                        ) { toggle(listOf(tx.id)) }
                    }
                }
            }

            BlockButton(
                when {
                    selected == initial -> tr("Sem alterações", "No changes")
                    selected.size == 1 -> tr("Guardar 1 gasto", "Save 1 expense")
                    else -> tr("Guardar ${selected.size} gastos", "Save ${selected.size} expenses")
                },
                onClick = { onConfirm(selected) },
                enabled = selected != initial,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
            )
        }

        if (confirmExit) {
            BlockDialog(
                title = tr("Sair sem guardar?", "Leave without saving?"),
                subtitle = tr("O que mudaste na mala perde-se.", "Your changes to the bag will be lost."),
                onDismiss = { confirmExit = false },
                dismissLabel = tr("Ficar", "Stay"),
                confirmLabel = tr("Sair", "Leave"),
                onConfirm = onDismiss
            )
        }
    }
}

@Composable
private fun scopeLabel(scope: TripPickScope): String = when (scope) {
    TripPickScope.DURING -> tr("Na viagem", "During")
    TripPickScope.BEFORE -> tr("Antes", "Before")
    TripPickScope.AFTER -> tr("Depois", "After")
    TripPickScope.ALL -> tr("Tudo", "All")
}

@Composable
private fun TripBag(
    trip: TripEntity,
    packed: List<TransactionEntity>,
    state: TripsUiState,
    isCompact: Boolean,
    isOpen: Boolean,
    onClick: () -> Unit
) {
    val isPrivacy = LocalPrivacyMode.current
    val language = LocalAppLanguage.current
    val total = packed.sumOf { it.amountCents }
    val fillHeight by animateDpAsState(if (isCompact) 0.dp else 132.dp, label = "bagHeight")
    val shell = BlockPalette.Strong
    val entries = packed
        .groupBy { tx -> state.categories[tx.categoryId].let { it?.parentId ?: it?.id } ?: tx.categoryId }
        .map { (rootId, items) ->
            val root = state.categories[rootId]
            TreemapEntry(
                rootId,
                root?.let { CategoryTranslator.translateCategory(it.name, language) } ?: tr("Sem categoria", "No category"),
                items.sumOf { it.amountCents },
                BlockPalette.forCategory(root)
            )
        }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(width = 76.dp, height = 14.dp)
                .border(5.dp, shell.container, if (LocalAppDesign.current == AppDesign.STATEMENT) RectangleShape else RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(FinflowShapes.Card)
                .background(shell.container)
                .clickable(
                    role = Role.Button,
                    onClickLabel = if (isOpen) tr("Voltar aos gastos", "Back to expenses") else tr("Ver o que está na mala", "See what is in the bag"),
                    onClick = onClick
                )
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${trip.emoji} ${trip.name}".trim(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = shell.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        when {
                            isOpen -> tr("Toca para voltar aos gastos", "Tap to go back to expenses")
                            packed.size == 1 -> tr("1 gasto na mala", "1 expense in the bag")
                            else -> tr("${packed.size} gastos na mala", "${packed.size} expenses in the bag")
                        },
                        fontSize = 13.sp,
                        color = shell.content
                    )
                }
                BigAmount(MoneyCents.formatCents(total, isPrivacy), size = 26.sp, color = shell.content)
            }
            Box(Modifier.fillMaxWidth().height(fillHeight).clipToBounds()) {
                Box(Modifier.fillMaxWidth().requiredHeight(132.dp).padding(top = 10.dp)) {
                    if (entries.isEmpty()) {
                        Box(
                            Modifier.fillMaxSize().clip(FinflowShapes.Control).background(shell.content.copy(alpha = 0.12f)).padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                tr("Toca nos gastos para os pôr na mala", "Tap expenses to put them in the bag"),
                                fontSize = 15.sp,
                                color = shell.content
                            )
                        }
                    } else {
                        BlockTreemap(entries, formatValue = { MoneyCents.formatWhole(it, isPrivacy) }, height = 122.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> PickerMenu(label: String, isActive: Boolean, options: List<Pair<T, String>>, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        BlockChip(label, selected = isActive, leading = Icons.Outlined.ArrowDropDown) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.heightIn(max = 340.dp)) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text, fontSize = 16.sp, color = FinflowTextPrimary) },
                    onClick = {
                        open = false
                        onSelect(value)
                    }
                )
            }
        }
    }
}

@Composable
private fun PickerDayHeader(day: TripPickDay, isPacked: Boolean, isPrivacy: Boolean, onToggleDay: () -> Unit) {
    val language = LocalAppLanguage.current
    val pattern = if (language == AppLanguage.EN) "EEE, MMM d yyyy" else "EEE, d MMM yyyy"
    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                LocalDate.ofEpochDay(day.epochDay).format(DateTimeFormatter.ofPattern(pattern, language.locale)).replace(".", "")
                    .replaceFirstChar { it.titlecase(language.locale) },
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = FinflowTextPrimary
            )
            Text(MoneyCents.formatCents(day.totalCents, isPrivacy), fontSize = 13.sp, color = FinflowTextSecondary)
        }
        if (day.expenses.size > 1) {
            BlockChip(if (isPacked) tr("Tirar o dia", "Remove day") else tr("Pôr o dia todo", "Add whole day"), onClick = onToggleDay)
        }
    }
}

@Composable
private fun PickerRow(
    tx: TransactionEntity,
    category: CategoryEntity?,
    otherTrip: String?,
    isPacked: Boolean,
    isPrivacy: Boolean,
    onToggle: () -> Unit
) {
    val language = LocalAppLanguage.current
    val colors = BlockPalette.forCategory(category)
    val container by animateColorAsState(if (isPacked) colors.container else FinflowSurfaceContainerLow, label = "rowColor")
    val content = if (isPacked) colors.content else FinflowTextPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(FinflowShapes.Control)
            .background(container)
            .toggleable(value = isPacked, role = Role.Checkbox) { onToggle() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(tx.merchant.ifBlank { category?.name ?: "—" }, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    otherTrip == null -> category?.let { CategoryTranslator.translateCategory(it.name, language) } ?: tr("Sem categoria", "No category")
                    isPacked -> tr("Passa de $otherTrip para esta viagem", "Moves from $otherTrip to this trip")
                    else -> tr("Já está em $otherTrip", "Already in $otherTrip")
                },
                fontSize = 13.sp,
                fontWeight = if (otherTrip != null) FontWeight.SemiBold else FontWeight.Normal,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(MoneyCents.formatCents(tx.amountCents, isPrivacy), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = content)
        Icon(
            if (isPacked) Icons.Outlined.Check else Icons.Outlined.Add,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(24.dp)
        )
    }
}
