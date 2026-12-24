package com.financas.app.ui.screens.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.screens.home.FinflowTransactionRow
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle

@Composable
internal fun DayByDaySection(uiState: AnalyticsUiState, onSelectDay: (Long) -> Unit) {
    val language = LocalAppLanguage.current
    val days = uiState.calendarDays
    if (days.isEmpty()) return
    val max = days.maxOf { it.totalExpenseCents }.coerceAtLeast(1L)
    val offset = LocalDate.ofEpochDay(days.first().epochDay).dayOfWeek.value - 1
    val cells: List<CalendarDayItem?> = List(offset) { null } + days
    val selection = uiState.selectedCalendarDay

    BlockSection(title = tr("Dia a dia", "Day by day"), trailing = tr("toca num dia", "tap a day"))
    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        DayOfWeek.entries.forEach { day ->
            Text(
                day.getDisplayName(TextStyle.NARROW, language.locale),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                color = FinflowTextSecondary,
                modifier = Modifier.weight(1f)
            )
        }
    }
    cells.chunked(7).forEach { week ->
        Row(modifier = Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            week.forEach { day ->
                if (day == null) Spacer(Modifier.weight(1f)) else CalendarCell(day, max, day.epochDay == selection?.epochDay, onSelectDay)
            }
            repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
        }
    }

    if (selection != null) {
        BlockSection(
            title = tr("Movimentos de ${selection.label}", "Transactions for ${selection.label}"),
            trailing = selection.formattedTotal.takeIf { selection.totalExpenseCents > 0L },
            modifier = Modifier.padding(top = 14.dp)
        )
        if (selection.transactions.isEmpty()) {
            Text(tr("Sem movimentos neste dia.", "No transactions on this day."), fontSize = 14.sp, color = FinflowTextSecondary)
        }
        selection.transactions.forEach { transaction ->
            FinflowTransactionRow(
                transaction = transaction,
                category = uiState.categoryMap[transaction.categoryId],
                showDate = false,
                onEdit = null
            )
        }
    }
}

@Composable
private fun RowScope.CalendarCell(day: CalendarDayItem, max: Long, isSelected: Boolean, onSelectDay: (Long) -> Unit) {
    val share = day.totalExpenseCents.toDouble() / max
    val colors = BlockPalette.heat(
        when {
            day.totalExpenseCents <= 0L -> 0
            share <= 0.15 -> 1
            share <= 0.4 -> 2
            share <= 0.8 -> 3
            else -> 4
        }
    )
    val shape = FinflowShapes.Cell
    val description = tr("Dia ${day.dayOfMonth}, ${day.formattedTotal}", "Day ${day.dayOfMonth}, ${day.formattedTotal}")
    Box(
        modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .clip(shape)
            .background(colors.container)
            .then(if (isSelected) Modifier.border(3.dp, FinflowTextPrimary, shape) else Modifier)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button) { onSelectDay(day.epochDay) },
        contentAlignment = Alignment.Center
    ) {
        Text(
            day.dayOfMonth.toString(),
            fontSize = 14.sp,
            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
            textDecoration = if (day.isToday) TextDecoration.Underline else null,
            color = colors.content
        )
    }
}
