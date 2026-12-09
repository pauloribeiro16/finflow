package com.financas.app.ui.screens.analytics

import com.financas.app.ui.theme.FinflowShapes

import com.financas.app.core.i18n.tr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.domain.usecase.CalendarDayData
import com.financas.app.ui.components.MonthlyCalendarGrid
import com.financas.app.ui.screens.home.TransactionRowItem
import com.financas.app.ui.theme.AccentBlue
import com.financas.app.ui.theme.AccentCoral
import com.financas.app.ui.theme.AccentEmerald
import com.financas.app.ui.theme.DarkBorder
import com.financas.app.ui.theme.DarkSurface
import com.financas.app.ui.theme.DarkSurfaceVariant
import com.financas.app.ui.theme.TextMuted
import com.financas.app.ui.theme.TextPrimary
import com.financas.app.ui.theme.TextSecondary

// -----------------------------------------------------------------------------
// VISTA 6: Calendário (Gasto por Dia)
// -----------------------------------------------------------------------------
@Composable
internal fun DayByDaySection(
    uiState: AnalyticsUiState,
    onSelectDay: (Long) -> Unit
) {

    val calendarDays = uiState.calendarDays.map { item ->
        CalendarDayData(
            epochDay = item.epochDay,
            dayOfMonth = item.dayOfMonth,
            expenseCents = item.totalExpenseCents,
            transactionCount = item.transactionCount,
            isToday = item.isToday
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Calendar Grid Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = FinflowShapes.Card,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, DarkBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = tr("Calendário de gastos", "Spending calendar"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = tr("Intensidade do gasto por dia · Toca num dia para ver os movimentos", "Spending intensity per day · Tap a day to see its transactions"),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                MonthlyCalendarGrid(
                    days = calendarDays,
                    selectedEpochDay = uiState.selectedCalendarDay?.epochDay,
                    onSelectDay = onSelectDay
                )

                CalendarIntensityLegend()
            }
        }

        // Selected Day Movements Card
        val selection = uiState.selectedCalendarDay
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = FinflowShapes.Card,
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, DarkBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selection != null) tr("Movimentos de ${selection.label}", "Transactions for ${selection.label}") else tr("Movimentos do dia", "Transactions on this day"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    if (selection != null && selection.totalExpenseCents > 0L) {
                        Text(
                            text = selection.formattedTotal,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentCoral
                        )
                    }
                }

                when {
                    selection == null -> {
                        Text(
                            text = tr("Toca num dia do calendário para ver os movimentos desse dia.", "Tap a day on the calendar to see that day's transactions."),
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                    selection.transactions.isEmpty() -> {
                        Text(
                            text = tr("Sem movimentos registados neste dia.", "No transactions recorded on this day."),
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                    else -> {
                        selection.transactions.forEach { transaction ->
                            TransactionRowItem(
                                transaction = transaction,
                                category = uiState.categoryMap[transaction.categoryId],
                                parentCategory = uiState.categoryMap[transaction.categoryId]?.parentId?.let { uiState.categoryMap[it] },
                                onDelete = {},
                                onEdit = {},
                                showActions = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CalendarIntensityLegend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(tr("Menos", "Less"), fontSize = 10.sp, color = TextMuted)
        Spacer(modifier = Modifier.width(4.dp))
        listOf(0.15f, 0.30f, 0.45f, 0.55f).forEach { alpha ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 1.dp)
                    .size(14.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(DarkSurfaceVariant)
                    .background(AccentCoral.copy(alpha = alpha))
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(tr("Mais", "More"), fontSize = 10.sp, color = TextMuted)
    }
}
