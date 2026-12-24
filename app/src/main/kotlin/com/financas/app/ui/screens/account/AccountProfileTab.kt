package com.financas.app.ui.screens.account

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.BuildConfig
import com.financas.app.core.i18n.tr
import com.financas.app.data.backup.AutoBackupState
import com.financas.app.data.service.FinancialNotificationListenerService
import com.financas.app.domain.model.AppDesign
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockChipRow
import com.financas.app.ui.components.BlockDialog
import com.financas.app.ui.components.BlockInput
import com.financas.app.ui.components.BlockLabel
import com.financas.app.ui.components.BlockSegmented
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowSurfaceContainerLow
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary

@Composable
internal fun AccountHome(
    uiState: AccountUiState,
    autoBackup: AutoBackupState,
    profileBitmap: ImageBitmap?,
    initials: String,
    onAvatarClick: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenPage: (AccountPage) -> Unit,
    onSelectDesign: (AppDesign) -> Unit,
    onSelectThemeMode: (String) -> Unit,
    onSelectLanguage: (String) -> Unit
) {
    val context = LocalContext.current
    val categoryCount = uiState.parentCategories.size + uiState.subcategoriesByParent.values.sumOf { it.size }
    val captureOn = FinancialNotificationListenerService.isCaptureEnabled(context) &&
        FinancialNotificationListenerService.isNotificationAccessGranted(context)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FinflowShapes.Card)
            .background(FinflowSurfaceContainerLow)
            .clickable(role = Role.Button, onClick = onEditProfile)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(FinflowShapes.Card)
                .background(BlockPalette.Pink.container)
                .clickable(role = Role.Button, onClickLabel = tr("Alterar foto", "Change photo"), onClick = onAvatarClick),
            contentAlignment = Alignment.Center
        ) {
            if (profileBitmap != null) {
                Image(profileBitmap, contentDescription = tr("Alterar foto", "Change photo"), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Text(initials, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = BlockPalette.Pink.content)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(uiState.userName, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
            Text(tr("${uiState.defaultCurrency}, ciclo começa no dia ${uiState.monthlyCycleDay}", "${uiState.defaultCurrency}, cycle starts on day ${uiState.monthlyCycleDay}"), fontSize = 14.sp, color = FinflowTextSecondary)
        }
        Icon(Icons.Outlined.Edit, contentDescription = tr("Editar perfil", "Edit profile"), tint = FinflowTextPrimary)
    }

    val backupDetail = when {
        autoBackup.problem != null -> tr("a cópia automática falhou", "automatic backup failed")
        autoBackup.isEnabled -> tr("automática ligada", "automatic on")
        else -> ".finflow, CSV"
    }
    val tiles = listOf(
        AccountTile(AccountPage.CATEGORIES, Icons.Outlined.Category, tr("$categoryCount categorias", "$categoryCount categories"), BlockPalette.Sky),
        AccountTile(AccountPage.PLANS, Icons.Outlined.Flag, tr("${uiState.budgets.size} e ${uiState.goalItems.size}", "${uiState.budgets.size} and ${uiState.goalItems.size}"), BlockPalette.Sun),
        AccountTile(AccountPage.BACKUP, Icons.Outlined.Save, backupDetail, BlockPalette.Mint),
        AccountTile(AccountPage.SECURITY, Icons.Outlined.Lock, if (uiState.isBiometricsEnabled) tr("bloqueio ligado", "lock on") else tr("bloqueio desligado", "lock off"), BlockPalette.Tomato),
        AccountTile(AccountPage.CAPTURE, Icons.Outlined.Notifications, if (captureOn) tr("ativa", "on") else tr("desligada", "off"), BlockPalette.Pink),
        AccountTile(AccountPage.VERSION, Icons.Outlined.Info, BuildConfig.VERSION_NAME, BlockPalette.Stone)
    )
    tiles.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { tile ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 118.dp)
                        .clip(FinflowShapes.Card)
                        .background(tile.colors.container)
                        .clickable(role = Role.Button) { onOpenPage(tile.page) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(tile.icon, contentDescription = null, tint = tile.colors.content, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.padding(top = 14.dp)) {
                        Text(tile.page.title(), fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = tile.colors.content)
                        Text(tile.detail, fontSize = 13.sp, color = tile.colors.content)
                    }
                }
            }
        }
    }

    BlockLabel(tr("Design e logótipo", "Design and icon"), Modifier.padding(top = 8.dp))
    DesignPicker(uiState.appDesign, onSelectDesign)
    BlockLabel(tr("Aspeto", "Appearance"), Modifier.padding(top = 8.dp))
    BlockSegmented(
        options = listOf("LIGHT" to tr("Claro", "Light"), "DARK" to tr("Escuro", "Dark"), "SYSTEM" to tr("Automático", "Automatic")),
        selected = uiState.themeMode.takeIf { it == "LIGHT" || it == "DARK" } ?: "SYSTEM",
        onSelect = onSelectThemeMode
    )
    BlockLabel(tr("Idioma", "Language"), Modifier.padding(top = 4.dp))
    BlockSegmented(
        options = listOf("PT" to "Português", "EN" to "English"),
        selected = if (uiState.appLanguage.equals("PT", ignoreCase = true)) "PT" else "EN",
        onSelect = onSelectLanguage
    )
    Text(tr("Os teus dados ficam só neste telemóvel.", "Your data stays on this phone only."), fontSize = 14.sp, color = FinflowTextSecondary, modifier = Modifier.padding(top = 8.dp))
}

private data class AccountTile(val page: AccountPage, val icon: ImageVector, val detail: String, val colors: BlockColor)

@Composable
internal fun EditProfileDialog(
    currentName: String,
    currentCurrency: String,
    currentCycleDay: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, currency: String, cycleDay: Int) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var currency by remember { mutableStateOf(currentCurrency) }
    var cycleDay by remember { mutableIntStateOf(currentCycleDay) }

    BlockDialog(
        title = tr("O teu perfil", "Your profile"),
        onDismiss = onDismiss,
        confirmLabel = tr("Guardar", "Save"),
        onConfirm = {
            onSave(name, currency, cycleDay)
            onDismiss()
        }
    ) {
        BlockInput(tr("Nome", "Name"), name, { name = it })
        BlockLabel(tr("Moeda", "Currency"))
        BlockSegmented(listOf("EUR (€)", "USD ($)", "GBP (£)").map { it to it }, currency, { currency = it })
        BlockLabel(tr("O mês começa no dia", "The month starts on day"), hint = tr("para metas e orçamentos", "for goals and budgets"))
        BlockChipRow {
            listOf(1, 5, 10, 15, 20, 25, 28).forEach { day -> BlockChip(day.toString(), selected = cycleDay == day) { cycleDay = day } }
        }
    }
}

@Composable
internal fun PhotoOptionsDialog(hasCustomPhoto: Boolean, onDismiss: () -> Unit, onPickFromGallery: () -> Unit, onRemovePhoto: () -> Unit) {
    BlockDialog(title = tr("Foto de perfil", "Profile photo"), onDismiss = onDismiss) {
        BlockButton(
            tr("Escolher da galeria", "Choose from gallery"),
            onClick = {
                onDismiss()
                onPickFromGallery()
            },
            modifier = Modifier.fillMaxWidth(),
            colors = BlockPalette.Strong
        )
        if (hasCustomPhoto) {
            BlockButton(
                tr("Tirar a foto", "Remove photo"),
                onClick = {
                    onRemovePhoto()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = BlockPalette.Neutral
            )
        }
    }
}
