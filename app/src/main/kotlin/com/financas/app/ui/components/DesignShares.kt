package com.financas.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.domain.model.AppDesign
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowTheme
import com.financas.app.ui.theme.LocalAppDesign

data class ShareItem(
    val key: String?,
    val label: String,
    val valueCents: Long,
    val colors: BlockColor,
    val detail: String? = null,
    val trailing: String? = null,
    val baselineCents: Long? = null,
    val valueText: String? = null
)

@Composable
fun ShareRows(
    items: List<ShareItem>,
    formatValue: (Long) -> String,
    modifier: Modifier = Modifier,
    selectedKey: String? = null,
    onClick: ((String?) -> Unit)? = null,
    expanded: @Composable (String?) -> Unit = {}
) {
    val max = (items.maxOfOrNull { it.valueCents } ?: 0L).coerceAtLeast(1L)
    val isStatement = LocalAppDesign.current == AppDesign.STATEMENT
    Column(modifier.fillMaxWidth()) {
        items.forEach { item ->
            val isSelected = item.key != null && item.key == selectedKey
            val fraction by animateFloatAsState((item.valueCents.toFloat() / max).coerceIn(0f, 1f), label = "share")
            val click = Modifier
                .fillMaxWidth()
                .semantics { selected = isSelected }
                .then(if (onClick != null) Modifier.clickable(role = Role.Button) { onClick(item.key) } else Modifier)
            if (isStatement) StatementShareRow(item, fraction, isSelected, formatValue, click) else ClassicShareRow(item, fraction, formatValue, click)
            if (isSelected) expanded(item.key)
            HorizontalDivider(color = FinflowTheme.colors.border)
        }
    }
}

@Composable
private fun StatementShareRow(item: ShareItem, fraction: Float, isSelected: Boolean, formatValue: (Long) -> String, modifier: Modifier) {
    val fill = if (isSelected) BlockPalette.heat(2) else BlockPalette.heat(1)
    Row(
        modifier = modifier
            .heightIn(min = 60.dp)
            .drawBehind { drawRect(fill.container, size = size.copy(width = size.width * fraction * 0.93f)) }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.label, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = FinflowTheme.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (item.detail != null) Text(item.detail, fontSize = 13.sp, color = FinflowTheme.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(item.valueText ?: formatValue(item.valueCents), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = FinflowTheme.colors.textPrimary, maxLines = 1)
            if (item.trailing != null) Text(item.trailing, fontSize = 13.sp, color = FinflowTheme.colors.textPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun ClassicShareRow(item: ShareItem, fraction: Float, formatValue: (Long) -> String, modifier: Modifier) {
    Column(modifier = modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(item.colors.container))
            Text(item.label, fontSize = 14.sp, color = FinflowTheme.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(item.valueText ?: formatValue(item.valueCents), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = FinflowTheme.colors.textPrimary)
        }
        BlockBar(fraction, item.colors.container, height = 4.dp, track = FinflowTheme.colors.surfaceContainerLow)
        val detail = listOfNotNull(item.detail, item.trailing).joinToString(", ")
        if (detail.isNotEmpty()) Text(detail, fontSize = 12.sp, color = FinflowTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun LevelTanks(
    items: List<ShareItem>,
    formatValue: (Long) -> String,
    modifier: Modifier = Modifier,
    tankHeight: Dp = 220.dp,
    selectedKey: String? = null,
    onClick: ((String?) -> Unit)? = null
) {
    val max = items.maxOfOrNull { maxOf(it.valueCents, it.baselineCents ?: 0L) }?.coerceAtLeast(1L) ?: 1L
    val water = if (FinflowTheme.colors.isDark) FinflowTheme.colors.primary else BlockPalette.Plum.container
    val waterSelected = BlockPalette.Tomato.container
    val mark = FinflowTheme.colors.coral
    val markLabel = tr("antes", "before")
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            val isSelected = item.key != null && item.key == selectedKey
            val level by animateDpAsState(tankHeight * (item.valueCents.toFloat() / max * 0.94f).coerceIn(0f, 1f), label = "tankLevel")
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics { selected = isSelected }
                    .then(
                        if (onClick != null) {
                            Modifier.clickable(
                                role = Role.Button,
                                onClickLabel = item.baselineCents?.let { "$markLabel ${formatValue(it)}" }
                            ) { onClick(item.key) }
                        } else Modifier
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(item.valueText ?: formatValue(item.valueCents), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FinflowTheme.colors.textPrimary, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                Box(
                    modifier = Modifier
                        .widthIn(max = 52.dp)
                        .fillMaxWidth()
                        .height(tankHeight)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FinflowTheme.colors.surfaceContainerLow),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(Modifier.fillMaxWidth().height(level).background(if (isSelected) waterSelected else water))
                    item.baselineCents?.takeIf { it > 0L }?.let {
                        val rise = tankHeight * (it.toFloat() / max * 0.94f).coerceIn(0f, 1f)
                        Box(Modifier.fillMaxWidth().offset(y = -rise).height(3.dp).background(mark))
                    }
                }
                Text(
                    item.label,
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    color = FinflowTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
