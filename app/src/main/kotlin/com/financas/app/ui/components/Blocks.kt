package com.financas.app.ui.components

import androidx.compose.runtime.key
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.domain.model.AppDesign
import com.financas.app.domain.usecase.TreemapItem
import com.financas.app.domain.usecase.TreemapLayout
import com.financas.app.ui.components.dashedOutline
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTheme
import com.financas.app.ui.theme.LocalAppDesign

@Composable
fun BigAmount(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 44.sp,
    color: Color = FinflowTheme.colors.textPrimary
) {
    val fitted = when {
        text.length > 14 -> size * 0.68f
        text.length > 11 -> size * 0.82f
        else -> size
    }
    Text(
        text = text,
        modifier = modifier,
        fontSize = fitted,
        lineHeight = fitted * 1.1f,
        letterSpacing = fitted * -0.03f,
        fontWeight = when (LocalAppDesign.current) {
            AppDesign.BLOCKS, AppDesign.CLASSIC -> FontWeight.Bold
            AppDesign.STATEMENT, AppDesign.LEVEL -> FontWeight.ExtraBold
        },
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun BlockSection(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    onTrailing: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Text(
                trailing,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (onTrailing != null) FinflowTheme.colors.textPrimary else FinflowTheme.colors.textSecondary,
                modifier = if (onTrailing != null) {
                    Modifier.clip(FinflowShapes.Chip).clickable(onClick = onTrailing).padding(horizontal = 8.dp, vertical = 12.dp)
                } else Modifier
            )
        }
    }
}

