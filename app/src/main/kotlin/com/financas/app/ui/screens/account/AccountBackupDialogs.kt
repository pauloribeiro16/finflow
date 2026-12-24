package com.financas.app.ui.screens.account

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.data.repository.BackupPasswordPolicy
import com.financas.app.data.repository.PasswordStrength
import com.financas.app.ui.components.BlockBar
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
    onExportPlain: (() -> Unit)? = null,
    confirmLabel: String? = null,
    note: String? = null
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
        confirmLabel = confirmLabel ?: if (confirmMode) tr("Exportar", "Export") else tr("Abrir", "Open"),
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
            else tr("Escreve a palavra-passe que usaste ao exportar.", "Enter the password you used when exporting."),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = FinflowTextSecondary
        )
        if (note != null) {
            Text(note, fontSize = 14.sp, lineHeight = 20.sp, color = FinflowTextSecondary)
        }
        BlockInput(tr("Palavra-passe", "Password"), password, { password = it }, password = true, keyboardOptions = passwordKeyboard)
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
