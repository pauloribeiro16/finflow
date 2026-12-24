package com.financas.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.util.DateDropdownUtils
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@Composable
fun DateDropdownDialog(
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onDateSelected: (Long) -> Unit,
    onSwitchToCalendar: (() -> Unit)? = null
) {
    val initialParts = remember(initialEpochDay) { DateDropdownUtils.fromEpochDay(initialEpochDay) }
    var selectedYear by remember { mutableIntStateOf(initialParts.year) }
    var selectedMonth by remember { mutableIntStateOf(initialParts.month) }
    var selectedDay by remember { mutableIntStateOf(initialParts.day) }

    val today = remember { LocalDate.now() }

    val currentEpoch = DateDropdownUtils.toEpochDay(selectedDay, selectedMonth, selectedYear)
    val maxDays = DateDropdownUtils.daysInMonth(selectedMonth, selectedYear)

    val language = LocalAppLanguage.current
    val monthNames = (1..12).map { month ->
        Month.of(month).getDisplayName(TextStyle.FULL_STANDALONE, language.locale).replaceFirstChar { it.titlecase(language.locale) }
    }
    val pattern = if (language == AppLanguage.EN) "EEEE, d MMMM yyyy" else "EEEE, d 'de' MMMM 'de' yyyy"

    BlockDialog(
        title = tr("Escolher data", "Choose date"),
        subtitle = LocalDate.ofEpochDay(currentEpoch).format(DateTimeFormatter.ofPattern(pattern, language.locale)),
        onDismiss = onDismiss,
        confirmLabel = tr("Confirmar", "Confirm"),
        onConfirm = {
            onDateSelected(currentEpoch)
            onDismiss()
        }
    ) {
        BlockChipRow {
            listOf(
                tr("Hoje", "Today") to today,
                tr("Ontem", "Yesterday") to today.minusDays(1),
                tr("Anteontem", "2 days ago") to today.minusDays(2)
            ).forEach { (label, date) ->
                BlockChip(label, selected = currentEpoch == date.toEpochDay()) {
                    selectedDay = date.dayOfMonth
                    selectedMonth = date.monthValue
                    selectedYear = date.year
                }
            }
        }
        DateMenu(tr("Dia", "Day"), (1..maxDays).map { it to it.toString() }, selectedDay) { selectedDay = it }
        DateMenu(tr("Mês", "Month"), monthNames.mapIndexed { index, name -> index + 1 to name }, selectedMonth) {
            selectedMonth = it
            selectedDay = DateDropdownUtils.clampDay(selectedDay, selectedMonth, selectedYear)
        }
        DateMenu(tr("Ano", "Year"), DateDropdownUtils.DEFAULT_YEARS.map { it to it.toString() }, selectedYear) {
            selectedYear = it
            selectedDay = DateDropdownUtils.clampDay(selectedDay, selectedMonth, selectedYear)
        }
        if (onSwitchToCalendar != null) {
            BlockChip(tr("Ver calendário", "View calendar"), leading = Icons.Outlined.CalendarMonth, onClick = onSwitchToCalendar)
        }
    }
}

@Composable
private fun DateMenu(label: String, options: List<Pair<Int, String>>, selected: Int, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        BlockFieldButton(label, options.firstOrNull { it.first == selected }?.second.orEmpty(), Icons.Outlined.ArrowDropDown, Modifier.fillMaxWidth()) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.heightIn(max = 300.dp)) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text, fontSize = 16.sp, fontWeight = if (value == selected) FontWeight.Bold else FontWeight.Normal, color = FinflowTextPrimary) },
                    onClick = {
                        open = false
                        onSelect(value)
                    }
                )
            }
        }
    }
}