@Composable
fun <T> BlockSegmented(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    track: Color = FinflowTheme.colors.surfaceContainerLow,
    active: BlockColor = BlockPalette.Strong,
    content: Color = FinflowTheme.colors.textPrimary
) {
    val design = LocalAppDesign.current
    val activeColors = if (design == AppDesign.STATEMENT) BlockColor(Color.Transparent, content) else active
    Row(
        modifier = when (design) {
            AppDesign.BLOCKS -> modifier.fillMaxWidth().clip(FinflowShapes.Button).background(track).padding(4.dp)
            AppDesign.CLASSIC -> modifier.fillMaxWidth().clip(FinflowShapes.Control).border(1.dp, content.copy(alpha = 0.2f), FinflowShapes.Control).padding(3.dp)
            AppDesign.STATEMENT, AppDesign.LEVEL -> modifier.fillMaxWidth()
        },
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(FinflowShapes.Chip)
                    .background(if (isSelected) activeColors.container else Color.Transparent)
                    .semantics { this.selected = isSelected }
                    .clickable(role = Role.Tab) { onSelect(value) }
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = if (design == AppDesign.STATEMENT) 16.sp else 14.sp,
                    fontWeight = if (design != AppDesign.STATEMENT) FontWeight.SemiBold else if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                    textDecoration = if (design == AppDesign.STATEMENT && isSelected) TextDecoration.Underline else null,
                    color = if (isSelected) activeColors.content else content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun BlockChip(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    leading: ImageVector? = null,
    removable: Boolean = false,
    colors: BlockColor = if (selected) BlockPalette.Strong else BlockPalette.Neutral,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(FinflowShapes.Chip)
            .designFill(colors, FinflowShapes.Chip)
            .semantics { this.selected = selected }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        if (leading != null) Icon(leading, contentDescription = null, tint = colors.content, modifier = Modifier.size(18.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (removable) Icon(Icons.Outlined.Close, contentDescription = tr("Tirar filtro", "Remove filter"), tint = colors.content, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun BlockChipRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun BlockButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: BlockColor = BlockPalette.Tomato,
    leading: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 56.dp,
    fontSize: TextUnit = 17.sp
) {
    Row(
        modifier = modifier
            .heightIn(min = height)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(FinflowShapes.Button)
            .designFill(colors, FinflowShapes.Button)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) Icon(leading, contentDescription = null, tint = colors.content, modifier = Modifier.size(20.dp))
        Text(label, fontSize = fontSize, fontWeight = FontWeight.SemiBold, color = colors.content, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
fun BlockTile(
    title: String,
    value: String,
    colors: BlockColor,
    modifier: Modifier = Modifier,
    titleSize: TextUnit = 13.sp,
    valueSize: TextUnit = 16.sp,
    padding: Dp = 10.dp,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .clip(FinflowShapes.Control)
            .background(colors.container)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(padding),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, fontSize = titleSize, lineHeight = titleSize * 1.2f, fontWeight = FontWeight.Medium, color = colors.content, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (value.isNotEmpty()) {
            Text(value, fontSize = valueSize, lineHeight = valueSize * 1.15f, fontWeight = FontWeight.SemiBold, color = colors.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

data class TreemapEntry(
    val key: String,
    val label: String,
    val valueCents: Long,
    val colors: BlockColor
)

@Composable
fun BlockTreemap(
    entries: List<TreemapEntry>,
    formatValue: (Long) -> String,
    modifier: Modifier = Modifier,
    height: Dp = 300.dp,
    maxItems: Int = 6,
    onClick: ((String?) -> Unit)? = null
) {
    val byKey = remember(entries) { entries.associateBy { it.key } }
    val grouped = remember(entries, maxItems) {
        TreemapLayout.group(entries.map { TreemapItem(it.key, it.valueCents) }, maxItems, 0.035)
    }
    val design = LocalAppDesign.current
    if (height >= 200.dp && design != AppDesign.BLOCKS) {
        val shares = grouped.map { item ->
            val entry = item.key?.let { byKey[it] }
            ShareItem(item.key, entry?.label ?: tr("Outras", "Others"), item.valueCents, entry?.colors ?: BlockPalette.Neutral)
        }
        when (design) {
            AppDesign.LEVEL -> LevelTanks(shares, formatValue, modifier, onClick = onClick)
            else -> ShareRows(shares, formatValue, modifier, onClick = onClick)
        }
        return
    }
    BoxWithConstraints(modifier = modifier.fillMaxWidth().height(height)) {
        val areaWidth = maxWidth.value + 4f
        val areaHeight = maxHeight.value + 4f
        val rects = remember(grouped, areaWidth, areaHeight) {
            TreemapLayout.layout(grouped, areaWidth, areaHeight)
        }
        rects.forEach { rect ->
            val entry = rect.key?.let { byKey[it] }
            val w = (rect.width - 4f).coerceAtLeast(1f)
            val h = (rect.height - 4f).coerceAtLeast(1f)
            val large = w >= 130f && h >= 90f
            val roomy = w >= 64f && h >= 52f
            key(rect.key ?: "") {
                val left by animateDpAsState(rect.left.dp, label = "blockLeft")
                val top by animateDpAsState(rect.top.dp, label = "blockTop")
                val width by animateDpAsState(w.dp, label = "blockWidth")
                val tall by animateDpAsState(h.dp, label = "blockHeight")
                BlockTile(
                    title = entry?.label ?: tr("Outras", "Others"),
                    value = if (roomy) formatValue(rect.valueCents) else "",
                    colors = entry?.colors ?: BlockPalette.Neutral,
                    titleSize = if (large) 17.sp else 13.sp,
                    valueSize = if (large) (if (w >= 150f && h >= 120f) 30.sp else 24.sp) else 15.sp,
                    padding = if (large) 12.dp else 8.dp,
                    onClick = onClick?.let { { it(rect.key) } },
                    modifier = Modifier.offset(left, top).size(width, tall)
                )
            }
        }
    }
}

@Composable
fun BlockBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    track: Color = FinflowTheme.colors.surfaceContainerHighest
) {
    val shape = if (LocalAppDesign.current == AppDesign.STATEMENT) RectangleShape else RoundedCornerShape(height / 2)
    Box(modifier.fillMaxWidth().height(height).clip(shape).background(track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(shape).background(color))
    }
}

@Composable
fun BlockFieldButton(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(FinflowShapes.Control)
            .background(FinflowTheme.colors.surfaceContainerLow)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 13.sp, color = FinflowTheme.colors.textSecondary)
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = FinflowTheme.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(icon, contentDescription = null, tint = FinflowTheme.colors.textPrimary, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun BlockTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    search: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        keyboardOptions = keyboardOptions,
        textStyle = LocalTextStyle.current.copy(fontSize = 16.sp, color = FinflowTheme.colors.textPrimary),
        cursorBrush = SolidColor(FinflowTheme.colors.textPrimary),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(FinflowShapes.Control)
                    .background(FinflowTheme.colors.surfaceContainerLow)
                    .padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (search) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = FinflowTheme.colors.textPrimary, modifier = Modifier.size(22.dp))
                    Box(Modifier.width(10.dp))
                }
                Box(Modifier.weight(1f).padding(end = 14.dp)) {
                    if (value.isEmpty()) Text(placeholder, fontSize = 16.sp, color = FinflowTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
                if (value.isNotEmpty()) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(FinflowShapes.Chip).clickable(role = Role.Button) { onValueChange("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = tr("Limpar", "Clear"), tint = FinflowTheme.colors.textSecondary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    )
}

@Composable
fun BlockMarker(color: Color, modifier: Modifier = Modifier) {
    val marker = when (LocalAppDesign.current) {
        AppDesign.BLOCKS -> modifier.size(width = 12.dp, height = 36.dp).clip(FinflowShapes.Small)
        AppDesign.CLASSIC, AppDesign.LEVEL -> modifier.size(12.dp).clip(CircleShape)
        AppDesign.STATEMENT -> modifier.size(width = 4.dp, height = 36.dp)
    }
    Box(marker.background(color))
}

@Composable
fun BlockEmpty(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().heightIn(min = 120.dp).clip(FinflowShapes.Card).background(FinflowTheme.colors.surfaceContainerLow).padding(20.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text, fontSize = 16.sp, lineHeight = 22.sp, color = FinflowTheme.colors.textPrimary)
    }
}

@Composable
fun BlockCard(
    modifier: Modifier = Modifier,
    colors: BlockColor = BlockPalette.Neutral,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(FinflowShapes.Card)
            .designFill(colors, FinflowShapes.Card)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(16.dp)
    ) { content() }
}

@Composable
fun Modifier.designFill(colors: BlockColor, shape: Shape): Modifier {
    if (colors != BlockPalette.Neutral) return background(colors.container)
    return when (LocalAppDesign.current) {
        AppDesign.BLOCKS, AppDesign.LEVEL -> background(colors.container)
        AppDesign.CLASSIC -> background(FinflowTheme.colors.surface).border(1.dp, FinflowTheme.colors.border, shape)
        AppDesign.STATEMENT -> background(FinflowTheme.colors.background).border(1.5.dp, FinflowTheme.colors.textPrimary, shape)
    }
}

fun Modifier.dashedOutline(color: Color): Modifier = drawBehind {
    val width = 2.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
        style = Stroke(width = width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
    )
}

@Composable
fun BlockLabel(text: String, modifier: Modifier = Modifier, hint: String? = null) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = FinflowTheme.colors.textPrimary)
        if (hint != null) {
            Text(hint, fontSize = 13.sp, color = FinflowTheme.colors.textSecondary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun BlockSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = FinflowTheme.colors.textPrimary)
            if (subtitle != null) Text(subtitle, fontSize = 13.sp, lineHeight = 17.sp, color = FinflowTheme.colors.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = FinflowTheme.colors.textInverse,
                checkedTrackColor = FinflowTheme.colors.primary,
                uncheckedThumbColor = FinflowTheme.colors.textPrimary,
                uncheckedTrackColor = FinflowTheme.colors.surfaceContainerHighest,
                uncheckedBorderColor = FinflowTheme.colors.surfaceContainerHighest
            )
        )
    }
}

@Composable
fun BlockOptionRow(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    secondary: String? = null,
    colors: BlockColor = if (selected) BlockPalette.Strong else BlockPalette.Neutral,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(FinflowShapes.Control)
            .background(colors.container)
            .semantics { this.selected = selected }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.content)
            if (secondary != null) Text(secondary, fontSize = 13.sp, color = colors.content)
        }
        if (selected) Icon(Icons.Outlined.Check, contentDescription = tr("Escolhido", "Selected"), tint = colors.content, modifier = Modifier.size(24.dp))
    }
}
