package com.financas.app.ui.screens.account

import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.RoundRect
import com.financas.app.ui.components.localizedName
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.domain.model.AppDesign
import com.financas.app.ui.components.DesignLogo
import com.financas.app.ui.theme.BlockPaletteSet
import com.financas.app.ui.theme.FinflowColors
import com.financas.app.ui.theme.FinflowTheme
import com.financas.app.ui.theme.blockPaletteFor
import com.financas.app.ui.theme.designShapesFor
import com.financas.app.ui.theme.finflowColorsFor
import com.financas.app.ui.theme.typographyFor

private val PICKER_ORDER = listOf(AppDesign.CLASSIC, AppDesign.BLOCKS, AppDesign.STATEMENT, AppDesign.LEVEL)

@Composable
internal fun DesignPicker(selected: AppDesign, onSelect: (AppDesign) -> Unit) {
    PICKER_ORDER.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { design -> DesignCard(design, design == selected, Modifier.weight(1f)) { onSelect(design) } }
        }
    }
}

@Composable
private fun DesignCard(design: AppDesign, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val isDark = FinflowTheme.colors.isDark
    val colors = finflowColorsFor(design, isDark)
    val palette = blockPaletteFor(design, isDark)
    val shape = designShapesFor(design).card
    val outline = if (isSelected) FinflowTheme.colors.textPrimary else FinflowTheme.colors.border
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.background)
            .border(if (isSelected) 3.dp else 1.dp, outline, shape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DesignLogo(design, 44.dp)
            Spacer(Modifier.weight(1f))
            if (isSelected) Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.textPrimary)
        }
        DesignSample(design, palette, colors, Modifier.fillMaxWidth().height(56.dp))
        Text(
            design.localizedName(),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = typographyFor(design).bodyLarge.fontFamily,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun DesignSample(design: AppDesign, palette: BlockPaletteSet, colors: FinflowColors, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        when (design) {
            AppDesign.BLOCKS -> {
                val gap = 3.dp.toPx()
                val radius = CornerRadius(5.dp.toPx())
                val left = w * 0.45f
                val x = left + gap
                val half = (h - gap) / 2f
                drawRoundRect(palette.plum.container, Offset.Zero, Size(left, h), radius)
                drawRoundRect(palette.tomato.container, Offset(x, 0f), Size(w - x, half), radius)
                val small = (w - x - gap) / 2f
                drawRoundRect(palette.sun.container, Offset(x, half + gap), Size(small, half), radius)
                drawRoundRect(palette.sky.container, Offset(x + small + gap, half + gap), Size(small, half), radius)
            }
            AppDesign.CLASSIC -> {
                val stroke = h * 0.18f
                val ring = Size(h - stroke, h - stroke)
                var start = -90f
                listOf(palette.tomato to 150f, palette.sun to 110f, palette.mint to 88f).forEach { (color, sweep) ->
                    drawArc(color.container, start, sweep, false, Offset(stroke / 2, stroke / 2), ring, style = Stroke(stroke))
                    start += sweep + 4f
                }
                listOf(0.95f, 0.7f, 0.45f).forEachIndexed { index, share ->
                    drawRoundRect(colors.primary.copy(alpha = 1f - index * 0.25f), Offset(h + 12.dp.toPx(), h * (0.16f + index * 0.3f)), Size((w - h - 12.dp.toPx()) * share, 5.dp.toPx()), CornerRadius(3.dp.toPx()))
                }
            }
            AppDesign.STATEMENT -> {
                val steps = listOf(0.78f, 0.7f, 0.66f, 0.5f, 0.42f, 0.2f)
                val step = w / steps.size
                steps.forEachIndexed { index, top ->
                    drawRect(palette.heatLow.container, Offset(index * step, h * top), Size(step, h * (1f - top)))
                    drawRect(palette.tomato.container, Offset(index * step, h * top), Size(step, 2.5.dp.toPx()))
                }
                drawRect(colors.textPrimary, Offset(0f, h - 1.5.dp.toPx()), Size(w, 1.5.dp.toPx()))
            }
            AppDesign.LEVEL -> {
                val gap = 6.dp.toPx()
                val levels = listOf(0.9f, 0.6f, 0.42f, 0.3f, 0.2f)
                val tank = (w - gap * (levels.size - 1)) / levels.size
                val water = if (colors.isDark) colors.primary else palette.plum.container
                levels.forEachIndexed { index, level ->
                    val x = index * (tank + gap)
                    val path = Path().apply { addRoundRect(RoundRect(x, 0f, x + tank, h, CornerRadius(6.dp.toPx()))) }
                    clipPath(path) {
                        drawRect(colors.surfaceContainerLow, Offset(x, 0f), Size(tank, h))
                        drawRect(water, Offset(x, h * (1f - level)), Size(tank, h * level))
                        drawRect(colors.coral, Offset(x, h * (0.94f - level)), Size(tank, 2.dp.toPx()))
                    }
                }
            }
        }
    }
}
