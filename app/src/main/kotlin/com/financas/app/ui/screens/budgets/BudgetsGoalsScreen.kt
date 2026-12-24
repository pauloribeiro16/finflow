package com.financas.app.ui.screens.budgets

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.financas.app.FinancasApplication
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.InvestmentAssetEntity
import com.financas.app.domain.model.InvestmentType
import com.financas.app.domain.model.XtbParsedReport
import com.financas.app.domain.usecase.InvestmentTransferRules
import com.financas.app.ui.components.BlockSegmented
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalAppStrings
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockColor
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowBackground
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.util.readTextLimited
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsGoalsScreen(
    viewModel: BudgetsViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isPrivacyMode = LocalPrivacyMode.current
    val isEnglish = language == AppLanguage.EN
    var showAddBudgetDialog by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var showAddAssetDialog by remember { mutableStateOf(false) }
    var editingAsset by remember { mutableStateOf<InvestmentAssetEntity?>(null) }
    var quickUpdateAsset by remember { mutableStateOf<InvestmentAssetEntity?>(null) }
    var allocatingAsset by remember { mutableStateOf<InvestmentAssetEntity?>(null) }
    var addingMoneyAsset by remember { mutableStateOf<InvestmentAssetEntity?>(null) }
    var showXtbChooserSheet by remember { mutableStateOf(false) }
    var pendingXtbReport by remember { mutableStateOf<XtbParsedReport?>(null) }
    var xtbStatusMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val profileStore = remember(context) {
        (context.applicationContext as? com.financas.app.FinancasApplication)?.container?.userProfileStore
    }
    var showMarketDisclosure by remember { mutableStateOf(false) }
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val content = com.financas.app.ui.util.readTextLimited(context, it)
                if (content.isNotBlank()) {
                    val report = viewModel.parseXtbReport(content)
                    if (report.openPositions.isNotEmpty() || report.cashOperations.isNotEmpty()) {
                        pendingXtbReport = report
                        showXtbChooserSheet = false
                    } else {
                        xtbStatusMessage = tr("Ficheiro XTB não reconhecido ou sem dados.", "XTB file not recognised or empty.")
                    }
                }
            } catch (e: Exception) {
                xtbStatusMessage = tr("Erro ao ler ficheiro: ${e.message}", "Error reading file: ${e.message}")
            }
        }
    }

    Column(modifier = modifier.fillMaxSize().background(FinflowBackground).padding(horizontal = 16.dp)) {
        BlockSegmented(
            options = WealthTab.entries.map { it to it.localizedTitle(strings) },
            selected = uiState.selectedTab,
            onSelect = { viewModel.selectTab(it) }
        )
        xtbStatusMessage?.let { message ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clip(FinflowShapes.Control).background(BlockPalette.Sun.container).padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(message, fontSize = 14.sp, lineHeight = 19.sp, color = BlockPalette.Sun.content, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
                IconButton(onClick = { xtbStatusMessage = null }) {
                    Icon(Icons.Outlined.Close, contentDescription = tr("Fechar", "Close"), tint = BlockPalette.Sun.content)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 14.dp)
        ) {
            when (uiState.selectedTab) {
                WealthTab.INVESTMENTS -> {
                    InvestmentsTabContent(
                        uiState = uiState,
                        onSelectFilter = { viewModel.selectAssetTypeFilter(it) },
                        onAddNewAsset = { showAddAssetDialog = true },
                        onImportXtb = { showXtbChooserSheet = true },
                        onSyncMarket = {
                            if (profileStore?.isMarketQuotesDisclosureAccepted() == true) {
                                viewModel.syncMarketQuotes()
                            } else {
                                showMarketDisclosure = true
                            }
                        },
                        onEditAsset = { editingAsset = it },
                        onQuickUpdate = { quickUpdateAsset = it },
                        onAllocate = { allocatingAsset = it },
                        onAddMoney = { addingMoneyAsset = it },
                        onDeleteAsset = { viewModel.deleteInvestmentAsset(it.id) }
                    )
                }
                WealthTab.GOALS -> {
                    GoalsTabContent(
                        uiState = uiState,
                        onAddNewGoal = { showAddGoalDialog = true }
                    )
                }
                WealthTab.BUDGETS -> {
                    BudgetsTabContent(
                        uiState = uiState,
                        onAddNewBudget = { showAddBudgetDialog = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // BottomSheet: Criar/Editar Aplicação de Investimento
    if (showAddAssetDialog || editingAsset != null) {
        val targetAsset = editingAsset
        AddEditInvestmentSheet(
            initialAsset = targetAsset,
            onDismiss = {
                showAddAssetDialog = false
                editingAsset = null
            },
            onSave = { name, type, inst, investedCents, valueCents, monthlyCents, notes, ticker, units ->
                viewModel.saveInvestmentAsset(
                    id = targetAsset?.id,
                    name = name,
                    type = type,
                    institution = inst,
                    investedCents = investedCents,
                    currentValueCents = valueCents,
                    monthlyContributionCents = monthlyCents,
                    notes = notes,
                    ticker = ticker,
                    units = units
                )
                showAddAssetDialog = false
                editingAsset = null
            }
        )
    }

    if (showMarketDisclosure) {
        MarketQuotesDisclosureDialog(
            onDismiss = { showMarketDisclosure = false },
            onConfirm = { enableDaily ->
                showMarketDisclosure = false
                profileStore?.setMarketQuotesDisclosureAccepted(true)
                profileStore?.setMarketQuotesAutoSyncEnabled(enableDaily)
                viewModel.syncMarketQuotes()
            }
        )
    }

    addingMoneyAsset?.let { target ->
        AddMoneyDialog(
            asset = target,
            onDismiss = { addingMoneyAsset = null },
            onConfirm = { cents ->
                viewModel.addMoneyToAsset(target.id, cents)
                addingMoneyAsset = null
            }
        )
    }

    allocatingAsset?.let { source ->
        AllocateAssetDialog(
            source = source,
            targets = uiState.investmentAssets.filter { it.id != source.id && !it.archived && !InvestmentTransferRules.isHoldingAsset(it) },
            onDismiss = { allocatingAsset = null },
            onConfirm = { targetId, cents ->
                viewModel.allocateAsset(source.id, targetId, cents)
                allocatingAsset = null
            }
        )
    }

    // Dialog: Atualização Rápida de Saldo de Ativo
    if (quickUpdateAsset != null) {
        val asset = quickUpdateAsset!!
        QuickUpdateAssetDialog(
            asset = asset,
            onDismiss = { quickUpdateAsset = null },
            onUpdate = { newCents ->
                viewModel.updateAssetValue(asset.id, newCents)
                quickUpdateAsset = null
            }
        )
    }

    // BottomSheet: Escolher Ficheiro ou Colar Texto XTB
    if (showXtbChooserSheet) {
        XtbImportChooserSheet(
            onDismiss = { showXtbChooserSheet = false },
            onPickFile = {
                com.financas.app.ui.screens.account.expectExternalFlow(context)
                filePickerLauncher.launch("*/*")
            },
            onAnalyzeText = { text ->
                val report = viewModel.parseXtbReport(text)
                if (report.openPositions.isNotEmpty() || report.cashOperations.isNotEmpty()) {
                    pendingXtbReport = report
                    showXtbChooserSheet = false
                } else {
                    xtbStatusMessage = tr("Texto XTB não reconhecido ou sem dados.", "XTB text not recognised or empty.")
                }
            }
        )
    }

    // BottomSheet: Pré-visualização e Confirmação de Sincronização XTB
    if (pendingXtbReport != null) {
        val report = pendingXtbReport!!
        XtbImportPreviewSheet(
            report = report,
            onDismiss = { pendingXtbReport = null },
            onConfirmSync = { importCashOperations ->
                viewModel.importXtbReport(report, importCashOperations) { result ->
                    pendingXtbReport = null
                    xtbStatusMessage = tr(
                        "XTB sincronizado: ${result.updatedAssetsCount} atualizados, ${result.newAssetsCount} novos, ${result.importedTransactionsCount} movimentos (${result.skippedTransactionsCount} duplicados ignorados).",
                        "XTB synced: ${result.updatedAssetsCount} updated, ${result.newAssetsCount} new, ${result.importedTransactionsCount} transactions (${result.skippedTransactionsCount} duplicates skipped)."
                    )
                }
            }
        )
    }

    // Dialog: Criar Orçamento de Categoria
    if (showAddBudgetDialog) {
        AddBudgetDialog(
            categories = uiState.allCategories,
            onDismiss = { showAddBudgetDialog = false },
            onConfirm = { catId, limitCents ->
                viewModel.saveBudget(catId, limitCents)
                showAddBudgetDialog = false
            }
        )
    }

    // Dialog: Criar Meta de Poupança
    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onConfirm = { name, targetCents ->
                viewModel.saveGoal(name, targetCents, null)
                showAddGoalDialog = false
            }
        )
    }
}

@Composable
internal fun blockForInvestmentType(type: InvestmentType): BlockColor = when (type) {
    InvestmentType.ETF -> BlockPalette.Sky
    InvestmentType.PPR -> BlockPalette.Sun
    InvestmentType.CERTIFICADOS_AFORRO -> BlockPalette.Mint
    InvestmentType.DEPOSITO_PRAZO -> BlockPalette.Pink
    InvestmentType.CRYPTO -> BlockPalette.Lilac
    InvestmentType.OUTRO -> BlockPalette.Stone
}

internal fun InvestmentType.localizedLabel(): String = when (this) {
    InvestmentType.DEPOSITO_PRAZO -> tr(label, "Term deposit")
    InvestmentType.CERTIFICADOS_AFORRO -> tr(label, "Savings certificates")
    InvestmentType.CRYPTO -> tr(label, "Crypto")
    InvestmentType.OUTRO -> tr(label, "Other")
    InvestmentType.PPR, InvestmentType.ETF -> label
}

fun parseEuroToCents(text: String): Long {
    val clean = text.replace("€", "").replace("+", "").replace(Regex("\\s+"), "").trim()
    if (clean.isBlank()) return 0L

    val normalized = if (clean.contains(".") && clean.contains(",")) {
        if (clean.lastIndexOf(",") > clean.lastIndexOf(".")) {
            // Portuguese format: 1.250,50 -> 1250.50
            clean.replace(".", "").replace(",", ".")
        } else {
            // US format: 1,250.50 -> 1250.50
            clean.replace(",", "")
        }
    } else if (clean.contains(",")) {
        // Only comma: 1250,50 -> 1250.50
        clean.replace(",", ".")
    } else if (clean.contains(".")) {
        val parts = clean.split(".")
        if (parts.size > 2) {
            // Multiple dots: 1.000.000 -> 1000000
            clean.replace(".", "")
        } else if (parts[1].length == 3 && parts[1].all { it.isDigit() }) {
            // Single dot with exactly 3 digits in PT context: 2.400 -> 2400 or 9.500 -> 9500
            clean.replace(".", "")
        } else {
            // US decimal dot: 2400.50 or 24.5
            clean
        }
    } else {
        clean
    }

    val value = normalized.toDoubleOrNull() ?: 0.0
    return Math.round(value * 100.0)
}
