package com.financas.app.ui.screens.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.model.MoneyCents
import com.financas.app.ui.components.DateDropdownDialog
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.screens.account.parseEurosToCents
import com.financas.app.ui.theme.AccentAmber
import com.financas.app.ui.theme.AccentBlue
import com.financas.app.ui.theme.DarkBackground
import com.financas.app.ui.theme.DarkBorder
import com.financas.app.ui.theme.DarkSurface
import com.financas.app.ui.theme.DarkSurfaceVariant
import com.financas.app.ui.theme.TextMuted
import com.financas.app.ui.theme.TextPrimary
import com.financas.app.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val EMOJI_CHOICES = listOf("✈️", "🇲🇹", "🇫🇷", "🇪🇸", "🇵🇹", "🇮🇹", "🏖️", "🏔️", "🎉", "🚗")

@Composable
internal fun TripEditorDialog(
    existing: TripEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, emoji: String, start: Long?, end: Long?, budgetCents: Long?) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var emoji by remember { mutableStateOf(existing?.emoji ?: "✈️") }
    var start by remember { mutableStateOf(existing?.startEpochDay) }
    var end by remember { mutableStateOf(existing?.endEpochDay) }
    var budgetText by remember { mutableStateOf(existing?.budgetCents?.let { MoneyCents.formatForInput(it) } ?: "") }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }
    val budgetCents = parseEurosToCents(budgetText)
    val budgetInvalid = budgetText.isNotBlank() && budgetCents == null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) tr("Nova viagem", "New trip") else tr("Editar viagem", "Edit trip")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text(tr("Nome (ex.: Paris)", "Name (e.g. Paris)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EMOJI_CHOICES.forEach { option ->
                        Text(
                            option,
                            fontSize = 22.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (option == emoji) AccentBlue.copy(alpha = 0.25f) else Color.Transparent)
                                .clickable { emoji = option }
                                .padding(6.dp)
                        )
                    }
                }
                Text(tr("Datas (opcional): servem para o custo por dia e o \"antes vs. durante\".", "Dates (optional): used for cost per day and \"before vs. during\"."), fontSize = 12.sp, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateChip(tr("Início", "Start"), start, Modifier.weight(1f), onClick = { pickingStart = true }, onClear = { start = null })
                    DateChip(tr("Fim", "End"), end, Modifier.weight(1f), onClick = { pickingEnd = true }, onClear = { end = null })
                }
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.take(16) },
                    label = { Text(tr("Orçamento em € (opcional)", "Budget in € (optional)")) },
                    singleLine = true,
                    isError = budgetInvalid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && !budgetInvalid,
                onClick = { onSave(name, emoji, start, end, budgetCents) }
            ) { Text(tr("Guardar", "Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancelar", "Cancel")) }
        }
    )

    if (pickingStart) {
        DateDropdownDialog(
            initialEpochDay = start ?: end ?: LocalDate.now().toEpochDay(),
            onDismiss = { pickingStart = false },
            onDateSelected = {
                start = it
                pickingStart = false
            }
        )
    }
    if (pickingEnd) {
        DateDropdownDialog(
            initialEpochDay = end ?: start ?: LocalDate.now().toEpochDay(),
            onDismiss = { pickingEnd = false },
            onDateSelected = {
                end = it
                pickingEnd = false
            }
        )
    }
}

@Composable
private fun DateChip(label: String, epochDay: Long?, modifier: Modifier, onClick: () -> Unit, onClear: () -> Unit) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 11.sp, color = TextSecondary)
            Text(epochDay?.let { formatDay(it, withYear = true) } ?: "—", fontSize = 14.sp, color = TextPrimary)
        }
        if (epochDay != null) {
            IconButton(onClick = onClear) {
                Icon(Icons.Default.Close, contentDescription = tr("Limpar", "Clear"), tint = TextMuted)
            }
        }
    }
}

