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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.seed.DefaultSeed
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.theme.AccentBlue
import com.financas.app.ui.theme.DarkSurface
import com.financas.app.ui.theme.TextPrimary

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
                Text(tr("Filtros", "Filters"), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
                if (uiState.activeFilterCount > 0) {
                    TextButton(onClick = { viewModel.clearFilters() }) {
                        Text(tr("Limpar tudo", "Clear all"), color = AccentBlue)
                    }
                }
            }

            FilterSection(tr("Tipo", "Type")) {
                FlowFilter.entries.forEach { flow ->
                    BlockChip(flowLabel(flow, isEnglish), selected = uiState.flowFilter == flow) { viewModel.onFlowFilterChanged(flow) }
                }
            }

            FilterSection(tr("Categoria", "Category")) {
                parents.forEach { parent ->
                    BlockChip(parent.name, selected = uiState.categoryFilter == parent.id) { viewModel.onCategoryFilterChanged(parent.id) }
                }
            }

            if (trips.isNotEmpty()) {
                FilterSection(tr("Viagem", "Trip")) {
                    trips.forEach { trip ->
                        BlockChip("${trip.emoji} ${trip.name}".trim(), selected = uiState.tripFilter == trip.id) { viewModel.onTripFilterChanged(trip.id) }
                    }
                }
            }

            FilterSection(tr("Contexto", "Context")) {
                DefaultSeed.CONTEXTS.forEach { ctx ->
                    BlockChip(CategoryTranslator.translateContext(ctx.label, language), selected = uiState.contextFilter == ctx.tag) {
                        viewModel.onContextFilterChanged(ctx.tag)
                    }
                }
            }

            FilterSection(tr("Valor", "Amount")) {
                AmountFilter.entries.filter { it != AmountFilter.ANY }.forEach { amount ->
                    BlockChip(amount.label, selected = uiState.amountFilter == amount) { viewModel.onAmountFilterChanged(amount) }
                }
            }

            FilterSection(tr("Meio de pagamento", "Payment method")) {
                DefaultSeed.PAYMENT_METHODS.forEach { pm ->
                    BlockChip(CategoryTranslator.translatePayment(pm.label, language), selected = uiState.methodFilter == pm.code) {
                        viewModel.onMethodFilterChanged(pm.code)
                    }
                }
            }

            BlockButton(
                label = tr("Ver ${uiState.filteredCount} movimentos", "Show ${uiState.filteredCount} entries"),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            content()
        }
    }
}
