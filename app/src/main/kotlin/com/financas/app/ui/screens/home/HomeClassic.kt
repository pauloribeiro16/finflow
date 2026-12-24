package com.financas.app.ui.screens.home

import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import com.financas.app.domain.model.MoneyCents
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockBar
import com.financas.app.ui.components.ShareRows
import com.financas.app.ui.theme.FinflowAmber
import com.financas.app.ui.theme.FinflowAmberLight
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowBorderSubtle
import com.financas.app.ui.theme.FinflowCoral
import com.financas.app.ui.theme.FinflowCoralLight
import com.financas.app.ui.theme.FinflowPrimary
import com.financas.app.ui.theme.FinflowPrimaryLight
import com.financas.app.ui.theme.FinflowPurple
import com.financas.app.ui.theme.FinflowPurpleLight
import com.financas.app.ui.theme.FinflowSecondary
import com.financas.app.ui.theme.FinflowSecondaryLight
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowSky
import com.financas.app.ui.theme.FinflowSkyLight
import com.financas.app.ui.theme.FinflowSurface
import com.financas.app.ui.theme.FinflowSurfaceContainerLow
import com.financas.app.ui.theme.FinflowTextInverse
import com.financas.app.ui.theme.FinflowTextMuted
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary

@Composable
internal fun HomeClassic(features: HomeFeatures) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FinflowBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (features.incomeCents > 0L && features.savingsCents != 0L) {
            val saved = features.savingsCents > 0L
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ClassicBadge(
                    if (saved) tr("${features.money(features.savingsCents)} poupados", "${features.money(features.savingsCents)} saved")
                    else tr("${features.money(-features.savingsCents)} a mais", "${features.money(-features.savingsCents)} overspent"),
                    saved
                )
            }
        }
        if (features.needsNotificationAccess) {
            ClassicBanner(
                title = tr("Ativar deteção MB WAY e bancos", "Enable MB WAY and bank detection"),
                detail = tr("Toca para autorizar a captura automática", "Tap to allow automatic capture"),
                action = tr("Ativar", "Enable"),
                tint = FinflowPrimary,
                container = FinflowPrimaryLight,
                onClick = features.onAllowNotifications
            )
        }
        if (features.uiState.pendingCount > 0) {
            ClassicBanner(
                title = tr("Movimentos pendentes (${features.uiState.pendingCount})", "Pending transactions (${features.uiState.pendingCount})"),
                detail = tr("Despesas detetadas para rever", "Expenses detected for review"),
                action = tr("Rever", "Review"),
                tint = FinflowAmber,
                container = FinflowAmberLight,
                onClick = features.onReviewPending
            )
        }
        ClassicSpendingCard(features)
        ClassicWealthCard(features)
        ClassicCard {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Últimos movimentos", "Latest transactions"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary, modifier = Modifier.weight(1f))
                Text(
                    features.allTransactionsLabel(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = FinflowPrimary,
                    modifier = Modifier.clip(FinflowShapes.Control).clickable(role = Role.Button, onClick = features.onOpenTransactions).padding(horizontal = 6.dp, vertical = 12.dp)
                )
            }
            if (features.transactions.isEmpty()) Text(features.emptyLabel(), fontSize = 13.sp, color = FinflowTextSecondary)
            features.transactions.take(5).forEach { tx ->
                FinflowTransactionRow(
                    transaction = tx,
                    category = features.uiState.categoryMap[tx.categoryId],
                    refundAmountCents = features.uiState.refundsMap[tx.id] ?: 0L,
                    onEdit = { features.onEdit(tx) }
                )
            }
        }
        if (features.categories.isNotEmpty()) {
            ClassicCard {
                Text(tr("Categorias", "Categories"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
                ShareRows(features.categories, features::money, onClick = features.onOpenCategory)
            }
        }
    }
}

