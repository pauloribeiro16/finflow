package com.financas.app.ui.screens.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.model.TripDayGroup
import com.financas.app.domain.model.TripDayTotal
import com.financas.app.domain.model.TripPhase
import com.financas.app.domain.usecase.TripSummaryCalculator
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockBar
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockCard
import com.financas.app.ui.components.BlockConfirmDelete
import com.financas.app.ui.components.BlockEmpty
import com.financas.app.ui.components.BlockMarker
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.components.BlockTile
import com.financas.app.ui.components.BlockTreemap
import com.financas.app.ui.components.FinflowTopBar
import com.financas.app.ui.components.TreemapEntry
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowSurfaceContainerLow
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary

@Composable
internal fun TripDetailDialog(
    item: TripWithSummary,
    state: TripsUiState,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onApplySelection: (Set<Long>) -> Unit,
    onRemoveExpense: (Long) -> Unit,
    onShare: () -> Unit,
    onNewExpense: () -> Unit
) {
    val s = item.summary
    val colors = BlockPalette.byIndex(state.trips.indexOfFirst { it.trip.id == item.trip.id }.coerceAtLeast(0))
    var selectedLeaf by remember(item.trip.id) { mutableStateOf<String?>(null) }
    var showAllLeaves by remember(item.trip.id) { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var selectedDay by remember(item.trip.id) { mutableStateOf<Long?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(modifier = Modifier.fillMaxSize().background(FinflowBackground)) {
            FinflowTopBar(title = null, onBack = onDismiss) {
                if (s.expenseCount > 0) {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Outlined.Share, contentDescription = tr("Partilhar resumo", "Share summary"), tint = FinflowTextPrimary)
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = tr("Editar viagem", "Edit trip"), tint = FinflowTextPrimary)
                }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Outlined.Delete, contentDescription = tr("Apagar viagem", "Delete trip"), tint = FinflowTextPrimary)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item { TripTotalBlock(item, colors) }
                item { TripPhaseTiles(item) }

                if (s.expenseCount == 0) {
                    item {
                        BlockEmpty(tr("Esta viagem ainda não tem gastos. Toca em \"Fazer a mala\" para juntar os que já registaste, ou em \"Novo gasto\" para registar um.", "This trip has no expenses yet. Tap \"Pack the bag\" to add ones you already recorded, or \"New expense\" to record one."))
                    }
                }

                if (s.byLeafCategory.isNotEmpty()) {
                    item {
                        TripCategories(
                            item = item,
                            state = state,
                            selectedLeaf = selectedLeaf,
                            showAll = showAllLeaves,
                            onSelect = { id -> selectedLeaf = if (selectedLeaf == id) null else id },
                            onToggleAll = { showAllLeaves = !showAllLeaves }
                        )
                    }
                }

                if (s.daily.size >= 2) {
                    item {
                        TripDays(item, state, colors, selectedDay) { selectedDay = if (selectedDay == it) null else it }
                    }
                }

                if (s.dayGroups.isNotEmpty()) {
                    item {
                        BlockSection(tr("Todos os gastos", "All expenses"), Modifier.padding(top = 18.dp), trailing = s.expenseCount.toString())
                    }
                    s.dayGroups.forEach { group ->
                        item(key = "day-${group.epochDay}") { DayHeader(group) }
                        items(group.expenses, key = { it.id }) { tx ->
                            ExpenseLine(tx, state, onRemove = { onRemoveExpense(tx.id) })
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BlockButton(tr("Novo gasto", "New expense"), onNewExpense, Modifier.weight(1f), BlockPalette.Neutral, leading = Icons.Outlined.Add)
                BlockButton(tr("Fazer a mala", "Pack the bag"), { showPicker = true }, Modifier.weight(1f), BlockPalette.Strong, leading = Icons.Outlined.Luggage)
            }
        }

        if (showPicker) {
            TripExpensePickerDialog(
                trip = item.trip,
                state = state,
                onDismiss = { showPicker = false },
                onConfirm = { ids ->
                    onApplySelection(ids)
                    showPicker = false
                }
            )
        }

        if (confirmDelete) {
            BlockConfirmDelete(
                title = tr("Apagar a viagem?", "Delete this trip?"),
                message = tr("Os movimentos não são apagados: só deixam de estar ligados a esta viagem.", "Transactions are not deleted: they are only unlinked from this trip."),
                onDismiss = { confirmDelete = false },
                onConfirm = {
                    confirmDelete = false
                    onDelete()
                }
            )
        }
    }
}

@Composable
private fun TripTotalBlock(item: TripWithSummary, colors: BlockColor) {
    val isPrivacy = LocalPrivacyMode.current
    val s = item.summary
    val money: (Long) -> String = { MoneyCents.formatCents(it, isPrivacy) }
    BlockCard(colors = colors) {
        Text("${item.trip.emoji} ${item.trip.name}".trim(), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.content)
        Text(tripDateLabel(item.trip, s.firstEpochDay, s.lastEpochDay), fontSize = 14.sp, color = colors.content)
        BigAmount(money(s.totalCents), size = 46.sp, color = colors.content)
        val budget = s.budgetCents
        val remaining = s.budgetRemainingCents
        val used = s.budgetUsedPercent
        if (budget != null && remaining != null && used != null) {
            BlockBar((used / 100.0).toFloat(), colors.content, Modifier.padding(top = 10.dp, bottom = 8.dp), track = colors.content.copy(alpha = 0.18f))
            Text(
                if (remaining < 0) tr("Passaste ${money(-remaining)} do orçamento de ${money(budget)}", "${money(-remaining)} over the ${money(budget)} budget")
                else tr("Restam ${money(remaining)} de ${money(budget)}", "${money(remaining)} left of ${money(budget)}"),
                fontSize = 14.sp,
                color = colors.content
            )
            item.dailyBudgetLeftCents?.let { left ->
                Text(
                    if (left >= 0) tr("Podes gastar ${money(left)} por dia até ao fim", "You can spend ${money(left)} a day until the end")
                    else tr("Já passaste o orçamento", "You are over budget"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.content
                )
            }
        }
    }
}

@Composable
private fun TripPhaseTiles(item: TripWithSummary) {
    val isPrivacy = LocalPrivacyMode.current
    val s = item.summary
    val hasStart = item.trip.startEpochDay != null
    val tiles = listOfNotNull(
        (tr("Antes", "Before") to s.beforeStartCents).takeIf { hasStart && s.beforeStartCents > 0L },
        (tr("Durante", "During") to s.duringCents).takeIf { hasStart },
        (tr("Depois", "After") to s.afterEndCents).takeIf { s.afterEndCents > 0L },
        s.duringPerDayCents?.let { tr("Por dia", "Per day") to it }
    )
    if (tiles.isEmpty()) {
        Text(tr("Define as datas da viagem para veres o gasto por dia.", "Set the trip dates to see spending per day."), fontSize = 14.sp, color = FinflowTextSecondary, modifier = Modifier.padding(top = 6.dp))
        return
    }
    Row(modifier = Modifier.fillMaxWidth().height(66.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        tiles.forEach { (label, cents) ->
            BlockTile(label, MoneyCents.formatCents(cents, isPrivacy), BlockPalette.Neutral, Modifier.weight(1f).fillMaxHeight(), valueSize = if (tiles.size > 3) 13.sp else 16.sp, padding = 8.dp)
        }
    }
}

@Composable
private fun TripCategories(
    item: TripWithSummary,
    state: TripsUiState,
    selectedLeaf: String?,
    showAll: Boolean,
    onSelect: (String) -> Unit,
    onToggleAll: () -> Unit
) {
    val isPrivacy = LocalPrivacyMode.current
    val leaves = item.summary.byLeafCategory
    val entries = leaves.mapIndexed { index, leaf -> TreemapEntry(leaf.categoryId, leaf.name, leaf.amountCents, leafColors(index)) }
    val active = leaves.firstOrNull { it.categoryId == selectedLeaf }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BlockSection(
            tr("Onde gastaste", "Where the money went"),
            Modifier.padding(top = 10.dp),
            trailing = if (showAll) tr("Fechar lista", "Close list") else tr("Ver lista", "See list"),
            onTrailing = onToggleAll
        )
        BlockTreemap(
            entries = entries,
            formatValue = { MoneyCents.formatCents(it, isPrivacy) },
            height = 200.dp,
            onClick = { key -> if (key == null) onToggleAll() else onSelect(key) }
        )
        if (showAll) {
            leaves.forEachIndexed { index, leaf ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { onSelect(leaf.categoryId) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BlockMarker(leafColors(index).container)
                    Text(leaf.name, fontSize = 15.sp, color = FinflowTextPrimary, modifier = Modifier.weight(1f))
                    Text(MoneyCents.formatPercent(leaf.percentage), fontSize = 13.sp, color = FinflowTextSecondary)
                    Text(MoneyCents.formatCents(leaf.amountCents, isPrivacy), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
                }
            }
        }
        if (active != null) {
            Text(
                "${active.name}, ${MoneyCents.formatPercent(active.percentage)}",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = FinflowTextPrimary
            )
            item.summary.expenses
                .filter { tx -> (tx.categoryId.takeIf { state.categories.containsKey(it) } ?: TripSummaryCalculator.UNKNOWN_CATEGORY_ID) == active.categoryId }
                .sortedByDescending { it.amountCents }
                .forEach { tx -> ExpenseLine(tx, state, onRemove = null) }
        }
    }
}

@Composable
private fun leafColors(index: Int): BlockColor = when (index % 8) {
    0 -> BlockPalette.Plum
    1 -> BlockPalette.Tomato
    2 -> BlockPalette.Sky
    3 -> BlockPalette.Mint
    4 -> BlockPalette.Sun
    5 -> BlockPalette.Pink
    6 -> BlockPalette.Stone
    else -> BlockPalette.Lilac
}

@Composable
private fun TripDays(item: TripWithSummary, state: TripsUiState, colors: BlockColor, selectedDay: Long?, onSelectDay: (Long) -> Unit) {
    val isPrivacy = LocalPrivacyMode.current
    val s = item.summary
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BlockSection(
            tr("Dia a dia", "Day by day"),
            Modifier.padding(top = 18.dp),
            trailing = s.topDay?.let { tr("mais caro: ${formatDay(it.epochDay)}", "highest: ${formatDay(it.epochDay)}") }
        )
        DailyBars(s.daily, selectedDay, colors.container, onSelectDay)
        if (selectedDay != null) {
            val group = s.dayGroups.firstOrNull { it.epochDay == selectedDay }
            Text(
                "${formatDay(selectedDay)}, " + (group?.let { MoneyCents.formatCents(it.totalCents, isPrivacy) } ?: tr("sem gastos", "no expenses")),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = FinflowTextPrimary
            )
            group?.expenses?.forEach { tx -> ExpenseLine(tx, state, onRemove = null) }
        }
    }
}

@Composable
private fun DailyBars(days: List<TripDayTotal>, selectedDay: Long?, color: Color, onSelectDay: (Long) -> Unit) {
    val isPrivacy = LocalPrivacyMode.current
    val max = days.maxOf { it.amountCents }.coerceAtLeast(1L)
    val labelled = days.size <= 7
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (labelled) 4.dp else 2.dp), verticalAlignment = Alignment.Bottom) {
        days.forEach { day ->
            val description = "${formatDay(day.epochDay)}, ${MoneyCents.formatCents(day.amountCents, isPrivacy)}"
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics {
                        contentDescription = description
                        selected = selectedDay == day.epochDay
                    }
                    .clickable(role = Role.Button) { onSelectDay(day.epochDay) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(modifier = Modifier.height(118.dp).fillMaxWidth(), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally) {
                    if (labelled && day.amountCents > 0L) {
                        Text(MoneyCents.formatWhole(day.amountCents, isPrivacy), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary, maxLines = 1)
                    }
                    val isDimmed = selectedDay != null && selectedDay != day.epochDay
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height((92 * day.amountCents.toFloat() / max).dp.coerceAtLeast(4.dp))
                            .clip(if (labelled) FinflowShapes.Cell else FinflowShapes.Small)
                            .background(if (day.amountCents == 0L) FinflowSurfaceContainerLow else color.copy(alpha = if (isDimmed) 0.4f else 1f))
                    )
                }
                if (labelled) Text(formatDay(day.epochDay), fontSize = 13.sp, color = FinflowTextSecondary, maxLines = 1)
            }
        }
    }
    if (!labelled) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDay(days.first().epochDay), fontSize = 13.sp, color = FinflowTextSecondary)
            Text(formatDay(days.last().epochDay), fontSize = 13.sp, color = FinflowTextSecondary)
        }
    }
}

