package com.financas.app.ui.navigation

import androidx.compose.ui.draw.scale
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.ui.i18n.LocalAppStrings
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowBorderSubtle
import com.financas.app.ui.theme.FinflowPrimary
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowSurface
import com.financas.app.ui.theme.FinflowTextMuted
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTheme
import com.financas.app.ui.theme.LevelDepthColors
import com.financas.app.ui.theme.LevelNavColor

internal data class NavEntry(val tab: NavTab, val label: String, val icon: ImageVector, val classicIcon: ImageVector)

@Composable
internal fun navEntries(): List<NavEntry> {
    val strings = LocalAppStrings.current
    return listOf(
        NavEntry(NavTab.HOME, strings.navHome, Icons.Outlined.Home, Icons.Outlined.GridView),
        NavEntry(NavTab.TRANSACTIONS, strings.navTransactions, Icons.AutoMirrored.Outlined.List, Icons.AutoMirrored.Outlined.ReceiptLong),
        NavEntry(NavTab.ANALYTICS, strings.navAnalytics, Icons.Outlined.BarChart, Icons.Outlined.PieChart),
        NavEntry(NavTab.BUDGETS, strings.navWealth, Icons.Outlined.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
    )
}

@Composable
internal fun ClassicNavBar(selectedTab: NavTab, onSelectTab: (NavTab) -> Unit, onAddClick: () -> Unit) {
    val entries = navEntries()
    Column(Modifier.fillMaxWidth().background(FinflowSurface).navigationBarsPadding()) {
        HorizontalDivider(color = FinflowBorderSubtle)
        Row(Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            entries.take(2).forEach { ClassicNavItem(it, it.tab == selectedTab) { onSelectTab(it.tab) } }
            RoundAddButton(46.dp, FinflowTheme.colors.primaryContainer, Color.White, onAddClick, Modifier.weight(1f))
            entries.drop(2).forEach { ClassicNavItem(it, it.tab == selectedTab) { onSelectTab(it.tab) } }
        }
    }
}

@Composable
private fun RowScope.ClassicNavItem(entry: NavEntry, isSelected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (isSelected) 1.15f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "navScale")
    val color = if (isSelected) FinflowPrimary else FinflowTextMuted
    LabelledNavItem(
        entry.label,
        entry.classicIcon,
        color,
        isSelected,
        onClick,
        Modifier.clip(FinflowShapes.Control).background(if (isSelected) FinflowPrimary.copy(alpha = 0.12f) else Color.Transparent),
        Modifier.scale(scale)
    )
}

@Composable
internal fun StatementNavBar(selectedTab: NavTab, onSelectTab: (NavTab) -> Unit, onAddClick: () -> Unit) {
    val entries = navEntries()
    val accent = BlockPalette.Tomato
    Column(Modifier.fillMaxWidth().background(FinflowBackground).navigationBarsPadding()) {
        HorizontalDivider(thickness = 1.5.dp, color = FinflowTextPrimary)
        Row(Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            entries.take(2).forEach { StatementNavItem(it, it.tab == selectedTab) { onSelectTab(it.tab) } }
            RoundAddButton(52.dp, accent.container, accent.content, onAddClick, Modifier.width(64.dp))
            entries.drop(2).forEach { StatementNavItem(it, it.tab == selectedTab) { onSelectTab(it.tab) } }
        }
    }
}

@Composable
private fun RowScope.StatementNavItem(entry: NavEntry, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 52.dp)
            .semantics { selected = isSelected }
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            entry.label,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
            textDecoration = if (isSelected) TextDecoration.Underline else null,
            color = if (isSelected) FinflowTextPrimary else FinflowTextMuted,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
internal fun LevelNavBar(selectedTab: NavTab, onSelectTab: (NavTab) -> Unit, onAddClick: () -> Unit) {
    val entries = navEntries()
    val accent = BlockPalette.Tomato
    Row(
        Modifier.fillMaxWidth().background(LevelNavColor).navigationBarsPadding().height(80.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        entries.take(2).forEach { LevelNavItem(it, it.tab == selectedTab) { onSelectTab(it.tab) } }
        RoundAddButton(58.dp, accent.container, accent.content, onAddClick, Modifier.width(70.dp))
        entries.drop(2).forEach { LevelNavItem(it, it.tab == selectedTab) { onSelectTab(it.tab) } }
    }
}

@Composable
private fun RowScope.LevelNavItem(entry: NavEntry, isSelected: Boolean, onClick: () -> Unit) {
    LabelledNavItem(entry.label, entry.icon, if (isSelected) Color.White else LevelDepthColors.textMuted, isSelected, onClick)
}

@Composable
private fun RowScope.LabelledNavItem(
    label: String,
    icon: ImageVector,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    container: Modifier = Modifier,
    iconModifier: Modifier = Modifier
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .then(container)
            .heightIn(min = 52.dp)
            .semantics { selected = isSelected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = iconModifier.size(22.dp))
        Text(label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = color, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun RoundAddButton(size: Dp, container: Color, content: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(size).clip(CircleShape).background(container).clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Add, contentDescription = tr("Novo movimento", "New transaction"), tint = content, modifier = Modifier.size(28.dp))
        }
    }
}
