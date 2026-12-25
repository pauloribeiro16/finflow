package com.financas.app.ui.screens.transactions

import com.financas.app.ui.motion.monthPassage
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.seed.DefaultSeed
import com.financas.app.domain.model.MoneyCents
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockChipRow
import com.financas.app.ui.components.BlockEmpty
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.components.BlockTextField
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalAppStrings
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.screens.home.FinflowTransactionRow
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.DarkBackground
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.TextPrimary
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TransactionsScreen(
    viewModel: TransactionsViewModel,
    onEdit: (TransactionEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var showFilters by remember { mutableStateOf(false) }
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isPrivacyMode = LocalPrivacyMode.current
    val isEnglish = language == AppLanguage.EN

    val groupedByDate = uiState.filteredTransactions.groupBy { it.epochDay }
    val activeChips = activeFilterChips(uiState, language, isEnglish, viewModel)

    Column(modifier = modifier.fillMaxSize().background(DarkBackground).padding(horizontal = 16.dp)) {
        BlockTextField(
            value = uiState.searchQuery,
            onValueChange = { viewModel.onSearchQueryChanged(it) },
            placeholder = strings.searchPlaceholder,
            search = true
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PeriodFilter.entries.forEach { period ->
                BlockChip(periodLabel(period, isEnglish), selected = uiState.periodFilter == period) { viewModel.onPeriodFilterChanged(period) }
            }
            Spacer(Modifier.weight(1f))
            val count = uiState.activeFilterCount
            BlockChip(
                label = if (count > 0) tr("Filtros, $count", "Filters, $count") else tr("Filtros", "Filters"),
                leading = Icons.Outlined.FilterList
            ) { showFilters = true }
        }
        if (activeChips.isNotEmpty()) {
            BlockChipRow(Modifier.padding(top = 6.dp)) {
                activeChips.forEach { (label, onRemove) -> BlockChip(label, removable = true, onClick = onRemove) }
                TextButton(onClick = { viewModel.clearFilters() }) {
                    Text(tr("Limpar", "Clear"), fontSize = 14.sp, color = TextPrimary)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(top = 8.dp).monthPassage(uiState.currentYearMonth),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item(key = "summary") { TransactionsSummary(uiState, isPrivacyMode) }
            if (uiState.filteredTransactions.isEmpty()) {
                item(key = "empty") { BlockEmpty(strings.emptyTransactionsSearch, Modifier.padding(top = 8.dp)) }
            }
            groupedByDate.forEach { (epochDay, transactions) ->
                item(key = "header_$epochDay") {
                    val spent = transactions
                        .filter { it.type.equals("EXPENSE", ignoreCase = true) }
                        .sumOf { (it.amountCents - (uiState.refundsMap[it.id] ?: 0L)).coerceAtLeast(0L) }
                    BlockSection(
                        title = formatEpochHeader(LocalDate.ofEpochDay(epochDay), language),
                        trailing = if (spent > 0L) MoneyCents.formatCents(spent, isPrivacyMode) else null,
                        modifier = Modifier.padding(top = 16.dp, bottom = 2.dp)
                    )
                }
                items(transactions, key = { it.id }) { tx ->
                    FinflowTransactionRow(
                        transaction = tx,
                        category = uiState.categoryMap[tx.categoryId],
                        refundAmountCents = uiState.refundsMap[tx.id] ?: 0L,
                        showDate = false,
                        onEdit = { onEdit(tx) }
                    )
                }
            }
        }
    }

    if (showFilters) {
        TransactionFiltersSheet(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { showFilters = false }
        )
    }
}

@Composable
private fun TransactionsSummary(uiState: TransactionsUiState, isPrivacyMode: Boolean) {
    val showsAll = uiState.flowFilter == FlowFilter.ALL
    val colors = if (uiState.flowFilter == FlowFilter.INCOMES) BlockPalette.Mint else BlockPalette.Tomato
    val total = if (showsAll) uiState.filteredExpenseCents else uiState.filteredTotalCents
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FinflowShapes.Card)
            .background(colors.container)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                tr("${uiState.filteredCount} movimentos", "${uiState.filteredCount} entries") + if (showsAll) tr(", gasto", ", spent") else "",
                fontSize = 14.sp,
                color = colors.content
            )
            BigAmount(MoneyCents.formatCents(total, isPrivacyMode), size = 28.sp, color = colors.content)
            if (showsAll && uiState.filteredIncomeCents > 0L) {
                Text(
                    tr("Recebido ${MoneyCents.formatCents(uiState.filteredIncomeCents, isPrivacyMode)}", "Received ${MoneyCents.formatCents(uiState.filteredIncomeCents, isPrivacyMode)}"),
                    fontSize = 14.sp,
                    color = colors.content
                )
            }
        }
        if (uiState.periodIncomeCents > 0L && (!showsAll || uiState.filteredExpenseCents > 0L)) {
            Column(horizontalAlignment = Alignment.End) {
                Text(tr("do que recebeste", "of your income"), fontSize = 14.sp, color = colors.content)
                Text(MoneyCents.formatPercent(uiState.filteredIncomeSharePercent), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.content)
            }
        }
    }
}

