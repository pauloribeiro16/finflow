package com.financas.app.ui.screens.home

import com.financas.app.ui.motion.monthPassage
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.PendingTransactionEntity
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.service.FinancialNotificationListenerService
import com.financas.app.domain.model.AppDesign
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.usecase.HomeTargetResolver
import com.financas.app.ui.components.BlockMarker
import com.financas.app.ui.components.ShareItem
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowSecondary
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import com.financas.app.ui.theme.LocalAppDesign
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToTransactions: (Int) -> Unit = {},
    onNavigateToInvestments: () -> Unit = {},
    onOpenCategory: (String?) -> Unit = {},
    onEdit: (TransactionEntity) -> Unit = {},
    onEditPending: (PendingTransactionEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val summary = uiState.monthlySummary
    val language = LocalAppLanguage.current
    val isPrivacyMode = LocalPrivacyMode.current
    var showPendingSheet by remember { mutableStateOf(false) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var isNotificationAccessGranted by remember {
        mutableStateOf(com.financas.app.data.service.FinancialNotificationListenerService.isNotificationAccessGranted(context))
    }

    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                isNotificationAccessGranted = com.financas.app.data.service.FinancialNotificationListenerService.isNotificationAccessGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val features = HomeFeatures(
        uiState = uiState,
        targetCents = HomeTargetResolver.targetCents(uiState.budgetReport.totalLimitCents, summary.totalIncomeCents),
        transactions = uiState.allMonthTransactions.ifEmpty { uiState.recentTransactions },
        categories = summary.categoryShares.filter { it.amountCents > 0L }.map { share ->
            ShareItem(
                key = share.categoryId,
                label = CategoryTranslator.translateCategory(share.categoryName, language),
                valueCents = share.amountCents,
                colors = BlockPalette.forCategory(share.parentCategoryId ?: share.categoryId)
            )
        },
        needsNotificationAccess = !isNotificationAccessGranted,
        isPrivacyMode = isPrivacyMode,
        onReviewPending = { showPendingSheet = true },
        onAllowNotifications = {
            try {
                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            } catch (_: Exception) {
            }
        },
        onOpenWealth = onNavigateToInvestments,
        onOpenTransactions = { onNavigateToTransactions(uiState.selectedYearMonth) },
        onOpenCategory = onOpenCategory,
        onEdit = onEdit
    )
    Box(Modifier.fillMaxSize().monthPassage(summary.yearMonth)) {
        if (uiState.hasLoadedMonth) when (LocalAppDesign.current) {
            AppDesign.BLOCKS -> HomeBlocks(features)
            AppDesign.CLASSIC -> HomeClassic(features)
            AppDesign.STATEMENT -> HomeStatement(features)
            AppDesign.LEVEL -> HomeLevel(features)
        }
    }

    // Pending review bottom sheet
    if (showPendingSheet) {
        val sheetState = androidx.compose.material3.rememberModalBottomSheetState()
        PendingReviewBottomSheet(
            sheetState = sheetState,
            pendingList = uiState.pendingTransactions,
            categories = uiState.categoryMap,
            onDismiss = { showPendingSheet = false },
            suggestions = uiState.pendingSuggestions,
            trips = uiState.trips,
            investmentAssets = uiState.investmentAssets,
            onConfirm = { pending, cat, ctx, tripId ->
                viewModel.confirmPending(pending, cat, ctx, tripId = tripId)
            },
            onConfirmInvestment = { pending, assetId, categoryId ->
                viewModel.confirmPending(pending, chosenCategoryId = categoryId, investmentAssetId = assetId)
            },
            onEditFull = { pending ->
                showPendingSheet = false
                onEditPending(pending)
            },
            onDiscard = { id ->
                viewModel.discardPending(id)
            },
            onConfirmAll = {
                viewModel.confirmAllPending()
            },
            onUpdatePending = { pending ->
                viewModel.updatePendingItem(pending)
            }
        )
    }
}

@Composable
fun FinflowTransactionRow(
    transaction: TransactionEntity,
    category: CategoryEntity?,
    onEdit: (() -> Unit)?,
    refundAmountCents: Long = 0L,
    showDate: Boolean = true
) {
    val language = LocalAppLanguage.current
    val isEnglish = language == AppLanguage.EN
    val isPrivacyMode = LocalPrivacyMode.current
    val isTransfer = transaction.type.equals("TRANSFER", ignoreCase = true)
    val isExpense = transaction.type.equals("EXPENSE", ignoreCase = true)
    val date = LocalDate.ofEpochDay(transaction.epochDay)
    val today = LocalDate.now()
    val dateLabel = when (date) {
        today -> tr("Hoje", "Today")
        today.minusDays(1) -> tr("Ontem", "Yesterday")
        else -> date.format(DateTimeFormatter.ofPattern(if (isEnglish) "MMM d" else "d MMM", language.locale))
    }
    val categoryName = CategoryTranslator.translateCategory(category?.name ?: tr("Outros", "Other"), language)
    val contextName = CategoryTranslator.translateContext(transaction.contextTag, language)
    val hasRefund = isExpense && refundAmountCents > 0L
    val netCents = if (hasRefund) (transaction.amountCents - refundAmountCents).coerceAtLeast(0L) else transaction.amountCents
    val details = when {
        hasRefund -> tr(
            "${MoneyCents.formatCents(transaction.amountCents, isPrivacyMode)}, reembolso de ${MoneyCents.formatCents(refundAmountCents, isPrivacyMode)}",
            "${MoneyCents.formatCents(transaction.amountCents, isPrivacyMode)}, refund of ${MoneyCents.formatCents(refundAmountCents, isPrivacyMode)}"
        )
        else -> listOfNotNull(dateLabel.takeIf { showDate }, categoryName, contextName.takeIf { it.isNotBlank() }).joinToString(", ")
    }
    val sign = when {
        isPrivacyMode || isTransfer -> ""
        isExpense -> "−"
        else -> "+"
    }

    val amount = sign + MoneyCents.formatCents(netCents, isPrivacyMode)
    if (LocalAppDesign.current == AppDesign.CLASSIC) {
        ClassicTransactionRow(
            title = transaction.merchant.ifEmpty { categoryName },
            details = if (hasRefund) details else listOfNotNull(categoryName, dateLabel.takeIf { showDate }).joinToString(", "),
            amount = amount,
            context = contextName.ifEmpty { tr("Geral", "General") },
            isExpense = isExpense,
            isTransfer = isTransfer,
            rootCategoryId = category?.let { it.parentId ?: it.id },
            onEdit = onEdit
        )
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(FinflowShapes.Chip)
            .then(if (onEdit != null) Modifier.clickable(onClickLabel = tr("Editar", "Edit"), onClick = onEdit) else Modifier)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BlockMarker(if (isExpense) BlockPalette.forCategory(category).container else if (isTransfer) BlockPalette.Stone.container else BlockPalette.Mint.container)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.merchant.ifEmpty { categoryName },
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = FinflowTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(details, fontSize = 13.sp, color = FinflowTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            text = amount,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isExpense || isTransfer) FinflowTextPrimary else FinflowSecondary,
            maxLines = 1
        )
    }
}
