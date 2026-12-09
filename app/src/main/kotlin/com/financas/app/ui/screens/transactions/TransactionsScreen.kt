package com.financas.app.ui.screens.transactions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.seed.DefaultSeed
import com.financas.app.domain.model.MoneyCents
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalAppStrings
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.screens.home.TransactionRowItem
import com.financas.app.ui.theme.AccentBlue
import com.financas.app.ui.theme.AccentCoral
import com.financas.app.ui.theme.AccentEmerald
import com.financas.app.ui.theme.DarkBackground
import com.financas.app.ui.theme.DarkBorder
import com.financas.app.ui.theme.DarkSurface
import com.financas.app.ui.theme.DarkSurfaceHighlight
import com.financas.app.ui.theme.DarkSurfaceVariant
import com.financas.app.ui.theme.TextMuted
import com.financas.app.ui.theme.TextPrimary
import com.financas.app.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TransactionsScreen(
    viewModel: TransactionsViewModel,
    onEdit: (TransactionEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var pendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }
    var showFilters by remember { mutableStateOf(false) }
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isPrivacyMode = LocalPrivacyMode.current
    val isEnglish = language == AppLanguage.EN

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Real-Time Search Bar
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = { viewModel.onSearchQueryChanged(it) },
            placeholder = {
                Text(
                    text = strings.searchPlaceholder,
                    fontSize = 13.sp,
                    color = TextMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = strings.search,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = strings.clear,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentBlue,
                unfocusedBorderColor = DarkBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = DarkSurface,
                unfocusedContainerColor = DarkSurface
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Dynamic Filter Summary Card: X movimentos · Total: Y,YY € (Z% do recebido)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${uiState.filteredCount} ${if (isEnglish) "entries" else "movimentos"}",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    AnimatedContent(
                        targetState = if (isPrivacyMode) {
                            MoneyCents.MASKED_STRING
                        } else if (uiState.flowFilter == FlowFilter.ALL) {
                            if (isEnglish) {
                                "Spent: ${MoneyCents.formatCents(uiState.filteredExpenseCents, false)} · " +
                                        "Income: ${MoneyCents.formatCents(uiState.filteredIncomeCents, false)}"
                            } else {
                                "Gasto: ${MoneyCents.formatCents(uiState.filteredExpenseCents, false)} · " +
                                        "Recebido: ${MoneyCents.formatCents(uiState.filteredIncomeCents, false)}"
                            }
                        } else {
                            MoneyCents.formatCents(uiState.filteredTotalCents, false)
                        },
                        transitionSpec = {
                            fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                        },
                        label = "TransactionsSummaryValue"
                    ) { formattedText ->
                        Text(
                            text = formattedText,
                            fontSize = if (uiState.flowFilter == FlowFilter.ALL) 14.sp else 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }

                val showShare = if (uiState.flowFilter == FlowFilter.ALL) {
                    uiState.filteredExpenseCents > 0L && uiState.periodIncomeCents > 0L
                } else {
                    uiState.periodIncomeCents > 0L
                }

                if (showShare) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isEnglish) "Share of Income" else "Peso no Recebido",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                        Text(
                            text = MoneyCents.formatPercent(uiState.filteredIncomeSharePercent),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AccentBlue
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (period in PeriodFilter.entries) {
                FilterCapsule(
                    label = periodLabel(period, isEnglish),
                    isSelected = uiState.periodFilter == period,
                    activeColor = AccentBlue,
                    onClick = { viewModel.onPeriodFilterChanged(period) }
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            val count = uiState.activeFilterCount
            FilterCapsule(
                label = if (count > 0) tr("Filtros · $count", "Filters · $count") else tr("Filtros", "Filters"),
                isSelected = count > 0,
                activeColor = AccentBlue,
                leadingIcon = Icons.Default.Tune,
                onClick = { showFilters = true }
            )
        }

        val activeChips = activeFilterChips(uiState, language, isEnglish, viewModel)
        if (activeChips.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                activeChips.forEach { (label, onRemove) ->
                    RemovableChip(label = label, onRemove = onRemove)
                }
                TextButton(onClick = { viewModel.clearFilters() }) {
                    Text(tr("Limpar", "Clear"), fontSize = 12.sp, color = AccentBlue)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Transaction List Grouped by Date
        val groupedByDate = uiState.filteredTransactions.groupBy { it.epochDay }

        if (uiState.filteredTransactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.emptyTransactionsSearch,
                    fontSize = 13.sp,
                    color = TextMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for ((epochDay, transactions) in groupedByDate) {
                    val date = LocalDate.ofEpochDay(epochDay)
                    val dateHeader = formatEpochHeader(date, language)

                    item(key = "header_$epochDay") {
                        Text(
                            text = dateHeader,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                        )
                    }

                    items(transactions, key = { it.id }) { tx ->
                        TransactionRowItem(
                            transaction = tx,
                            category = uiState.categoryMap[tx.categoryId],
                            parentCategory = uiState.categoryMap[tx.categoryId]?.parentId?.let { uiState.categoryMap[it] },
                            refundAmountCents = uiState.refundsMap[tx.id] ?: 0L,
                            onDelete = { pendingDelete = tx },
                            onEdit = { onEdit(tx) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(60.dp))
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

    pendingDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = DarkSurface,
            title = {
                Text(
                    strings.deleteTransactionTitle,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    strings.deleteTransactionConfirm,
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTransaction(tx)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCoral)
                ) {
                    Text(strings.delete, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(strings.cancel, color = TextSecondary)
                }
            }
        )
    }
}

@Composable
internal fun FilterCapsule(
    label: String,
    isSelected: Boolean,
    activeColor: androidx.compose.ui.graphics.Color,
    leadingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) activeColor.copy(alpha = 0.22f) else DarkSurfaceVariant,
        animationSpec = tween(180),
        label = "filterCapsuleBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) activeColor else DarkBorder,
        animationSpec = tween(180),
        label = "filterCapsuleBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) TextPrimary else TextSecondary,
        animationSpec = tween(180),
        label = "filterCapsuleText"
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "filterCapsuleScale"
    )

    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = textColor, modifier = Modifier.size(14.dp))
            }
            Text(
                text = label,
                fontSize = 12.sp,
                color = textColor,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun RemovableChip(label: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(AccentBlue.copy(alpha = 0.18f))
            .border(1.dp, AccentBlue.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .clickable(onClick = onRemove)
            .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, fontSize = 12.sp, color = TextPrimary, maxLines = 1)
        Icon(Icons.Default.Close, contentDescription = tr("Tirar filtro", "Remove filter"), tint = TextSecondary, modifier = Modifier.size(14.dp))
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
            val prefix = if (isEnglish) "Today · " else "Hoje · "
            val pat = if (isEnglish) "MMMM d" else "d 'de' MMMM"
            prefix + date.format(DateTimeFormatter.ofPattern(pat, locale))
        }
        date == today.minusDays(1) -> {
            val prefix = if (isEnglish) "Yesterday · " else "Ontem · "
            val pat = if (isEnglish) "MMMM d" else "d 'de' MMMM"
            prefix + date.format(DateTimeFormatter.ofPattern(pat, locale))
        }
        else -> {
            val pat = if (isEnglish) "EEEE, MMMM d, yyyy" else "EEEE, d 'de' MMMM yyyy"
            date.format(DateTimeFormatter.ofPattern(pat, locale))
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        }
    }
}