@Composable
internal fun TripExpensePickerDialog(
    trip: TripEntity,
    state: TripsUiState,
    onDismiss: () -> Unit,
    onConfirm: (Set<Long>) -> Unit
) {
    val isPrivacy = LocalPrivacyMode.current
    val isEnglish = LocalAppLanguage.current == AppLanguage.EN
    val locale = if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("pt-PT")
    var selected by remember(trip.id) { mutableStateOf(state.expenses.filter { it.tripId == trip.id }.map { it.id }.toSet()) }
    var query by remember { mutableStateOf("") }
    var monthFilter by remember { mutableStateOf<Int?>(null) }
    var contextFilter by remember { mutableStateOf<String?>(null) }
    var onlySelected by remember { mutableStateOf(false) }

    val months = remember(state.expenses) { state.expenses.map { it.yearMonth }.distinct().sortedDescending() }
    val contexts = remember(state.expenses) { state.expenses.map { it.contextTag }.filter { it.isNotBlank() }.distinct().sorted() }
    val needle = query.trim().lowercase()
    val visible = state.expenses
        .asSequence()
        .filter { !onlySelected || it.id in selected }
        .filter { monthFilter == null || it.yearMonth == monthFilter }
        .filter { contextFilter == null || it.contextTag == contextFilter }
        .filter { tx ->
            needle.isEmpty() ||
                tx.merchant.lowercase().contains(needle) ||
                (state.categories[tx.categoryId]?.name?.lowercase()?.contains(needle) == true)
        }
        .sortedWith(compareByDescending<TransactionEntity> { it.epochDay }.thenByDescending { it.id })
        .toList()
    val selectedTotal = state.expenses.filter { it.id in selected }.sumOf { it.amountCents }
    val allVisibleSelected = visible.isNotEmpty() && visible.all { it.id in selected }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = tr("Fechar", "Close"), tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(tr("Gastos de ${trip.name}", "${trip.name} expenses"), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        tr("${selected.size} escolhidos · ${MoneyCents.formatCents(selectedTotal, isPrivacy)}", "${selected.size} selected · ${MoneyCents.formatCents(selectedTotal, isPrivacy)}"),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(60) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(tr("Pesquisar descrição ou categoria", "Search description or category")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )

            ChipRow {
                FilterPill(tr("Escolhidos", "Selected"), onlySelected) { onlySelected = !onlySelected }
                FilterPill(tr("Todos os meses", "All months"), monthFilter == null) { monthFilter = null }
                months.forEach { ym ->
                    val label = YearMonth.of(ym / 100, ym % 100).format(DateTimeFormatter.ofPattern("MMM yy", locale)).replace(".", "")
                    FilterPill(label, monthFilter == ym) { monthFilter = if (monthFilter == ym) null else ym }
                }
            }
            ChipRow {
                FilterPill(tr("Todos os contextos", "All contexts"), contextFilter == null) { contextFilter = null }
                contexts.forEach { ctx ->
                    FilterPill(ctx.lowercase().replaceFirstChar { it.uppercase() }, contextFilter == ctx) {
                        contextFilter = if (contextFilter == ctx) null else ctx
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("${visible.size} movimentos", "${visible.size} transactions"), fontSize = 12.sp, color = TextMuted, modifier = Modifier.weight(1f))
                TextButton(
                    enabled = visible.isNotEmpty(),
                    onClick = {
                        val ids = visible.map { it.id }.toSet()
                        selected = if (allVisibleSelected) selected - ids else selected + ids
                    }
                ) {
                    Text(if (allVisibleSelected) tr("Tirar todos os visíveis", "Unselect visible") else tr("Escolher todos os visíveis", "Select all visible"), color = AccentBlue)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                items(visible, key = { it.id }) { tx ->
                    val category = state.categories[tx.categoryId]
                    val otherTrip = tx.tripId?.takeIf { it != trip.id }?.let { state.tripNames[it] }
                    val checked = tx.id in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selected = if (checked) selected - tx.id else selected + tx.id }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { selected = if (it) selected + tx.id else selected - tx.id },
                            colors = CheckboxDefaults.colors(checkedColor = AccentBlue)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.merchant.ifBlank { category?.name ?: "—" }, fontSize = 14.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${formatDay(tx.epochDay, withYear = true)} · ${category?.name ?: ""}",
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (otherTrip != null) {
                                Text(
                                    if (checked) tr("Passa de $otherTrip para esta viagem", "Moves from $otherTrip to this trip") else tr("Já está em $otherTrip", "Already in $otherTrip"),
                                    fontSize = 11.sp,
                                    color = AccentAmber
                                )
                            }
                        }
                        Text(
                            MoneyCents.formatCents(tx.amountCents, isPrivacy),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().background(DarkSurface).padding(16.dp)) {
                Button(
                    onClick = { onConfirm(selected) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        tr("Guardar ${selected.size} gastos · ${MoneyCents.formatCents(selectedTotal, isPrivacy)}", "Save ${selected.size} expenses · ${MoneyCents.formatCents(selectedTotal, isPrivacy)}"),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        content()
        Spacer(Modifier.width(8.dp))
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) AccentBlue else TextSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) AccentBlue.copy(alpha = 0.16f) else DarkSurfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    )
}
