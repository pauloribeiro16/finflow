package com.financas.app.ui.screens.trips

import androidx.compose.material.icons.outlined.Luggage
import com.financas.app.ui.theme.FinflowShapes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.model.MoneyCents
import com.financas.app.ui.components.HorizontalParetoBars
import com.financas.app.ui.components.ParetoBarItem
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.util.shareText
import com.financas.app.ui.theme.AccentBlue
import com.financas.app.ui.theme.AccentCoral
import com.financas.app.ui.theme.AccentEmerald
import com.financas.app.ui.theme.DarkBorder
import com.financas.app.ui.theme.DarkSurface
import com.financas.app.ui.theme.DarkSurfaceVariant
import com.financas.app.ui.theme.TextMuted
import com.financas.app.ui.theme.TextPrimary
import com.financas.app.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TripsView(viewModel: TripsViewModel) {
    val state by viewModel.uiState.collectAsState()
    val isPrivacy = LocalPrivacyMode.current
    val context = LocalContext.current
    var editing by remember { mutableStateOf<TripEntity?>(null) }
    var creating by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TripsHeader(
                tripCount = state.trips.size,
                totalCents = state.trips.sumOf { it.summary.totalCents },
                onCreate = { creating = true }
            )
        }

        if (state.isLoaded && state.trips.isEmpty()) {
            item { EmptyTripsCard(onCreate = { creating = true }) }
        }

        if (state.comparison.size >= 2) {
            item {
                val rows = state.comparison
                val max = rows.first().totalCents
                val grand = rows.sumOf { it.totalCents }
                val emojis = state.trips.associate { it.trip.id to it.trip.emoji }
                TripCard(title = tr("Comparar viagens", "Compare trips")) {
                    HorizontalParetoBars(
                        items = rows.mapIndexed { index, row ->
                            val perDay = row.duringPerDayCents?.let { cents ->
                                tr("${row.days} dias · ${MoneyCents.formatCents(cents, isPrivacy)}/dia", "${row.days} days · ${MoneyCents.formatCents(cents, isPrivacy)}/day")
                            }
                            val top = row.topLeafName?.let { name ->
                                tr("mais em $name (${MoneyCents.formatPercent(row.topLeafPercent ?: 0.0)})", "most on $name (${MoneyCents.formatPercent(row.topLeafPercent ?: 0.0)})")
                            }
                            ParetoBarItem(
                                id = row.tripId,
                                label = "${emojis[row.tripId].orEmpty()} ${row.name}".trim(),
                                amountCents = row.totalCents,
                                formattedValue = MoneyCents.formatCents(row.totalCents, isPrivacy),
                                percentage = if (grand > 0) row.totalCents * 100.0 / grand else 0.0,
                                color = tripColor(index),
                                secondaryText = listOfNotNull(perDay, top).joinToString(" · ").ifEmpty { null }
                            )
                        },
                        maxAmountCents = max,
                        onItemClick = { viewModel.openTrip(it) }
                    )
                    Text(
                        tr("O valor por dia conta só os gastos feitos durante a viagem.", "The per-day value only counts spending during the trip."),
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
            }
        }

        items(state.trips, key = { it.trip.id }) { item ->
            TripListCard(item = item, onClick = { viewModel.openTrip(item.trip.id) })
        }
    }

    state.selected?.let { selected ->
        TripDetailDialog(
            item = selected,
            state = state,
            onDismiss = { viewModel.openTrip(null) },
            onEdit = { editing = selected.trip },
            onDelete = { viewModel.deleteTrip(selected.trip.id) },
            onApplySelection = { ids -> viewModel.applySelection(selected.trip.id, ids) },
            onRemoveExpense = { txId -> viewModel.removeFromTrip(selected.trip.id, txId) },
            onShare = {
                viewModel.shareText(selected.trip.id, isPrivacy)?.let { text ->
                    shareText(context, text, tr("Partilhar viagem", "Share trip"), "text/plain")
                }
            }
        )
    }

    if (creating || editing != null) {
        TripEditorDialog(
            existing = editing,
            onDismiss = {
                creating = false
                editing = null
            },
            onSave = { name, emoji, start, end, budget ->
                viewModel.saveTrip(editing, name, emoji, start, end, budget)
                creating = false
                editing = null
            }
        )
    }
}

