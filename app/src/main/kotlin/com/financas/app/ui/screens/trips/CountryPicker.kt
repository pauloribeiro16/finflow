package com.financas.app.ui.screens.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.domain.model.Countries
import com.financas.app.domain.model.Country
import com.financas.app.ui.components.BlockDialog
import com.financas.app.ui.components.BlockInput
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import java.text.Collator
import java.text.Normalizer

private fun String.searchable(): String = Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

@Composable
internal fun CountryPickerDialog(
    title: String,
    subtitle: String,
    initial: List<Country>,
    onDismiss: () -> Unit,
    onConfirm: (List<Country>) -> Unit,
    max: Int = Int.MAX_VALUE
) {
    val locale = countryLocale()
    var chosen by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    val sorted = remember(locale) { Countries.all.map { it to it.name(locale) }.sortedWith(compareBy(Collator.getInstance(locale)) { it.second }) }
    val visible = remember(sorted, query) { sorted.filter { query.isBlank() || it.second.searchable().contains(query.trim().searchable()) } }

    BlockDialog(
        title = title,
        onDismiss = onDismiss,
        subtitle = subtitle,
        confirmLabel = tr("Guardar", "Save"),
        onConfirm = { onConfirm(chosen) }
    ) {
        BlockInput(tr("Procurar", "Search"), query, { query = it.take(40) })
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
            items(visible, key = { it.first.iso }) { (country, name) ->
                val isChosen = country in chosen
                val isEnabled = isChosen || chosen.size < max
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(isChosen, enabled = isEnabled, role = Role.Checkbox) { chosen = if (isChosen) chosen - country else chosen + country },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(country.flag, fontSize = 20.sp)
                    Text(name, fontSize = 16.sp, fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal, color = if (isEnabled) FinflowTextPrimary else FinflowTextSecondary, modifier = Modifier.weight(1f))
                    if (isChosen) Icon(Icons.Outlined.Check, contentDescription = null, tint = FinflowTextPrimary)
                }
            }
        }
    }
}
