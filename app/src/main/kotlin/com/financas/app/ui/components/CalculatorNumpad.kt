package com.financas.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowShapes

@Composable
fun BlockNumpad(
    modifier: Modifier = Modifier,
    keyHeight: Dp = 68.dp,
    onDigit: (Char) -> Unit,
    onDoubleZero: () -> Unit,
    onComma: () -> Unit,
    onPlus: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
) {
    val gap = 6.dp
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
        Column(modifier = Modifier.weight(3f), verticalArrangement = Arrangement.spacedBy(gap)) {
            listOf("789", "456", "123").forEach { digits ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    digits.forEach { digit ->
                        NumpadKey(digit.toString(), Modifier.weight(1f).height(keyHeight)) { onDigit(digit) }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                NumpadKey("00", Modifier.weight(1f).height(keyHeight), onClick = onDoubleZero)
                NumpadKey("0", Modifier.weight(1f).height(keyHeight)) { onDigit('0') }
                NumpadKey(",", Modifier.weight(1f).height(keyHeight), onClick = onComma)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
            NumpadKey("", Modifier.fillMaxWidth().height(keyHeight), icon = Icons.AutoMirrored.Outlined.Backspace, description = tr("Apagar", "Delete"), onClick = onBackspace)
            NumpadKey("C", Modifier.fillMaxWidth().height(keyHeight), description = tr("Limpar", "Clear"), onClick = onClear)
            NumpadKey("+", Modifier.fillMaxWidth().height(keyHeight * 2 + gap), colors = BlockPalette.Sun, description = tr("Somar", "Add"), onClick = onPlus)
        }
    }
}

@Composable
private fun NumpadKey(
    text: String,
    modifier: Modifier,
    colors: BlockColor = BlockPalette.Neutral,
    icon: ImageVector? = null,
    description: String? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(FinflowShapes.Control)
            .background(colors.container)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = description, tint = colors.content, modifier = Modifier.size(26.dp))
        } else {
            Text(text, fontSize = 26.sp, fontWeight = FontWeight.Medium, color = colors.content)
        }
    }
}
