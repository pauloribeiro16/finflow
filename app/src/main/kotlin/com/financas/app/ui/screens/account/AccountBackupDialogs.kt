package com.financas.app.ui.screens.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.repository.BackupPasswordPolicy
import com.financas.app.data.repository.PasswordStrength
import com.financas.app.data.repository.BackupCode
import com.financas.app.ui.components.BlockBar
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockSwitchRow
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.util.copySensitiveText
import com.financas.app.ui.components.BlockDialog
import com.financas.app.ui.components.BlockInput
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary

@Composable
internal fun BackupPasswordDialog(
    confirmMode: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    onExportPlain: (() -> Unit)? = null
) {
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    val minLength = com.financas.app.data.repository.BackupPasswordPolicy.MIN_LENGTH
    val strength = com.financas.app.data.repository.BackupPasswordPolicy.strength(password)
    val valid = if (confirmMode) {
        strength != com.financas.app.data.repository.PasswordStrength.WEAK && password == repeat
    } else {
        password.isNotEmpty()
    }

    BlockDialog(
        title = if (confirmMode) tr("Proteger a cópia", "Protect the copy") else tr("Cópia protegida", "Protected copy"),
        onDismiss = onDismiss,
        confirmLabel = if (confirmMode) tr("Exportar", "Export") else tr("Abrir", "Open"),
        confirmEnabled = valid,
        onConfirm = {
            val value = password
            password = ""
            repeat = ""
            onConfirm(value)
        }
    ) {
        val passwordKeyboard = KeyboardOptions(keyboardType = KeyboardType.Password)
        Text(
            if (confirmMode) tr("O ficheiro fica cifrado. Sem esta palavra-passe não o consegues restaurar, por isso guarda-a num sítio seguro. Mínimo $minLength caracteres.", "The file is encrypted. Without this password you cannot restore it, so keep it somewhere safe. Minimum $minLength characters.")
            else tr("Escreve o código ou a palavra-passe desta cópia.", "Enter the code or password of this copy."),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = FinflowTextSecondary
        )
        BlockInput(if (confirmMode) tr("Palavra-passe", "Password") else tr("Código ou palavra-passe", "Code or password"), password, { password = it }, password = true, keyboardOptions = passwordKeyboard)
        if (confirmMode && password.isNotEmpty()) {
            val (label, color, fraction) = when (strength) {
                com.financas.app.data.repository.PasswordStrength.WEAK ->
                    Triple(tr("Fraca: usa mais caracteres e evita sequências ou palavras comuns", "Weak: use more characters and avoid sequences or common words"), BlockPalette.Tomato.container, 0.33f)
                com.financas.app.data.repository.PasswordStrength.FAIR -> Triple(tr("Razoável", "Fair"), BlockPalette.Sun.container, 0.66f)
                com.financas.app.data.repository.PasswordStrength.STRONG -> Triple(tr("Forte", "Strong"), BlockPalette.Mint.container, 1f)
            }
            BlockBar(fraction, color)
            Text(label, fontSize = 13.sp, lineHeight = 18.sp, color = FinflowTextPrimary)
        }
        if (confirmMode) {
            BlockInput(
                tr("Repetir palavra-passe", "Repeat password"),
                repeat,
                { repeat = it },
                password = true,
                error = if (repeat.isNotEmpty() && repeat != password) tr("As palavras-passe não são iguais", "The passwords do not match") else null,
                keyboardOptions = passwordKeyboard
            )
        }
        if (onExportPlain != null) {
            TextButton(onClick = onExportPlain) {
                Text(tr("Exportar sem palavra-passe (qualquer pessoa consegue ler)", "Export without a password (anyone can read it)"), color = FinflowTextPrimary, fontSize = 14.sp)
            }
        }
    }
}

@Composable
internal fun BackupCodeDialog(
    code: String,
    confirmLabel: String?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit = {},
    onUseOwnPassword: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isCode = BackupCode.canonicalOrNull(code) == code
    var copied by remember { mutableStateOf(false) }
    var stored by remember { mutableStateOf(false) }

    BlockDialog(
        title = if (isCode) tr("Código das cópias", "Backup code") else tr("Palavra-passe das cópias", "Backup password"),
        onDismiss = onDismiss,
        confirmLabel = confirmLabel,
        confirmEnabled = stored,
        onConfirm = onConfirm,
        dismissLabel = if (confirmLabel == null) tr("Fechar", "Close") else tr("Cancelar", "Cancel")
    ) {
        Text(
            if (isCode) tr("É este código que abre as tuas cópias. Se o perderes e já não tiveres a app, ninguém as consegue abrir. Guarda-o num gestor de palavras-passe, fora da pasta das cópias.", "This code opens your copies. If you lose it and no longer have the app, nobody can open them. Keep it in a password manager, outside the backup folder.")
            else tr("Foi a palavra-passe que escolheste. Para passares a um código gerado, mais forte, desliga e volta a ligar a cópia automática.", "This is the password you chose. To switch to a stronger generated code, turn automatic backup off and on again."),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = FinflowTextSecondary
        )
        Text(
            code,
            fontSize = 19.sp,
            lineHeight = 28.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = BlockPalette.Sun.content,
            modifier = Modifier.fillMaxWidth().clip(FinflowShapes.Control).background(BlockPalette.Sun.container).padding(14.dp)
        )
        BlockButton(
            if (copied) tr("Copiado", "Copied") else tr("Copiar", "Copy"),
            {
                copySensitiveText(context, code)
                copied = true
            },
            Modifier.fillMaxWidth(),
            BlockPalette.Neutral,
            leading = Icons.Outlined.ContentCopy,
            height = 48.dp,
            fontSize = 15.sp
        )
        if (confirmLabel != null) {
            BlockSwitchRow(tr("Já guardei o código", "I have saved the code"), stored, { stored = it })
        }
        if (onUseOwnPassword != null) {
            TextButton(onClick = onUseOwnPassword) {
                Text(tr("Usar uma palavra-passe minha", "Use my own password"), color = FinflowTextPrimary, fontSize = 14.sp)
            }
        }
    }
}