@Composable
private fun TripsHeader(tripCount: Int, totalCents: Long, onCreate: () -> Unit) {
    val isPrivacy = LocalPrivacyMode.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(tr("As tuas viagens", "Your trips"), fontSize = 13.sp, color = TextSecondary)
            Text(
                text = MoneyCents.formatCents(totalCents, isPrivacy),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = when (tripCount) {
                    0 -> tr("Ainda sem viagens", "No trips yet")
                    1 -> tr("em 1 viagem", "across 1 trip")
                    else -> tr("em $tripCount viagens", "across $tripCount trips")
                },
                fontSize = 12.sp,
                color = TextMuted
            )
        }
        Button(
            onClick = onCreate,
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            shape = FinflowShapes.Control
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text(tr("Nova viagem", "New trip"), color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EmptyTripsCard(onCreate: () -> Unit) {
    TripCard {
        Column(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onCreate),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Outlined.Luggage, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
            Text(tr("Junta os gastos de uma viagem", "Group a trip's spending"), fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text(
                tr(
                    "Cria uma viagem e escolhe os movimentos que lhe pertencem, de qualquer mês. Os voos pagos meses antes também contam.",
                    "Create a trip and pick the transactions that belong to it, from any month. Flights paid months earlier count too."
                ),
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun TripListCard(item: TripWithSummary, onClick: () -> Unit) {
    val isPrivacy = LocalPrivacyMode.current
    val s = item.summary
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = FinflowShapes.Card,
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(DarkSurfaceVariant),
                    contentAlignment = Alignment.Center
                ) { Text(item.trip.emoji, fontSize = 22.sp) }
                Spacer(Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.trip.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(tripDateLabel(item.trip, s.firstEpochDay, s.lastEpochDay), fontSize = 12.sp, color = TextSecondary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(MoneyCents.formatCents(s.totalCents, isPrivacy), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary)
                    Text(
                        tr("${s.expenseCount} gastos", "${s.expenseCount} expenses"),
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
            }
            val top = s.byCategory.take(3)
            if (top.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(DarkSurfaceVariant)
                ) {
                    s.byCategory.forEach { share ->
                        Box(
                            modifier = Modifier
                                .weight(share.percentage.toFloat().coerceAtLeast(0.5f))
                                .fillMaxSize()
                                .background(Color(share.colorHex))
                        )
                    }
                }
                Text(
                    top.joinToString("  ·  ") { "${it.name} ${MoneyCents.formatPercent(it.percentage, 0)}" },
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            s.budgetUsedPercent?.let { used ->
                Text(
                    tr("Orçamento: ${MoneyCents.formatPercent(used, 0)} usado", "Budget: ${MoneyCents.formatPercent(used, 0)} used"),
                    fontSize = 11.sp,
                    color = if (used > 100.0) AccentCoral else AccentEmerald
                )
            }
        }
    }
}

@Composable
internal fun TripCard(title: String? = null, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = FinflowShapes.Card,
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (title != null) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
            }
            content()
        }
    }
}

internal fun tripColor(index: Int): Color = TRIP_PALETTE[index % TRIP_PALETTE.size]

private val TRIP_PALETTE = listOf(
    Color(0xFF8FB0D3), Color(0xFFD8B871), Color(0xFF9DC59A), Color(0xFFE2988A),
    Color(0xFFC996A9), Color(0xFF86BFB3), Color(0xFFB4A6D4), Color(0xFFC9B48F)
)

@Composable
internal fun formatDay(epochDay: Long, withYear: Boolean = false): String {
    val isEnglish = LocalAppLanguage.current == AppLanguage.EN
    val locale = if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("pt-PT")
    val pattern = if (withYear) "d MMM yyyy" else "d MMM"
    return LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern(pattern, locale)).replace(".", "")
}

@Composable
internal fun tripDateLabel(trip: TripEntity, firstExpense: Long?, lastExpense: Long?): String {
    val start = trip.startEpochDay
    val end = trip.endEpochDay
    return when {
        start != null && end != null -> "${formatDay(start)} – ${formatDay(end, withYear = true)}"
        start != null -> tr("desde ${formatDay(start, withYear = true)}", "from ${formatDay(start, withYear = true)}")
        firstExpense != null && lastExpense != null ->
            tr("gastos de ${formatDay(firstExpense)} a ${formatDay(lastExpense, withYear = true)}", "spending ${formatDay(firstExpense)} – ${formatDay(lastExpense, withYear = true)}")
        else -> tr("sem gastos ainda", "no expenses yet")
    }
}
