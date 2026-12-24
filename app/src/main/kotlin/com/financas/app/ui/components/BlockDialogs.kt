package com.financas.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.financas.app.core.i18n.tr
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTheme

@Composable
fun BlockDialog(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    confirmLabel: String? = null,
    onConfirm: () -> Unit = {},
    confirmEnabled: Boolean = true,
    confirmColors: BlockColor = BlockPalette.Tomato,
    dismissLabel: String = tr("Cancelar", "Cancel"),
    content: @Composable ColumnScope.() -> Unit = {}
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .clip(FinflowShapes.Dialog)
                .background(FinflowTheme.colors.surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, color = FinflowTheme.colors.textPrimary)
                if (subtitle != null) Text(subtitle, fontSize = 14.sp, lineHeight = 20.sp, color = FinflowTheme.colors.textSecondary)
            }
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BlockButton(dismissLabel, onDismiss, Modifier.weight(1f), BlockPalette.Neutral, height = 52.dp, fontSize = 16.sp)
                if (confirmLabel != null) {
                    BlockButton(confirmLabel, onConfirm, Modifier.weight(1f), confirmColors, enabled = confirmEnabled, height = 52.dp, fontSize = 16.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockSheet(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FinflowTheme.colors.surface,
        shape = FinflowShapes.Sheet,
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
                    Text(title, fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold, color = FinflowTheme.colors.textPrimary)
                    if (subtitle != null) Text(subtitle, fontSize = 14.sp, lineHeight = 20.sp, color = FinflowTheme.colors.textSecondary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = tr("Fechar", "Close"), tint = FinflowTheme.colors.textPrimary)
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }
    }
}

@Composable
fun BlockInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: String? = null,
    isError: Boolean = error != null,
    password: Boolean = false,
    singleLine: Boolean = true,
    minHeight: Dp = 60.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val outline = if (isError) Modifier.border(2.dp, FinflowTheme.colors.coral, FinflowShapes.Control) else Modifier
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = LocalTextStyle.current.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium, color = FinflowTheme.colors.textPrimary),
            cursorBrush = SolidColor(FinflowTheme.colors.textPrimary),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            decorationBox = { inner ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minHeight)
                        .clip(FinflowShapes.Control)
                        .background(FinflowTheme.colors.surfaceContainerLow)
                        .then(outline)
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(label, fontSize = 13.sp, color = FinflowTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box {
                        if (value.isEmpty()) Text(placeholder, fontSize = 16.sp, color = FinflowTheme.colors.textSecondary, maxLines = if (singleLine) 1 else 3, overflow = TextOverflow.Ellipsis)
                        inner()
                    }
                }
            }
        )
        if (error != null) Text(error, fontSize = 13.sp, color = FinflowTheme.colors.coral)
    }
}

@Composable
fun BlockConfirmDelete(title: String, message: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    BlockDialog(title = title, onDismiss = onDismiss, subtitle = message, confirmLabel = tr("Apagar", "Delete"), onConfirm = onConfirm)
}
