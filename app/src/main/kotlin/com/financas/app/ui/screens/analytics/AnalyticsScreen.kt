package com.financas.app.ui.screens.analytics

import com.financas.app.ui.motion.monthPassage
import com.financas.app.ui.motion.tabPassage
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.Transaction
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.seed.DefaultSeed
import com.financas.app.domain.model.MoneyCents
import com.financas.app.ui.components.BlockSegmented
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalAppStrings
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.DarkBackground
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import com.financas.app.ui.util.shareText
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel,
    onGlobalMonthChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tripsContent: @Composable () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Separadores: Mês | Ano | Viagens
        val coroutineScope = rememberCoroutineScope()
        val lensPagerState = rememberPagerState(
            initialPage = AnalyticsLens.entries.indexOf(uiState.activeLens).coerceAtLeast(0),
            pageCount = { AnalyticsLens.entries.size }
        )

        LaunchedEffect(lensPagerState) {
            snapshotFlow { lensPagerState.currentPage }.collect { page ->
                val lens = AnalyticsLens.entries[page]
                if (lens != uiState.activeLens) {
                    viewModel.setActiveLens(lens)
                }
            }
        }

        LaunchedEffect(uiState.activeLens) {
            val targetIndex = AnalyticsLens.entries.indexOf(uiState.activeLens)
            val settledIndex = if (lensPagerState.isScrollInProgress) {
                lensPagerState.targetPage
            } else {
                lensPagerState.currentPage
            }
            if (targetIndex != settledIndex) {
                lensPagerState.animateScrollToPage(targetIndex)
            }
        }

        BlockSegmented(
            options = AnalyticsLens.entries.map { it to it.localizedLabel(strings) },
            selected = uiState.activeLens,
            onSelect = { lens ->
                coroutineScope.launch { lensPagerState.animateScrollToPage(AnalyticsLens.entries.indexOf(lens)) }
            },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        // Active Lens View Content with Swipeable Pager
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            HorizontalPager(
                state = lensPagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                Box(Modifier.fillMaxSize().tabPassage { page - lensPagerState.currentPage - lensPagerState.currentPageOffsetFraction }
                    .monthPassage(if (AnalyticsLens.entries[page] == AnalyticsLens.MES) uiState.selectedYearMonth else 0)) {
                    when (AnalyticsLens.entries[page]) {
                        AnalyticsLens.MES -> {
                            MonthView(
                                uiState = uiState,
                                onSelectParentCategory = { viewModel.selectParentCategory(it) },
                                onSelectBaseline = { viewModel.setComparisonBaseline(it) },
                                onSelectDay = { viewModel.selectCalendarDay(it) },
                                onToggleDisplay = { viewModel.toggleDisplayMode() },
                                onShare = {
                                    shareText(
                                        context = context,
                                        text = viewModel.buildMonthlyReport(),
                                        title = "relatorio_financas_${System.currentTimeMillis()}.txt",
                                        mimeType = "text/plain"
                                    )
                                }
                            )
                        }
                        AnalyticsLens.ANO -> {
                            YearView(
                                uiState = uiState,
                                onSelectMonth = { ym -> viewModel.selectAnnualMonth(ym) },
                                onOpenMonthInDetail = { ym ->
                                    onGlobalMonthChanged(ym)
                                    viewModel.setActiveLens(AnalyticsLens.MES)
                                },
                                onSelectCategory = { viewModel.selectAnnualCategory(it) },
                                onSelectSubcategory = { viewModel.selectAnnualSubcategory(it) },
                                onSelectTrendMonth = { viewModel.selectEvolutionMonth(it) },
                                onSelectTrendCategory = { viewModel.selectEvolutionCategory(it) },
                                onToggleDisplay = { viewModel.toggleDisplayMode() },
                                onShare = {
                                    shareText(
                                        context = context,
                                        text = viewModel.buildMonthlyReport(),
                                        title = "relatorio_financas_${System.currentTimeMillis()}.txt",
                                        mimeType = "text/plain"
                                    )
                                }
                            )
                        }
                        AnalyticsLens.VIAGENS -> tripsContent()
                    }
                }
            }
        }
    }
}

@Composable
internal fun DisplayAndShareActions(uiState: AnalyticsUiState, onToggleDisplay: () -> Unit, onShare: () -> Unit) {
    val showsPercent = uiState.displayMode == DisplayMode.INCOME_PERCENTAGE
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onToggleDisplay) {
            Text(
                if (showsPercent) tr("% do que recebo", "% of income") else tr("Em euros", "In euros"),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = FinflowTextPrimary
            )
        }
        IconButton(onClick = onShare) {
            Icon(Icons.Outlined.Share, contentDescription = tr("Partilhar relatório", "Share report"), tint = FinflowTextPrimary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun DiscriminatedTransactionRow(
    transaction: TransactionEntity,
    categoryName: String?,
    modifier: Modifier = Modifier,
    color: Color = FinflowTextPrimary
) {
    val language = LocalAppLanguage.current
    val date = LocalDate.ofEpochDay(transaction.epochDay)
        .format(DateTimeFormatter.ofPattern(if (language == AppLanguage.EN) "MMM d" else "d MMM", language.locale))
        .replace(".", "")
    val isExpense = transaction.type.equals("EXPENSE", ignoreCase = true)
    val isPrivacyMode = LocalPrivacyMode.current
    val details = listOfNotNull(
        date,
        transaction.contextTag.takeIf { it.isNotBlank() }?.let { tag ->
            CategoryTranslator.translateContext(DefaultSeed.CONTEXTS.firstOrNull { it.tag == tag }?.label ?: tag, language)
        },
        tr("fixo", "fixed").takeIf { transaction.isFixed }
    ).joinToString(", ")
    Row(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                transaction.merchant.ifEmpty { categoryName ?: tr("Movimento", "Transaction") },
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(details, fontSize = 13.sp, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            (if (isPrivacyMode) "" else if (isExpense) "−" else "+") + MoneyCents.formatCents(transaction.amountCents, isPrivacyMode),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
internal fun AnalyticsPanel(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
            if (subtitle != null) Text(subtitle, fontSize = 13.sp, lineHeight = 17.sp, color = FinflowTextSecondary)
        }
        content()
    }
}
