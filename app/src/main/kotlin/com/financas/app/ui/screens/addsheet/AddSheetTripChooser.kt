package com.financas.app.ui.screens.addsheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.TripEntity
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockChipRow
import com.financas.app.ui.components.BlockLabel
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.FinflowTheme
import com.financas.app.ui.components.dashedOutline

@Composable
internal fun AddSheetTripChooser(
    trips: List<TripEntity>,
    suggested: List<TripEntity>,
    selectedTripId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val suggestedIds = suggested.map { it.id }.toSet()
    val options = suggested + trips.filter { it.id !in suggestedIds && (!it.archived || it.id == selectedTripId) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BlockLabel(
            text = tr("Viagem", "Trip"),
            hint = if (suggested.isNotEmpty() && selectedTripId == null) tr("a data cai numa viagem", "the date falls in a trip") else null
        )
        BlockChipRow {
            BlockChip(tr("Nenhuma", "None"), selected = selectedTripId == null) { onSelect(null) }
            options.forEach { trip ->
                val isSelected = trip.id == selectedTripId
                val isSuggested = trip.id in suggestedIds && !isSelected
                val name = "${trip.emoji} ${trip.name}".trim()
                if (isSuggested) {
                    BlockChip(
                        label = tr("$name, sugerida", "$name, suggested"),
                        colors = BlockColor(Color.Transparent, FinflowTheme.colors.textPrimary),
                        modifier = Modifier.dashedOutline(FinflowTheme.colors.textSecondary)
                    ) { onSelect(trip.id) }
                } else {
                    BlockChip(name, selected = isSelected) { onSelect(trip.id) }
                }
            }
        }
    }
}
