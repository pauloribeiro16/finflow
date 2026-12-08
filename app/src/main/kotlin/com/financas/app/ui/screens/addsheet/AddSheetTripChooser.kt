package com.financas.app.ui.screens.addsheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.TripEntity
import com.financas.app.ui.theme.FinflowAmber
import com.financas.app.ui.theme.FinflowPrimary
import com.financas.app.ui.theme.FinflowSurfaceContainerLow
import com.financas.app.ui.theme.FinflowTextMuted
import com.financas.app.ui.theme.FinflowTextPrimary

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
    val selected = trips.firstOrNull { it.id == selectedTripId }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FinflowSurfaceContainerLow)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                imageVector = Icons.Default.Flight,
                contentDescription = null,
                tint = if (selected != null) FinflowPrimary else FinflowTextMuted,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(tr("Viagem", "Trip"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
                Text(
                    text = when {
                        selected != null -> "${selected.emoji} ${selected.name}".trim()
                        suggested.isNotEmpty() -> tr("Nenhuma · a data cai numa viagem, escolhe se for o caso", "None · the date falls in a trip, pick it if it belongs")
                        else -> tr("Nenhuma", "None")
                    },
                    fontSize = 11.sp,
                    color = FinflowTextMuted
                )
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TripChip(tr("Nenhuma", "None"), isSelected = selectedTripId == null, isSuggested = false) { onSelect(null) }
            options.forEach { trip ->
                TripChip(
                    label = "${trip.emoji} ${trip.name}".trim(),
                    isSelected = trip.id == selectedTripId,
                    isSuggested = trip.id in suggestedIds
                ) { onSelect(trip.id) }
            }
        }
    }
}

@Composable
private fun TripChip(label: String, isSelected: Boolean, isSuggested: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (isSelected) FinflowPrimary else Color.Transparent)
            .then(
                if (!isSelected) {
                    Modifier.border(BorderStroke(1.dp, if (isSuggested) FinflowAmber else FinflowTextMuted.copy(alpha = 0.4f)), shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (isSelected) Color.White else FinflowTextPrimary,
            maxLines = 1
        )
        if (isSuggested && !isSelected) {
            Text(tr("sugerida", "suggested"), fontSize = 10.sp, color = FinflowAmber)
        }
    }
}
