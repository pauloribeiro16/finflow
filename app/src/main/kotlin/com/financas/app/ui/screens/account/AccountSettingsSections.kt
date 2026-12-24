package com.financas.app.ui.screens.account

import android.app.Notification
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.core.security.SessionLockPolicy
import com.financas.app.data.entity.BudgetEntity
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.GoalEntity
import com.financas.app.data.service.FinancialNotificationListenerService
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockCard
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockEmpty
import com.financas.app.ui.components.BlockLabel
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.components.BlockSegmented
import com.financas.app.ui.components.BlockSwitchRow
import com.financas.app.ui.i18n.CategoryTranslator
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowSurfaceContainer
import com.financas.app.ui.theme.FinflowSurfaceContainerLow
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary

@Composable
internal fun CategoriesPage(
    uiState: AccountUiState,
    onAddSubcategory: (CategoryEntity?) -> Unit,
    onDeleteSubcategory: (CategoryEntity) -> Unit,
    onAddContext: () -> Unit
) {
    val language = LocalAppLanguage.current
    BlockButton(tr("Nova subcategoria", "New subcategory"), { onAddSubcategory(uiState.parentCategories.firstOrNull()) }, Modifier.fillMaxWidth(), BlockPalette.Strong, leading = Icons.Outlined.Add, height = 52.dp, fontSize = 16.sp)
    uiState.parentCategories.forEach { parent ->
        CategoryGroup(
            parent = parent,
            subcategories = uiState.subcategoriesByParent[parent.id].orEmpty(),
            onAddSubcategory = { onAddSubcategory(parent) },
            onDeleteSubcategory = onDeleteSubcategory
        )
    }
    SectionWithAction(tr("Contextos (onde)", "Contexts (where)"), tr("Novo", "New"), onAddContext)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        uiState.contextTags.forEach { tag ->
            Text(
                CategoryTranslator.translateContext(tag, language),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = FinflowTextPrimary,
                modifier = Modifier.clip(FinflowShapes.Chip).background(FinflowSurfaceContainerLow).padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
internal fun PlansPage(
    uiState: AccountUiState,
    categoriesById: Map<String, CategoryEntity>,
    onAddBudget: () -> Unit,
    onEditBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit,
    onAddGoal: () -> Unit,
    onArchiveGoal: (GoalEntity) -> Unit,
    onDeleteGoal: (GoalEntity) -> Unit
) {
    SectionWithAction(tr("Orçamentos por mês", "Monthly budgets"), tr("Novo", "New"), onAddBudget)
    if (uiState.budgets.isEmpty()) BlockEmpty(tr("Sem orçamentos. Define um limite por mês para uma categoria.", "No budgets. Set a monthly limit for a category."))
    uiState.budgets.forEach { budget ->
        BudgetRowItem(budget, categoriesById[budget.categoryId], onEdit = { onEditBudget(budget) }, onDelete = { onDeleteBudget(budget) })
    }
    SectionWithAction(tr("Metas de poupança", "Savings goals"), tr("Nova", "New"), onAddGoal, Modifier.padding(top = 12.dp))
    if (uiState.goalItems.isEmpty()) BlockEmpty(tr("Sem metas. Define quanto queres juntar, com ou sem prazo.", "No goals. Set how much to save, with or without a deadline."))
    uiState.goalItems.forEach { item ->
        GoalRowItem(item, onArchive = { onArchiveGoal(item.goal) }, onDelete = { onDeleteGoal(item.goal) })
    }
}

@Composable
internal fun BackupPage(onExportBackup: () -> Unit, onExportCsv: () -> Unit, onRestore: () -> Unit) {
    ActionBlock(
        tr("Guardar uma cópia", "Save a copy"),
        tr("Movimentos, categorias, orçamentos e metas, num ficheiro com palavra-passe.", "Transactions, categories, budgets and goals, in a password-protected file."),
        Icons.Outlined.FileUpload,
        BlockPalette.Mint,
        onExportBackup
    )
    ActionBlock(
        tr("Exportar para Excel (CSV)", "Export to Excel (CSV)"),
        tr("Todos os movimentos numa folha de cálculo. O ficheiro não fica protegido.", "All transactions in a spreadsheet. The file is not protected."),
        Icons.Outlined.TableChart,
        BlockPalette.Neutral,
        onExportCsv
    )
    ActionBlock(
        tr("Restaurar uma cópia", "Restore a copy"),
        tr("Abre um ficheiro .finflow ou .json. Não duplica o que já tens.", "Opens a .finflow or .json file. It does not duplicate what you already have."),
        Icons.Outlined.FileDownload,
        BlockPalette.Neutral,
        onRestore
    )
}

@Composable
internal fun SecurityPage(
    uiState: AccountUiState,
    onToggleBiometrics: (Boolean) -> Unit,
    onChangeLockTimeout: (Long) -> Unit,
    onTogglePrivacyMode: (Boolean) -> Unit
) {
    BlockCard {
        BlockSwitchRow(
            tr("Bloqueio ao abrir", "Lock on open"),
            uiState.isBiometricsEnabled,
            onToggleBiometrics,
            subtitle = tr("Pede impressão digital, rosto ou PIN ao abrir, ao voltar e ao exportar dados.", "Asks for fingerprint, face or PIN when opening, returning and exporting data.")
        )
        if (uiState.isBiometricsEnabled) {
            BlockLabel(tr("Bloquear depois de sair", "Lock after leaving"), Modifier.padding(top = 10.dp, bottom = 6.dp))
            BlockSegmented(
                options = SessionLockPolicy.ALLOWED_TIMEOUTS_MS.map { timeout ->
                    timeout to when (timeout) {
                        0L -> tr("Logo", "Now")
                        30_000L -> "30 s"
                        60_000L -> "1 min"
                        else -> "5 min"
                    }
                },
                selected = uiState.lockTimeoutMs,
                onSelect = { if (it != uiState.lockTimeoutMs) onChangeLockTimeout(it) },
                track = FinflowSurfaceContainer
            )
        }
    }
    BlockCard {
        BlockSwitchRow(
            tr("Esconder valores", "Hide amounts"),
            uiState.isPrivacyMode,
            onTogglePrivacyMode,
            subtitle = tr("Troca os montantes por pontos em toda a app.", "Replaces amounts with dots across the app.")
        )
    }
    BlockSection(tr("Privacidade: Dados Locais", "Privacy: Local Data"), Modifier.padding(top = 12.dp))
    Text(
        tr("Todos os seus dados financeiros, nome e fotografia estão salvaguardados exclusivamente na memória segura deste telemóvel. O Finflow não possui servidores, telemetria nem rastreadores externos. Liga-se apenas ao GitHub, para procurar atualizações, e ao Yahoo Finance, para cotações dos tickers que guardar. As consultas automáticas a ambos podem ser desativadas em Versão.", "All your financial data, name and photo are kept only in this phone's secure storage. Finflow has no servers, telemetry or external trackers. It only connects to GitHub, to check for updates, and to Yahoo Finance, for quotes of the tickers you save. Automatic checks for both can be turned off under Version."),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = FinflowTextSecondary
    )
}

@Composable
internal fun CapturePage(viewModel: AccountViewModel) {
    val context = LocalContext.current
    var isAutoCaptureEnabled by remember {
        mutableStateOf(FinancialNotificationListenerService.isCaptureEnabled(context))
    }
    var isPermissionGranted by remember {
        mutableStateOf(FinancialNotificationListenerService.isNotificationAccessGranted(context))
    }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                isPermissionGranted = FinancialNotificationListenerService.isNotificationAccessGranted(context)
                FinancialNotificationListenerService.requestRebindIfGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BlockCard {
        BlockSwitchRow(
            tr("Ler notificações de pagamentos", "Read payment notifications"),
            isAutoCaptureEnabled,
            {
                isAutoCaptureEnabled = it
                FinancialNotificationListenerService.setCaptureEnabled(context, it)
            },
            subtitle = tr("MB WAY, Moey, PayPal, Revolut e bancos. Lidas só no telemóvel, nada é enviado.", "MB WAY, Moey, PayPal, Revolut and banks. Read only on the phone, nothing is sent.")
        )
    }
    if (isPermissionGranted) {
        Text(tr("O Android já autorizou o acesso às notificações.", "Android has already allowed notification access."), fontSize = 14.sp, lineHeight = 20.sp, color = FinflowTextPrimary)
    } else {
        BlockCard(colors = BlockPalette.Sun) {
            Text(tr("Falta uma autorização do Android", "An Android permission is missing"), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = BlockPalette.Sun.content)
            Text(
                tr("Para detetar pagamentos, ativa o Acesso a Notificações para o Finflow.", "To detect payments, enable Notification Access for Finflow."),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = BlockPalette.Sun.content,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )
            BlockButton(
                tr("1. Ativar acesso", "1. Enable access"),
                onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    } catch (_: Exception) {}
                },
                colors = BlockPalette.Ink,
                modifier = Modifier.fillMaxWidth(),
                height = 52.dp,
                fontSize = 16.sp
            )
            Text(
                tr("Se a opção estiver cinzenta (Android 13 ou mais recente): abre a Info da App, toca nos 3 pontos no canto superior direito e escolhe 'Permitir definições restritas'.", "If the option is greyed out (Android 13 or later): open App Info, tap the 3 dots in the top-right corner and choose 'Allow restricted settings'."),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = BlockPalette.Sun.content,
                modifier = Modifier.padding(vertical = 10.dp)
            )
            BlockButton(
                tr("2. Abrir Info da App", "2. Open App Info"),
                onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply { data = Uri.parse("package:${context.packageName}") })
                    } catch (_: Exception) {}
                },
                colors = BlockPalette.Ink,
                modifier = Modifier.fillMaxWidth(),
                height = 52.dp,
                fontSize = 16.sp
            )
        }
    }
    Text(
        tr("As compras detetadas ficam em \"Por rever\", no Início. Nada é gravado sem confirmares.", "Detected purchases go to \"To review\" on Home. Nothing is saved until you confirm."),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = FinflowTextSecondary
    )
    BlockButton(
        tr("Simular um pagamento de teste", "Simulate a test payment"),
        onClick = { viewModel.simulatePendingNotification(amountCents = 1250L, merchant = "Continente Bom Dia", sourceApp = "MB WAY") },
        colors = BlockPalette.Neutral,
        modifier = Modifier.fillMaxWidth(),
        height = 52.dp,
        fontSize = 16.sp
    )
}

@Composable
private fun SectionWithAction(title: String, action: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary, modifier = Modifier.weight(1f))
        BlockChip(action, leading = Icons.Outlined.Add, onClick = onAction)
    }
}

@Composable
private fun ActionBlock(title: String, subtitle: String, icon: ImageVector, colors: BlockColor, onClick: () -> Unit) {
    BlockCard(colors = colors, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.content)
                Text(subtitle, fontSize = 14.sp, lineHeight = 20.sp, color = colors.content)
            }
            Icon(icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(26.dp))
        }
    }
}