@Composable
private fun DayHeader(group: TripDayGroup) {
    val isPrivacy = LocalPrivacyMode.current
    val phase = when (group.phase) {
        TripPhase.BEFORE -> tr("antes da viagem", "before the trip")
        TripPhase.AFTER -> tr("depois da viagem", "after the trip")
        TripPhase.DURING -> null
    }
    Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(
            listOfNotNull(formatDay(group.epochDay, withYear = true), phase).joinToString(", "),
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = FinflowTextPrimary
        )
        Text(MoneyCents.formatCents(group.totalCents, isPrivacy), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
    }
}

@Composable
private fun ExpenseLine(tx: TransactionEntity, state: TripsUiState, onRemove: (() -> Unit)?) {
    val isPrivacy = LocalPrivacyMode.current
    val category = state.categories[tx.categoryId]
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BlockMarker(BlockPalette.forCategory(category).container)
        Column(modifier = Modifier.weight(1f)) {
            Text(tx.merchant.ifBlank { category?.name ?: "—" }, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = FinflowTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(category?.name ?: tr("Sem categoria", "No category"), fontSize = 13.sp, color = FinflowTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(MoneyCents.formatCents(tx.amountCents, isPrivacy), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
        if (onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(Icons.Outlined.Close, contentDescription = tr("Tirar da viagem", "Remove from trip"), tint = FinflowTextSecondary, modifier = Modifier.size(20.dp))
            }
        }
    }
}
