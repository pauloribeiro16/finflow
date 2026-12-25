package com.financas.app.ui.screens.account

import com.financas.app.ui.theme.LocalAppDesign
import com.financas.app.ui.motion.pagePassage
import androidx.compose.animation.AnimatedContent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.financas.app.FinancasApplication
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.BudgetEntity
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.GoalEntity
import com.financas.app.data.repository.BackupCrypto
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.util.copyImageDownscaled
import com.financas.app.ui.util.readTextLimited
import com.financas.app.ui.util.writeTextToUri
import com.financas.app.data.backup.AutoBackupJobService
import com.financas.app.data.backup.DocumentAutoBackupFolder
import com.financas.app.data.repository.BackupCode
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AccountPage {
    CATEGORIES, PLANS, BACKUP, SECURITY, CAPTURE, VERSION;

    fun title(): String = when (this) {
        CATEGORIES -> tr("Categorias e contextos", "Categories and contexts")
        PLANS -> tr("Orçamentos e metas", "Budgets and goals")
        BACKUP -> tr("Cópias de segurança", "Backups")
        SECURITY -> tr("Segurança", "Security")
        CAPTURE -> tr("Captura automática", "Automatic capture")
        VERSION -> tr("Versão e sistema", "Version and system")
    }
}

@Composable
fun AccountScreen(
    viewModel: AccountViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val autoBackupState by viewModel.autoBackupState.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val requestBiometricToggle: (Boolean) -> Unit = { enabled ->
        val activity = context.findComponentActivity()
        val gate = (context.applicationContext as? com.financas.app.FinancasApplication)?.container?.biometricLockGate
        when {
            activity == null || gate == null -> Unit
            enabled && !gate.canEnableLock(context) -> Toast.makeText(
                context,
                tr("Configura primeiro um bloqueio de ecrã (PIN, padrão ou biometria) nas definições do telemóvel.", "First set up a screen lock (PIN, pattern or biometrics) in your phone settings."),
                Toast.LENGTH_LONG
            ).show()
            else -> gate.authenticate(
                activity = activity,
                subtitle = if (enabled) tr("Confirme para ativar o bloqueio", "Confirm to enable the lock") else tr("Confirme para desativar o bloqueio", "Confirm to disable the lock"),
                onSuccess = { viewModel.toggleBiometrics(enabled) },
                onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
            )
        }
    }
    val requestLockTimeoutChange: (Long) -> Unit = { timeoutMs ->
        requireAuthIfLockEnabled(context, tr("Confirme para alterar o tempo de bloqueio", "Confirm to change the lock delay")) {
            viewModel.updateLockTimeout(timeoutMs)
        }
    }

    var page by rememberSaveable { mutableStateOf<AccountPage?>(null) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showPhotoOptionsDialog by remember { mutableStateOf(false) }
    var showAddSubcategoryDialog by remember { mutableStateOf(false) }
    var targetParentForSubcategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var pendingDeleteSubcategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showAddContextDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showBackupPasswordDialog by remember { mutableStateOf(false) }
    var newAutoBackupCode by remember { mutableStateOf<String?>(null) }
    var exportCode by remember { mutableStateOf<String?>(null) }
    var shownBackupCode by remember { mutableStateOf<String?>(null) }
    var pendingAutoBackupPassword by remember { mutableStateOf<String?>(null) }
    var pendingExportPassword by remember { mutableStateOf<String?>(null) }
    var pendingEncryptedImport by remember { mutableStateOf<String?>(null) }
    var showAddBudgetDialog by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }
    var pendingDeleteBudget by remember { mutableStateOf<BudgetEntity?>(null) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var pendingDeleteGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var showReleaseNotesDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            try {
                val localFile = context.filesDir.resolve("profile_photo.png")
                if (!copyImageDownscaled(context, selectedUri, localFile)) {
                    throw IllegalArgumentException(tr("imagem inválida ou demasiado grande", "invalid or too large image"))
                }
                viewModel.updateProfilePhoto("${localFile.absolutePath}?t=${System.currentTimeMillis()}")
                Toast.makeText(context, tr("Foto de perfil atualizada!", "Profile photo updated!"), Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, tr("Erro ao carregar foto: ${e.message}", "Error loading photo: ${e.message}"), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val profileBitmap = remember(uiState.profilePhotoUri) {
        val localFile = context.filesDir.resolve("profile_photo.png")
        when {
            localFile.exists() && localFile.length() > 0 -> {
                try {
                    android.graphics.BitmapFactory.decodeFile(localFile.absolutePath)?.asImageBitmap()
                } catch (e: Exception) {
                    null
                }
            }
            uiState.profilePhotoUri != null -> {
                try {
                    val raw = uiState.profilePhotoUri!!.substringBefore('?')
                    if (raw.startsWith("/")) {
                        val file = java.io.File(raw)
                        if (file.exists() && file.length() > 0) {
                            android.graphics.BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                        } else null
                    } else {
                        val uri = Uri.parse(raw)
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            localFile.outputStream().use { out -> stream.copyTo(out) }
                        }
                        if (localFile.exists() && localFile.length() > 0) {
                            android.graphics.BitmapFactory.decodeFile(localFile.absolutePath)?.asImageBitmap()
                        } else null
                    }
                } catch (e: Exception) {
                    null
                }
            }
            else -> null
        }
    }

    val hasCustomPhoto = profileBitmap != null || (context.filesDir.resolve("profile_photo.png").let { it.exists() && it.length() > 0 })

    val initials = remember(uiState.userName) { com.financas.app.ui.components.profileInitials(uiState.userName) }

    val categoriesById = uiState.parentCategories.associateBy { it.id } +
        uiState.subcategoriesByParent.values.flatten().associateBy { it.id }
    val expenseCategories = (uiState.parentCategories + uiState.subcategoriesByParent.values.flatten())
        .filter { it.type == "EXPENSE" }
        .sortedWith(compareBy({ it.parentId ?: it.id }, { it.sortOrder }))
    val categoriesAvailableForBudget = expenseCategories.filter { it.id !in uiState.budgetedCategoryIds }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let { target ->
            coroutineScope.launch {
                val ok = writeTextToUri(context, target, viewModel.exportJson())
                Toast.makeText(context, if (ok) tr("Backup guardado.", "Backup saved.") else tr("Não foi possível guardar o backup.", "Could not save the backup."), Toast.LENGTH_LONG).show()
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        uri?.let { target ->
            coroutineScope.launch {
                val ok = writeTextToUri(context, target, viewModel.exportCsv())
                Toast.makeText(context, if (ok) tr("CSV guardado.", "CSV saved.") else tr("Não foi possível guardar o CSV.", "Could not save the CSV."), Toast.LENGTH_LONG).show()
            }
        }
    }

    val encryptedExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        val password = pendingExportPassword
        pendingExportPassword = null
        if (uri != null && password != null) {
            coroutineScope.launch {
                val ok = try {
                    val envelope = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        com.financas.app.data.repository.BackupCrypto.encrypt(viewModel.exportJson(), password.toCharArray())
                    }
                    writeTextToUri(context, uri, envelope)
                } catch (_: Exception) {
                    false
                }
                Toast.makeText(context, if (ok) tr("Backup cifrado guardado.", "Encrypted backup saved.") else tr("Não foi possível guardar o backup.", "Could not save the backup."), Toast.LENGTH_LONG).show()
            }
        }
    }

    val autoBackupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        val password = pendingAutoBackupPassword
        pendingAutoBackupPassword = null
        if (uri != null && password != null) {
            if (DocumentAutoBackupFolder.keepAccess(context, uri)) {
                DocumentAutoBackupFolder.releaseAccess(context, except = uri)
                viewModel.enableAutoBackup(uri.toString(), DocumentAutoBackupFolder.displayName(context, uri), password) { saved ->
                    if (viewModel.autoBackupState.value.isEnabled) AutoBackupJobService.schedule(context)
                    Toast.makeText(
                        context,
                        if (saved) tr("Primeira cópia guardada.", "First copy saved.") else tr("Não foi possível guardar a primeira cópia.", "Could not save the first copy."),
                        Toast.LENGTH_LONG
                    ).show()
                }
            } else {
                Toast.makeText(context, tr("Esta pasta não deixa guardar cópias. Escolhe outra.", "This folder does not allow saving copies. Choose another."), Toast.LENGTH_LONG).show()
            }
        }
    }

    val routeImportContent: (String) -> Unit = { content ->
        if (com.financas.app.data.repository.BackupCrypto.isEncrypted(content)) {
            pendingEncryptedImport = content
        } else {
            coroutineScope.launch { viewModel.importJson(content) }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            try {
                val content = readTextLimited(context, selectedUri)
                routeImportContent(content)
            } catch (e: Exception) {
                Toast.makeText(context, tr("Erro ao ler ficheiro: ${e.message}", "Error reading file: ${e.message}"), Toast.LENGTH_LONG).show()
            }
        }
    }

    BackHandler(enabled = page != null) { page = null }

    val scrollState = rememberScrollState()
    LaunchedEffect(page) { scrollState.scrollTo(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FinflowBackground)
            .verticalScroll(scrollState)
            .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        uiState.message?.let { message ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(FinflowShapes.Control).background(BlockPalette.Sun.container).padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(message, fontSize = 15.sp, lineHeight = 20.sp, color = BlockPalette.Sun.content, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
                IconButton(onClick = { viewModel.dismissMessage() }) {
                    Icon(Icons.Outlined.Close, contentDescription = tr("Fechar", "Close"), tint = BlockPalette.Sun.content)
                }
            }
        }

        val design = LocalAppDesign.current
        AnimatedContent(
            targetState = page,
            transitionSpec = { pagePassage(design, forward = targetState != null) },
            label = "accountPage"
        ) { current ->
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (current == null) {
                    AccountHome(
                        uiState = uiState,
                        autoBackup = autoBackupState,
                        profileBitmap = profileBitmap,
                        initials = initials,
                        onAvatarClick = {
                            if (hasCustomPhoto) showPhotoOptionsDialog = true else run {
                                expectExternalFlow(context)
                                photoPickerLauncher.launch("image/*")
                            }
                        },
                        onEditProfile = { showEditProfileDialog = true },
                        onOpenPage = { page = it },
                        onSelectDesign = { viewModel.updateAppDesign(it) },
                        onSelectThemeMode = { viewModel.updateThemeMode(it) },
                        onSelectLanguage = { viewModel.updateAppLanguage(it) }
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { page = null }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Voltar", "Back"), tint = FinflowTextPrimary)
                        }
                        Text(current.title(), fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold, color = FinflowTextPrimary, modifier = Modifier.padding(start = 4.dp))
                    }
                }

                when (current) {
                    null -> Unit
                    AccountPage.CATEGORIES -> CategoriesPage(
                        uiState = uiState,
                        onAddSubcategory = { parent ->
                            targetParentForSubcategory = parent
                            showAddSubcategoryDialog = true
                        },
                        onDeleteSubcategory = { pendingDeleteSubcategory = it },
                        onAddContext = { showAddContextDialog = true }
                    )
                    AccountPage.PLANS -> PlansPage(
                        uiState = uiState,
                        categoriesById = categoriesById,
                        onAddBudget = { showAddBudgetDialog = true },
                        onEditBudget = { editingBudget = it },
                        onDeleteBudget = { pendingDeleteBudget = it },
                        onAddGoal = { showAddGoalDialog = true },
                        onArchiveGoal = { viewModel.archiveGoal(it) },
                        onDeleteGoal = { pendingDeleteGoal = it }
                    )
                    AccountPage.BACKUP -> BackupPage(
                        onExportBackup = {
                            requireDeviceAuth(context, tr("Confirme para exportar os dados", "Confirm to export your data")) {
                                viewModel.loadBackupCode { saved -> exportCode = saved?.takeIf { BackupCode.canonicalOrNull(it) == it } ?: BackupCode.generate() }
                            }
                        },
                        onExportCsv = {
                            requireAuthIfLockEnabled(context, tr("Confirme para exportar os dados", "Confirm to export your data")) {
                                expectExternalFlow(context)
                                csvExportLauncher.launch("movimentos_financas_${System.currentTimeMillis()}.csv")
                            }
                        },
                        onRestore = { showRestoreDialog = true },
                        autoBackup = autoBackupState,
                        onToggleAutoBackup = { enabled ->
                            if (enabled) {
                                requireAuthIfLockEnabled(context, tr("Confirme para ativar a cópia automática", "Confirm to turn on automatic backup")) {
                                    newAutoBackupCode = BackupCode.generate()
                                }
                            } else {
                                AutoBackupJobService.cancel(context)
                                DocumentAutoBackupFolder.releaseAccess(context)
                                viewModel.disableAutoBackup()
                            }
                        },
                        onRunAutoBackup = { viewModel.runAutoBackupNow() },
                        onShowBackupCode = {
                            requireDeviceAuth(context, tr("Confirme para ver o código das cópias", "Confirm to see the backup code")) {
                                viewModel.loadBackupCode { saved ->
                                    if (saved != null) shownBackupCode = saved
                                    else Toast.makeText(context, tr("Não foi possível ler o código. Desliga e volta a ligar a cópia automática.", "The code could not be read. Turn automatic backup off and on again."), Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    )
                    AccountPage.SECURITY -> SecurityPage(
                        uiState = uiState,
                        onToggleBiometrics = requestBiometricToggle,
                        onChangeLockTimeout = requestLockTimeoutChange,
                        onTogglePrivacyMode = { enabled -> requestPrivacyModeChange(context, enabled) { viewModel.setPrivacyMode(it) } }
                    )
                    AccountPage.CAPTURE -> CapturePage(viewModel)
                    AccountPage.VERSION -> VersionPage(
                        uiState = uiState,
                        updateState = updateState,
                        onCheckForUpdates = { viewModel.checkForUpdates(com.financas.app.BuildConfig.VERSION_NAME) },
                        onDownloadUpdate = { viewModel.downloadUpdate(it) },
                        onInstallApk = { viewModel.installApk(it) },
                        onResetDemoData = { viewModel.resetDemoData() },
                        onOpenReleaseNotes = { showReleaseNotesDialog = true }
                    )
                }
            }
        }
    }

    // Dialog: Nova Subcategoria
    if (showAddSubcategoryDialog) {
        AddSubcategoryDialog(viewModel, uiState, targetParentForSubcategory) { showAddSubcategoryDialog = false }
    }

    // Dialog: Apagar Subcategoria
    pendingDeleteSubcategory?.let { sub ->
        DeleteSubcategoryDialog(viewModel, sub) { pendingDeleteSubcategory = null }
    }

    // Dialog: Novo Contexto
    if (showAddContextDialog) {
        AddContextDialog(viewModel) { showAddContextDialog = false }
    }

    // Dialog: Restaurar Backup
    if (showBackupPasswordDialog) {
        BackupPasswordDialog(
            confirmMode = true,
            onDismiss = { showBackupPasswordDialog = false },
            onConfirm = { password ->
                showBackupPasswordDialog = false
                pendingExportPassword = password
                expectExternalFlow(context)
                encryptedExportLauncher.launch("backup_financas_${System.currentTimeMillis()}.finflow")
            },
            onExportPlain = {
                showBackupPasswordDialog = false
                expectExternalFlow(context)
                jsonExportLauncher.launch("backup_financas_${System.currentTimeMillis()}.json")
            }
        )
    }

    newAutoBackupCode?.let { code ->
        BackupCodeDialog(
            code = code,
            confirmLabel = tr("Escolher pasta", "Choose folder"),
            onDismiss = { newAutoBackupCode = null },
            onConfirm = {
                newAutoBackupCode = null
                pendingAutoBackupPassword = code
                expectExternalFlow(context)
                autoBackupFolderLauncher.launch(null)
            }
        )
    }

    exportCode?.let { code ->
        BackupCodeDialog(
            code = code,
            confirmLabel = tr("Exportar", "Export"),
            onDismiss = { exportCode = null },
            onConfirm = {
                exportCode = null
                pendingExportPassword = code
                expectExternalFlow(context)
                encryptedExportLauncher.launch("backup_financas_${System.currentTimeMillis()}.finflow")
            },
            onUseOwnPassword = {
                exportCode = null
                showBackupPasswordDialog = true
            }
        )
    }

    shownBackupCode?.let { code ->
        BackupCodeDialog(code = code, confirmLabel = null, onDismiss = { shownBackupCode = null })
    }

    pendingEncryptedImport?.let { envelope ->
        BackupPasswordDialog(
            confirmMode = false,
            onDismiss = { pendingEncryptedImport = null },
            onConfirm = { password ->
                pendingEncryptedImport = null
                coroutineScope.launch {
                    try {
                        val json = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                            com.financas.app.data.repository.BackupCrypto.open(envelope, password)
                        }
                        viewModel.importJson(json)
                    } catch (e: Exception) {
                        Toast.makeText(context, e.message ?: tr("Não foi possível abrir o backup.", "Could not open the backup."), Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    if (showRestoreDialog) {
        RestoreBackupDialog(
            onPickFile = {
                expectExternalFlow(context)
                filePickerLauncher.launch("*/*")
            },
            onRestoreText = routeImportContent,
            onDismiss = { showRestoreDialog = false }
        )
    }

    // Dialog: Novo Orçamento
    if (showAddBudgetDialog) {
        AddBudgetDialog(viewModel, categoriesAvailableForBudget) { showAddBudgetDialog = false }
    }

    // Dialog: Editar limite do Orçamento
    editingBudget?.let { budget ->
        EditBudgetDialog(viewModel, budget, categoriesById) { editingBudget = null }
    }

    // Dialog: Apagar Orçamento
    pendingDeleteBudget?.let { budget ->
        DeleteBudgetDialog(viewModel, budget) { pendingDeleteBudget = null }
    }

    // Dialog: Nova Meta
    if (showAddGoalDialog) {
        AddGoalDialog(viewModel) { showAddGoalDialog = false }
    }

    // Dialog: Apagar Meta
    pendingDeleteGoal?.let { goal ->
        DeleteGoalDialog(viewModel, goal) { pendingDeleteGoal = null }
    }

    if (showReleaseNotesDialog) {
        ReleaseNotesDialog(
            onDismissRequest = { showReleaseNotesDialog = false }
        )
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            currentName = uiState.userName,
            currentCurrency = uiState.defaultCurrency,
            currentCycleDay = uiState.monthlyCycleDay,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, currency, cycleDay ->
                viewModel.updateUserName(name)
                viewModel.updateDefaultCurrency(currency)
                viewModel.updateMonthlyCycleDay(cycleDay)
            }
        )
    }

    if (showPhotoOptionsDialog) {
        PhotoOptionsDialog(
            hasCustomPhoto = hasCustomPhoto,
            onDismiss = { showPhotoOptionsDialog = false },
            onPickFromGallery = { run {
                        expectExternalFlow(context)
                        photoPickerLauncher.launch("image/*")
                    } },
            onRemovePhoto = {
                viewModel.updateProfilePhoto(null)
                try {
                    val local = context.filesDir.resolve("profile_photo.png")
                    if (local.exists()) local.delete()
                } catch (_: Exception) {}
            }
        )
    }

}

internal fun android.content.Context.findComponentActivity(): androidx.activity.ComponentActivity? {
    var current: android.content.Context? = this
    while (current is android.content.ContextWrapper) {
        if (current is androidx.activity.ComponentActivity) return current
        current = current.baseContext
    }
    return null
}