internal fun periodLabel(period: PeriodFilter, isEnglish: Boolean): String = when (period) {
    PeriodFilter.CURRENT_MONTH -> if (isEnglish) "Month" else "Mês"
    PeriodFilter.YEAR -> if (isEnglish) "Year" else "Ano"
    PeriodFilter.ALL -> if (isEnglish) "All" else "Tudo"
}

internal fun flowLabel(flow: FlowFilter, isEnglish: Boolean): String = when (flow) {
    FlowFilter.ALL -> if (isEnglish) "All" else "Todos"
    FlowFilter.FIXED -> if (isEnglish) "Fixed" else "Fixos"
    FlowFilter.VARIABLE -> if (isEnglish) "Variable" else "Variáveis"
    FlowFilter.INCOMES -> if (isEnglish) "Income" else "Receitas"
}

private fun activeFilterChips(
    state: TransactionsUiState,
    language: AppLanguage,
    isEnglish: Boolean,
    viewModel: TransactionsViewModel
): List<Pair<String, () -> Unit>> = buildList {
    if (state.flowFilter != FlowFilter.ALL) {
        add(flowLabel(state.flowFilter, isEnglish) to { viewModel.onFlowFilterChanged(FlowFilter.ALL) })
    }
    state.contextFilter?.let { tag ->
        val label = DefaultSeed.CONTEXTS.firstOrNull { it.tag == tag }?.label?.let { CategoryTranslator.translateContext(it, language) } ?: tag
        add(label to { viewModel.onContextFilterChanged(tag) })
    }
    state.methodFilter?.let { code ->
        val label = DefaultSeed.PAYMENT_METHODS.firstOrNull { it.code == code }?.label?.let { CategoryTranslator.translatePayment(it, language) } ?: code
        add(label to { viewModel.onMethodFilterChanged(code) })
    }
    if (state.amountFilter != AmountFilter.ANY) {
        val amount = state.amountFilter
        add(amount.label to { viewModel.onAmountFilterChanged(amount) })
    }
    state.categoryFilter?.let { id ->
        add((state.categoryMap[id]?.name ?: id) to { viewModel.onCategoryFilterChanged(id) })
    }
    state.tripFilter?.let { id ->
        val trip = state.trips.firstOrNull { it.id == id }
        add((trip?.let { "${it.emoji} ${it.name}".trim() } ?: id) to { viewModel.onTripFilterChanged(id) })
    }
}

private fun formatEpochHeader(date: LocalDate, language: AppLanguage): String {
    val today = LocalDate.now()
    val isEnglish = language == AppLanguage.EN
    val locale = language.locale
    return when {
        date == today -> {
            val prefix = if (isEnglish) "Today, " else "Hoje, "
            val pat = if (isEnglish) "MMMM d" else "d 'de' MMMM"
            prefix + date.format(DateTimeFormatter.ofPattern(pat, locale))
        }
        date == today.minusDays(1) -> {
            val prefix = if (isEnglish) "Yesterday, " else "Ontem, "
            val pat = if (isEnglish) "MMMM d" else "d 'de' MMMM"
            prefix + date.format(DateTimeFormatter.ofPattern(pat, locale))
        }
        else -> {
            val base = if (isEnglish) "EEEE, MMMM d" else "EEEE, d 'de' MMMM"
            val pat = if (date.year == today.year) base else "$base yyyy"
            date.format(DateTimeFormatter.ofPattern(pat, locale))
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        }
    }
}
