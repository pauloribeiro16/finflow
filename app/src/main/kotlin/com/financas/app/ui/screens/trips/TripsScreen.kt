package com.financas.app.ui.screens.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.TripEntity
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.model.TripComparisonRow
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockBar
import com.financas.app.ui.components.BlockCard
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import com.financas.app.ui.util.shareText
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TripsView(viewModel: TripsViewModel, onNewExpense: (String) -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val isPrivacy = LocalPrivacyMode.current
    val context = LocalContext.current
    var editing by remember { mutableStateOf<TripEntity?>(null) }
    var creating by remember { mutableStateOf(false) }

    val totalCents = state.trips.sumOf { it.summary.totalCents }
    val tripIndex = state.trips.withIndex().associate { (index, item) -> item.trip.id to index }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.Bottom) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        when (state.trips.size) {
                            0 -> tr("Ainda sem viagens", "No trips yet")
                            1 -> tr("Em 1 viagem", "Across 1 trip")
                            else -> tr("Em ${state.trips.size} viagens", "Across ${state.trips.size} trips")
                        },
                        fontSize = 15.sp,
                        color = FinflowTextPrimary
                    )
                    BigAmount(MoneyCents.formatCents(totalCents, isPrivacy), size = 38.sp)
                }
                BlockChip(tr("Nova", "New"), leading = Icons.Outlined.Add) { creating = true }
            }
        }

        if (state.isLoaded && state.trips.isEmpty()) {
            item {
                BlockCard(onClick = { creating = true }) {
                    Text(tr("Junta os gastos de uma viagem", "Group a trip's spending"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
                    Text(
                        tr(
                            "Cria uma viagem e escolhe os movimentos que lhe pertencem, de qualquer mês. Os voos pagos meses antes também contam.",
                            "Create a trip and pick the transactions that belong to it, from any month. Flights paid months earlier count too."
                        ),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = FinflowTextSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        if (state.isLoaded) {
            item(key = "globe") {
                TripGlobeSection(
                    travel = state.travel,
                    trips = state.trips,
                    onOpenTrip = { viewModel.openTrip(it) },
                    onToggleVisited = viewModel::toggleVisited,
                    onSetVisited = viewModel::setVisited
                )
            }
        }

        items(state.trips, key = { it.trip.id }) { item ->
            TripBlock(
                item = item,
                colors = BlockPalette.byIndex(tripIndex[item.trip.id] ?: 0),
                share = if (totalCents > 0L) item.summary.totalCents.toFloat() / totalCents else 0f,
                onClick = { viewModel.openTrip(item.trip.id) }
            )
        }

        if (state.comparison.size >= 2) {
            item {
                BlockSection(
                    tr("Comparar viagens", "Compare trips"),
                    Modifier.padding(top = 18.dp),
                    trailing = tr("por dia, só durante", "per day, during only")
                )
            }
            val maxPerDay = state.comparison.maxOf { it.duringPerDayCents ?: 0L }.coerceAtLeast(1L)
            items(state.comparison, key = { "compare-${it.tripId}" }) { row ->
                TripComparison(row, maxPerDay, BlockPalette.byIndex(tripIndex[row.tripId] ?: 0)) { viewModel.openTrip(row.tripId) }
            }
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
            },
            onNewExpense = { onNewExpense(selected.trip.id) }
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
private fun TripBlock(item: TripWithSummary, colors: BlockColor, share: Float, onClick: () -> Unit) {
    val isPrivacy = LocalPrivacyMode.current
    val s = item.summary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = (88 + share.coerceIn(0f, 1f) * 90).dp)
            .clip(FinflowShapes.Card)
            .background(colors.container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "${item.trip.emoji} ${item.trip.name}".trim(),
                fontSize = 24.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                color = colors.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(MoneyCents.formatCents(s.totalCents, isPrivacy), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.content)
        }
        Column(modifier = Modifier.padding(top = 10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tripDateLabel(item.trip, s.firstEpochDay, s.lastEpochDay), fontSize = 14.sp, color = colors.content, modifier = Modifier.weight(1f))
                Text(
                    listOfNotNull(
                        s.days?.let { if (it == 1) tr("1 dia", "1 day") else tr("$it dias", "$it days") },
                        if (s.expenseCount == 1) tr("1 gasto", "1 expense") else tr("${s.expenseCount} gastos", "${s.expenseCount} expenses")
                    ).joinToString(", "),
                    fontSize = 14.sp,
                    color = colors.content
                )
            }
            val top = s.byCategory.take(3).joinToString(", ") { "${it.name} ${MoneyCents.formatPercent(it.percentage, 0)}" }
            val budget = s.budgetUsedPercent?.let { tr("${MoneyCents.formatPercent(it, 0)} do orçamento usado", "${MoneyCents.formatPercent(it, 0)} of budget used") }
            listOfNotNull(top.ifEmpty { null }, budget).forEach {
                Text(it, fontSize = 13.sp, color = colors.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun TripComparison(row: TripComparisonRow, maxPerDay: Long, colors: BlockColor, onClick: () -> Unit) {
    val isPrivacy = LocalPrivacyMode.current
    val perDay = row.duringPerDayCents
    Column(
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(row.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = FinflowTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(
                if (perDay != null) tr("${MoneyCents.formatCents(perDay, isPrivacy)} por dia", "${MoneyCents.formatCents(perDay, isPrivacy)} a day")
                else tr("${MoneyCents.formatCents(row.totalCents, isPrivacy)}, sem datas", "${MoneyCents.formatCents(row.totalCents, isPrivacy)}, no dates"),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = FinflowTextPrimary
            )
        }
        BlockBar((perDay ?: 0L).toFloat() / maxPerDay, colors.container)
        row.topLeafName?.let {
            Text(tr("mais em $it (${MoneyCents.formatPercent(row.topLeafPercent ?: 0.0)})", "most on $it (${MoneyCents.formatPercent(row.topLeafPercent ?: 0.0)})"), fontSize = 13.sp, color = FinflowTextSecondary)
        }
    }
}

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
        start != null && end != null -> "${formatDay(start)} ${tr("a", "to")} ${formatDay(end, withYear = true)}"
        start != null -> tr("desde ${formatDay(start, withYear = true)}", "from ${formatDay(start, withYear = true)}")
        firstExpense != null && lastExpense != null ->
            tr("gastos de ${formatDay(firstExpense)} a ${formatDay(lastExpense, withYear = true)}", "spending ${formatDay(firstExpense)} – ${formatDay(lastExpense, withYear = true)}")
        else -> tr("sem gastos ainda", "no expenses yet")
    }
}
