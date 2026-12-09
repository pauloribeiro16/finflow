package com.financas.app.ui.screens.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.seed.DefaultSeed
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.theme.AccentBlue
import com.financas.app.ui.theme.DarkSurface
import com.financas.app.ui.theme.TextPrimary
import com.financas.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun TransactionFiltersSheet(
    uiState: TransactionsUiState,
    viewModel: TransactionsViewModel,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val isEnglish = language == AppLanguage.EN
    val parents = uiState.categoryMap.values
        .filter { it.parentId == null && it.type.equals("EXPENSE", ignoreCase = true) }
        .sortedBy { it.sortOrder }
    val trips = uiState.trips.filter { !it.archived || it.id == uiState.tripFilter }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DarkSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Filtros", "Filters"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
                if (uiState.activeFilterCount > 0) {
                    TextButton(onClick = { viewModel.clearFilters() }) {
                        Text(tr("Limpar tudo", "Clear all"), color = AccentBlue)
                    }
                }
            }

            FilterSection(tr("Tipo", "Type")) {
                FlowFilter.entries.forEach { flow ->
                    FilterCapsule(flowLabel(flow, isEnglish), uiState.flowFilter == flow, AccentBlue) { viewModel.onFlowFilterChanged(flow) }
                }
            }

            FilterSection(tr("Categoria", "Category")) {
                parents.forEach { parent ->
                    FilterCapsule(parent.name, uiState.categoryFilter == parent.id, AccentBlue) { viewModel.onCategoryFilterChanged(parent.id) }
                }
            }

            if (trips.isNotEmpty()) {
                FilterSection(tr("Viagem", "Trip")) {
                    trips.forEach { trip ->
                        FilterCapsule("${trip.emoji} ${trip.name}".trim(), uiState.tripFilter == trip.id, AccentBlue) { viewModel.onTripFilterChanged(trip.id) }
                    }
                }
            }

            FilterSection(tr("Contexto", "Context")) {
                DefaultSeed.CONTEXTS.forEach { ctx ->
                    FilterCapsule(CategoryTranslator.translateContext(ctx.label, language), uiState.contextFilter == ctx.tag, AccentBlue) {
                        viewModel.onContextFilterChanged(ctx.tag)
                    }
                }
            }

            FilterSection(tr("Valor", "Amount")) {
                AmountFilter.entries.filter { it != AmountFilter.ANY }.forEach { amount ->
                    FilterCapsule(amount.label, uiState.amountFilter == amount, AccentBlue) { viewModel.onAmountFilterChanged(amount) }
                }
            }

            FilterSection(tr("Meio de pagamento", "Payment method")) {
                DefaultSeed.PAYMENT_METHODS.forEach { pm ->
                    FilterCapsule(CategoryTranslator.translatePayment(pm.label, language), uiState.methodFilter == pm.code, AccentBlue) {
                        viewModel.onMethodFilterChanged(pm.code)
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Text(tr("Ver ${uiState.filteredCount} movimentos", "Show ${uiState.filteredCount} entries"), color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            content()
        }
    }
}
