package com.financas.app.ui.screens.trips

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.model.TripDayTotal
import com.financas.app.ui.components.DonutSlice
import com.financas.app.ui.components.HorizontalParetoBars
import com.financas.app.ui.components.InteractiveDonutCanvas
import com.financas.app.ui.components.ParetoBarItem
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.AccentAmber
import com.financas.app.ui.theme.AccentBlue
import com.financas.app.ui.theme.AccentCoral
import com.financas.app.ui.theme.AccentEmerald
import com.financas.app.ui.theme.DarkBackground
import com.financas.app.ui.theme.DarkSurfaceVariant
import com.financas.app.ui.theme.TextMuted
import com.financas.app.ui.theme.TextPrimary
import com.financas.app.ui.theme.TextSecondary

@Composable
internal fun TripDetailDialog(
    item: TripWithSummary,
    state: TripsUiState,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onApplySelection: (Set<Long>) -> Unit,
    onRemoveExpense: (Long) -> Unit
) {
    val isPrivacy = LocalPrivacyMode.current
    val s = item.summary
    var selectedSlice by remember(item.trip.id) { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var selectedDay by remember(item.trip.id) { mutableStateOf<Long?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Voltar", "Back"), tint = TextPrimary)
                }
                Text(
                    "${item.trip.emoji} ${item.trip.name}",
                    modifier = Modifier.weight(1f),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = tr("Editar viagem", "Edit trip"), tint = TextSecondary)
                }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Default.Delete, contentDescription = tr("Apagar viagem", "Delete trip"), tint = AccentCoral)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(tripDateLabel(item.trip, s.firstEpochDay, s.lastEpochDay), fontSize = 13.sp, color = TextSecondary)
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile(tr("Total", "Total"), MoneyCents.formatCents(s.totalCents, isPrivacy), Modifier.weight(1f))
                        KpiTile(
                            tr("Por dia", "Per day"),
                            s.perDayCents?.let { MoneyCents.formatCents(it, isPrivacy) } ?: "—",
                            Modifier.weight(1f),
                            hint = s.days?.let { tr("$it dias", "$it days") } ?: tr("define as datas", "set the dates")
                        )
                        KpiTile(tr("Gastos", "Expenses"), s.expenseCount.toString(), Modifier.weight(0.7f))
                    }
                }

                if (s.budgetCents != null && s.budgetUsedPercent != null && s.budgetRemainingCents != null) {
                    item {
                        TripCard(title = tr("Orçamento", "Budget")) {
                            val over = s.budgetRemainingCents < 0
                            LinearProgressIndicator(
                                progress = { (s.budgetUsedPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                                color = if (over) AccentCoral else AccentEmerald,
                                trackColor = DarkSurfaceVariant
                            )
                            Text(
                                if (over) {
                                    tr("Passaste ${MoneyCents.formatCents(-s.budgetRemainingCents, isPrivacy)} do orçamento de ${MoneyCents.formatCents(s.budgetCents, isPrivacy)}", "${MoneyCents.formatCents(-s.budgetRemainingCents, isPrivacy)} over the ${MoneyCents.formatCents(s.budgetCents, isPrivacy)} budget")
                                } else {
                                    tr("Restam ${MoneyCents.formatCents(s.budgetRemainingCents, isPrivacy)} de ${MoneyCents.formatCents(s.budgetCents, isPrivacy)}", "${MoneyCents.formatCents(s.budgetRemainingCents, isPrivacy)} left of ${MoneyCents.formatCents(s.budgetCents, isPrivacy)}")
                                },
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }

                if (s.expenseCount == 0) {
                    item {
                        TripCard {
                            Text(
                                tr("Esta viagem ainda não tem gastos. Toca em \"Escolher gastos\" para juntar os movimentos que lhe pertencem.", "This trip has no expenses yet. Tap \"Pick expenses\" to add the transactions that belong to it."),
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = { showPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PlaylistAdd, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Escolher gastos", "Pick expenses"), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (s.byCategory.isNotEmpty()) {
                    item {
                        TripCard(title = tr("Onde gastaste mais", "Where the money went")) {
                            val slices = s.byCategory.map {
                                DonutSlice(it.categoryId, it.name, it.amountCents, it.percentage, Color(it.colorHex))
                            }.let { recolorDuplicates(it) }
                            val active = s.byCategory.firstOrNull { it.categoryId == selectedSlice }
                            InteractiveDonutCanvas(
                                slices = slices,
                                selectedSliceId = selectedSlice,
                                onSelectSlice = { selectedSlice = it },
                                centerTitle = active?.name ?: tr("Total", "Total"),
                                centerValue = MoneyCents.formatCents(active?.amountCents ?: s.totalCents, isPrivacy),
                                centerSubtitle = active?.let { MoneyCents.formatPercent(it.percentage) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            val detail = active?.subcategories ?: s.byCategory
                            HorizontalParetoBars(
                                items = detail.mapIndexed { index, share ->
                                    ParetoBarItem(
                                        id = share.categoryId,
                                        label = share.name,
                                        amountCents = share.amountCents,
                                        formattedValue = MoneyCents.formatCents(share.amountCents, isPrivacy),
                                        percentage = share.percentage,
                                        color = if (active == null) slices.getOrNull(index)?.color ?: tripColor(index) else tripColor(index)
                                    )
                                },
                                onItemClick = if (active == null) { id -> selectedSlice = id } else null
                            )
                            if (active != null) {
                                TextButton(onClick = { selectedSlice = null }) {
                                    Text(tr("Ver todas as categorias", "Show all categories"), color = AccentBlue)
                                }
                            }
                        }
                    }
                }

                if (s.daily.size >= 2) {
                    item {
                        TripCard(title = tr("Dia a dia", "Day by day")) {
                            val peak = s.daily.maxByOrNull { it.amountCents }
                            DailyBars(
                                days = s.daily,
                                selectedDay = selectedDay,
                                onSelectDay = { selectedDay = if (selectedDay == it) null else it }
                            )
                            val focus = s.daily.firstOrNull { it.epochDay == selectedDay } ?: peak
                            if (focus != null) {
                                Text(
                                    if (focus == peak && selectedDay == null) {
                                        tr("Dia mais caro: ${formatDay(focus.epochDay)} · ${MoneyCents.formatCents(focus.amountCents, isPrivacy)}", "Most expensive day: ${formatDay(focus.epochDay)} · ${MoneyCents.formatCents(focus.amountCents, isPrivacy)}")
                                    } else {
                                        "${formatDay(focus.epochDay)} · ${MoneyCents.formatCents(focus.amountCents, isPrivacy)}"
                                    },
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                if (item.trip.startEpochDay != null && (s.beforeStartCents > 0 || s.afterEndCents > 0)) {
                    item {
                        TripCard(title = tr("Antes e durante", "Before and during")) {
                            HorizontalParetoBars(
                                items = listOfNotNull(
                                    ParetoBarItem("before", tr("Pago antes de partir", "Paid before leaving"), s.beforeStartCents, MoneyCents.formatCents(s.beforeStartCents, isPrivacy), pct(s.beforeStartCents, s.totalCents), AccentAmber),
                                    ParetoBarItem("during", tr("Durante a viagem", "During the trip"), s.duringCents, MoneyCents.formatCents(s.duringCents, isPrivacy), pct(s.duringCents, s.totalCents), AccentBlue),
                                    if (s.afterEndCents > 0) ParetoBarItem("after", tr("Depois de voltar", "After coming back"), s.afterEndCents, MoneyCents.formatCents(s.afterEndCents, isPrivacy), pct(s.afterEndCents, s.totalCents), TextMuted) else null
                                ),
                                maxAmountCents = s.totalCents
                            )
                        }
                    }
                }

                if (s.expenses.isNotEmpty()) {
                    item {
                        TripCard(title = tr("Maiores gastos", "Biggest expenses")) {
                            s.expenses.sortedByDescending { it.amountCents }.take(5).forEach { tx ->
                                ExpenseLine(tx, state, onRemove = null)
                            }
                        }
                    }
                    item {
                        Text(
                            tr("Todos os gastos (${s.expenseCount})", "All expenses (${s.expenseCount})"),
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    items(s.expenses.sortedByDescending { it.epochDay }, key = { it.id }) { tx ->
                        ExpenseLine(tx, state, onRemove = { onRemoveExpense(tx.id) })
                    }
                }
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
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text(tr("Apagar a viagem?", "Delete this trip?")) },
                text = {
                    Text(tr("Os movimentos não são apagados: só deixam de estar ligados a esta viagem.", "Transactions are not deleted: they are only unlinked from this trip."))
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        onDelete()
                    }) { Text(tr("Apagar", "Delete"), color = AccentCoral) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) { Text(tr("Cancelar", "Cancel")) }
                }
            )
        }
    }
}

private fun pct(part: Long, total: Long): Double = if (total <= 0) 0.0 else part * 100.0 / total

private fun recolorDuplicates(slices: List<DonutSlice>): List<DonutSlice> {
    val used = mutableSetOf<Color>()
    return slices.mapIndexed { index, slice ->
        val color = if (used.add(slice.color)) slice.color else tripColor(index).also { used.add(it) }
        slice.copy(color = color)
    }
}

@Composable
private fun KpiTile(label: String, value: String, modifier: Modifier = Modifier, hint: String? = null) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(DarkSurfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, fontSize = 11.sp, color = TextSecondary)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (hint != null) Text(hint, fontSize = 10.sp, color = TextMuted, maxLines = 1)
    }
}

@Composable
private fun ExpenseLine(tx: TransactionEntity, state: TripsUiState, onRemove: (() -> Unit)?) {
    val isPrivacy = LocalPrivacyMode.current
    val category = state.categories[tx.categoryId]
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(category?.colorHex ?: 0xFF607D8B))
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(tx.merchant.ifBlank { category?.name ?: "—" }, fontSize = 14.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${formatDay(tx.epochDay, withYear = true)} · ${category?.name ?: ""}", fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(MoneyCents.formatCents(tx.amountCents, isPrivacy), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        if (onRemove != null) {
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Close, contentDescription = tr("Tirar da viagem", "Remove from trip"), tint = TextMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun DailyBars(days: List<TripDayTotal>, selectedDay: Long?, onSelectDay: (Long) -> Unit) {
    val max = (days.maxOfOrNull { it.amountCents } ?: 0L).coerceAtLeast(1L)
    val barColor = AccentBlue
    val dimColor = AccentBlue.copy(alpha = 0.35f)
    val emptyColor = DarkSurfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            days.forEach { day ->
                val fraction = day.amountCents.toFloat() / max.toFloat()
                val color = when {
                    day.amountCents == 0L -> emptyColor
                    selectedDay == null || selectedDay == day.epochDay -> barColor
                    else -> dimColor
                }
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable { onSelectDay(day.epochDay) }
                ) {
                    val h = (size.height * fraction).coerceAtLeast(3.dp.toPx())
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(0f, size.height - h),
                        size = Size(size.width, h),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDay(days.first().epochDay), fontSize = 10.sp, color = TextMuted)
            Text(formatDay(days.last().epochDay), fontSize = 10.sp, color = TextMuted)
        }
    }
}
