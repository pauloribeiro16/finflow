package com.financas.app.ui.screens.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Save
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.model.Countries
import com.financas.app.domain.model.MoneyCents
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockChipRow
import com.financas.app.ui.components.BlockDialog
import com.financas.app.ui.components.BlockFieldButton
import com.financas.app.ui.components.BlockInput
import com.financas.app.ui.components.BlockLabel
import com.financas.app.ui.components.DateDropdownDialog
import com.financas.app.ui.screens.account.parseEurosToCents
import com.financas.app.ui.theme.FinflowTextSecondary
import java.time.LocalDate

private val EMOJI_CHOICES = listOf("✈️", "🏖️", "🏔️", "🎉", "🚗")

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
    var pickingCountries by remember { mutableStateOf(false) }
    val countries = Countries.inEmoji(emoji)
    val locale = countryLocale()
    var pickingEnd by remember { mutableStateOf(false) }
    val budgetCents = parseEurosToCents(budgetText)
    val budgetInvalid = budgetText.isNotBlank() && budgetCents == null

    BlockDialog(
        title = if (existing == null) tr("Nova viagem", "New trip") else tr("Editar viagem", "Edit trip"),
        onDismiss = onDismiss,
        confirmLabel = tr("Guardar", "Save"),
        confirmEnabled = name.isNotBlank() && !budgetInvalid,
        onConfirm = { onSave(name, emoji, start, end, budgetCents) }
    ) {
        BlockInput(tr("Nome", "Name"), name, { name = it.take(80) }, placeholder = tr("Ex.: Paris", "E.g. Paris"))
        BlockFieldButton(
            tr("Países", "Countries"),
            if (countries.isEmpty()) tr("Escolher", "Choose") else countries.joinToString(", ") { "${it.flag} ${it.name(locale)}" },
            Icons.Outlined.Public
        ) { pickingCountries = true }
        BlockLabel(tr("Ou um símbolo", "Or a symbol"), hint = tr("sem país", "no country"))
        BlockChipRow {
            EMOJI_CHOICES.forEach { option -> BlockChip(option, selected = option == emoji) { emoji = option } }
        }
        BlockLabel(tr("Datas", "Dates"), hint = tr("opcional", "optional"))
        DateField(tr("Início", "Start"), start, onClick = { pickingStart = true }, onClear = { start = null })
        DateField(tr("Fim", "End"), end, onClick = { pickingEnd = true }, onClear = { end = null })
        Text(tr("Com datas vês o custo por dia e o que pagaste antes de partir.", "With dates you see the cost per day and what you paid before leaving."), fontSize = 13.sp, lineHeight = 18.sp, color = FinflowTextSecondary)
        BlockInput(
            tr("Orçamento em € (opcional)", "Budget in € (optional)"),
            budgetText,
            { budgetText = it.take(16) },
            error = if (budgetInvalid) tr("Escreve um valor, por exemplo 700", "Enter an amount, for example 700") else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
    }

    if (pickingCountries) {
        CountryPickerDialog(
            title = tr("Países da viagem", "Trip countries"),
            subtitle = tr("Até ${Countries.MAX_PER_TRIP}.", "Up to ${Countries.MAX_PER_TRIP}."),
            max = Countries.MAX_PER_TRIP,
            initial = countries,
            onDismiss = { pickingCountries = false },
            onConfirm = { chosen ->
                if (chosen.isNotEmpty()) emoji = Countries.toEmoji(chosen) else if (countries.isNotEmpty()) emoji = "✈️"
                pickingCountries = false
            }
        )
    }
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
private fun DateField(label: String, epochDay: Long?, onClick: () -> Unit, onClear: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        BlockFieldButton(label, epochDay?.let { formatDay(it, withYear = true) } ?: tr("Escolher", "Choose"), Icons.Outlined.CalendarMonth, Modifier.weight(1f), onClick)
        if (epochDay != null) {
            IconButton(onClick = onClear) {
                Icon(Icons.Outlined.Close, contentDescription = tr("Limpar", "Clear"), tint = FinflowTextSecondary)
            }
        }
    }
}