@Composable
internal fun ClassicCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(FinflowShapes.Card)
            .background(FinflowSurface)
            .border(1.dp, FinflowBorderSubtle, FinflowShapes.Card)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun ClassicBadge(label: String, isGood: Boolean) {
    Text(
        label,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = if (isGood) FinflowSecondary else FinflowCoral,
        modifier = Modifier
            .clip(FinflowShapes.Card)
            .background(if (isGood) FinflowSecondaryLight else FinflowCoralLight)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun ClassicBanner(title: String, detail: String, action: String, tint: Color, container: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FinflowShapes.Card)
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = FinflowTextPrimary)
            Text(detail, fontSize = 12.sp, color = FinflowTextSecondary)
        }
        Text(
            action,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = FinflowTextInverse,
            modifier = Modifier.clip(FinflowShapes.Control).background(tint).padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun ClassicSpendingCard(features: HomeFeatures) {
    val target = features.targetCents
    val isWithin = target == null || features.expenseCents <= target
    ClassicCard {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Despesas deste mês", "Spending this month"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = FinflowTextMuted, modifier = Modifier.weight(1f))
            if (target != null) ClassicBadge(if (isWithin) tr("Dentro da meta", "Within target") else tr("Teto excedido", "Over the cap"), isWithin)
        }
        BigAmount(features.money(features.expenseCents), size = 36.sp)
        if (target != null) {
            BlockBar(
                fraction = (features.expenseCents.toDouble() / target).toFloat(),
                color = if (isWithin) FinflowPrimary else FinflowCoral,
                height = 8.dp,
                track = FinflowSurfaceContainerLow
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(features.remainingLabel(target), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (isWithin) FinflowTextPrimary else FinflowCoral)
                Text(features.targetLabel(target), fontSize = 12.sp, color = FinflowTextSecondary)
            }
        }
        features.expenseDeltaPercent?.let { delta ->
            Text(
                tr("${if (delta > 0.0) "+" else ""}${MoneyCents.formatPercent(delta)} em relação ao mês anterior", "${if (delta > 0.0) "+" else ""}${MoneyCents.formatPercent(delta)} compared with last month"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (delta <= 0.0) FinflowSecondary else FinflowCoral
            )
        }
        if (features.incomeCents > 0L) {
            Text(tr("Recebido ${features.money(features.incomeCents)}", "Received ${features.money(features.incomeCents)}"), fontSize = 12.sp, color = FinflowTextSecondary)
        }
    }
}

@Composable
private fun ClassicWealthCard(features: HomeFeatures) {
    val portfolio = features.uiState.portfolioSummary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FinflowShapes.Card)
            .background(FinflowSurface)
            .border(1.dp, FinflowBorderSubtle, FinflowShapes.Card)
            .clickable(role = Role.Button, onClick = features.onOpenWealth)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tr("Património", "Wealth"), fontSize = 12.sp, color = FinflowTextSecondary)
            Text(features.money(portfolio.totalCurrentValueCents), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
        }
        features.wealthGain()?.let {
            Text(it, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = if (portfolio.totalProfitLossCents >= 0L) FinflowSecondary else FinflowCoral)
        }
        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = tr("Ver património", "View wealth"), tint = FinflowTextMuted, modifier = Modifier.size(16.dp))
    }
}

@Composable
internal fun ClassicTransactionRow(
    title: String,
    details: String,
    amount: String,
    context: String,
    isExpense: Boolean,
    isTransfer: Boolean,
    rootCategoryId: String?,
    onEdit: (() -> Unit)?
) {
    val icon = when (rootCategoryId) {
        "exp_food" -> Icons.Outlined.Restaurant
        "exp_transport" -> Icons.Outlined.DirectionsCar
        "exp_housing" -> Icons.Outlined.Home
        "exp_health" -> Icons.Outlined.LocalHospital
        else -> Icons.Outlined.ShoppingBag
    }
    val (container, tint) = when {
        !isExpense && !isTransfer -> FinflowSecondaryLight to FinflowSecondary
        rootCategoryId == "exp_food" -> FinflowAmberLight to FinflowAmber
        rootCategoryId == "exp_transport" -> FinflowSkyLight to FinflowSky
        rootCategoryId == "exp_housing" -> FinflowPurpleLight to FinflowPurple
        rootCategoryId == "exp_health" -> FinflowCoralLight to FinflowCoral
        else -> FinflowSurfaceContainerLow to FinflowPrimary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FinflowShapes.Card)
            .then(if (onEdit != null) Modifier.clickable(onClickLabel = tr("Editar", "Edit"), onClick = onEdit) else Modifier)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).clip(FinflowShapes.Card).background(container), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(details, fontSize = 12.sp, color = FinflowTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(amount, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (isExpense || isTransfer) FinflowTextPrimary else FinflowSecondary, maxLines = 1)
            Text(context, fontSize = 11.sp, color = FinflowTextMuted, maxLines = 1)
        }
    }
}
