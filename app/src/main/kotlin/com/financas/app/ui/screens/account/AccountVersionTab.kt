package com.financas.app.ui.screens.account

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.Database
import com.financas.app.BuildConfig
import com.financas.app.FinancasApplication
import com.financas.app.core.i18n.tr
import com.financas.app.core.version.AppReleaseManager
import com.financas.app.data.updater.UpdateUiState
import com.financas.app.domain.model.AppUpdateInfo
import com.financas.app.ui.components.BigAmount
import com.financas.app.ui.components.BlockBar
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockCard
import com.financas.app.ui.components.BlockDialog
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.components.BlockSwitchRow
import com.financas.app.ui.i18n.LocalAppStrings
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import java.io.File
import kotlinx.coroutines.launch

@Composable
internal fun ReleaseNotesDialog(onDismissRequest: () -> Unit) {
    BlockDialog(
        title = tr("O que mudou", "What changed"),
        subtitle = tr("Estás na versão ${AppReleaseManager.CURRENT_VERSION}", "You are on version ${AppReleaseManager.CURRENT_VERSION}"),
        dismissLabel = tr("Fechar", "Close"),
        onDismiss = onDismissRequest
    ) {
        LazyColumn(modifier = Modifier.fillMaxWidth().height(440.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AppReleaseManager.RELEASES) { release ->
                BlockCard {
                    Text("${release.version}, ${release.date}", fontSize = 13.sp, color = FinflowTextSecondary)
                    Text(release.title, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
                    Text(release.description, fontSize = 14.sp, lineHeight = 19.sp, color = FinflowTextPrimary, modifier = Modifier.padding(vertical = 4.dp))
                    release.changes.forEach { change ->
                        Text(change, fontSize = 14.sp, lineHeight = 19.sp, color = FinflowTextSecondary, modifier = Modifier.padding(top = 5.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun VersionPage(
    uiState: AccountUiState,
    updateState: UpdateUiState,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (AppUpdateInfo) -> Unit,
    onInstallApk: (File) -> Unit,
    onResetDemoData: () -> Unit,
    onOpenReleaseNotes: () -> Unit
) {
    val versionContext = LocalContext.current
    val profileStore = remember(versionContext) {
        (versionContext.applicationContext as? com.financas.app.FinancasApplication)?.container?.userProfileStore
    }
    var autoUpdateCheck by remember { mutableStateOf(profileStore?.isAutoUpdateCheckEnabled() ?: true) }
    var marketQuotesAutoSync by remember { mutableStateOf(profileStore?.isMarketQuotesAutoSyncEnabled() ?: false) }

    BlockCard(colors = BlockPalette.Stone) {
        Text("Finflow", fontSize = 15.sp, color = BlockPalette.Stone.content)
        BigAmount(BuildConfig.VERSION_NAME, size = 40.sp, color = BlockPalette.Stone.content)
        Text(tr("Compilação ${BuildConfig.VERSION_CODE}", "Build ${BuildConfig.VERSION_CODE}"), fontSize = 14.sp, color = BlockPalette.Stone.content)
    }
    UpdateBlock(updateState, onCheckForUpdates, onDownloadUpdate, onInstallApk)
    BlockButton(tr("O que mudou", "What changed"), onOpenReleaseNotes, Modifier.fillMaxWidth(), BlockPalette.Neutral, height = 52.dp, fontSize = 16.sp)

    if (BuildConfig.IS_DEMO) {
        BlockCard(colors = BlockPalette.Lilac) {
            Text(tr("Modo demonstração", "Demo mode"), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = BlockPalette.Lilac.content)
            Text(tr("Os dados desta app são inventados.", "The data in this app is made up."), fontSize = 14.sp, color = BlockPalette.Lilac.content, modifier = Modifier.padding(bottom = 10.dp))
            BlockButton(tr("Repor dados de demonstração", "Reset demo data"), onResetDemoData, Modifier.fillMaxWidth(), BlockPalette.Ink, height = 52.dp, fontSize = 16.sp)
        }
    }

    BlockSection(tr("Ligações à internet", "Internet connections"), Modifier.padding(top = 12.dp))
    BlockSwitchRow(
        tr("Procurar atualizações ao abrir", "Check for updates on launch"),
        autoUpdateCheck,
        {
            autoUpdateCheck = it
            profileStore?.setAutoUpdateCheckEnabled(it)
        },
        subtitle = tr("Contacta o GitHub (api.github.com) para ver se há uma versão nova. Nenhum dado financeiro é enviado.", "Contacts GitHub (api.github.com) to check for a new version. No financial data is sent.")
    )
    BlockSwitchRow(
        tr("Cotações automáticas", "Automatic quotes"),
        marketQuotesAutoSync,
        {
            marketQuotesAutoSync = it
            profileStore?.setMarketQuotesAutoSyncEnabled(it)
        },
        subtitle = tr("Uma vez por dia, ao abrir Investimentos, envia ao Yahoo Finance os tickers que guardou para estimar o valor atual. Não envia quantidades nem valores. Desligado: só consulta quando tocar em \"Cotações\".", "Once a day, when you open Investments, sends the tickers you saved to Yahoo Finance to estimate the current value. No quantities or amounts are sent. Off: only fetches when you tap \"Quotes\".")
    )

    BlockSection(tr("Neste telemóvel", "On this phone"), Modifier.padding(top = 12.dp))
    SystemLine(tr("Movimentos gravados", "Saved transactions"), uiState.totalTransactionsCount.toString())
    SystemLine(tr("Categorias principais", "Main categories"), uiState.parentCategories.size.toString())
    SystemLine(tr("Base de dados", "Database"), tr("SQLite, sem servidor", "SQLite, no server"))

    BlockSection(tr("Aviso legal", "Legal notice"), Modifier.padding(top = 12.dp))
    Text(
        tr("O Finflow é uma ferramenta de gestão e organização pessoal offline. Os cálculos, estimativas de poupança, taxas de esforço e benefícios fiscais de PPR (art. 21º do EBF) têm finalidade meramente pedagógica e indicativa, não constituindo consultoria financeira, jurídica ou fiscal.", "Finflow is an offline personal management and organisation tool. The calculations, savings estimates, effort rates and PPR tax benefits (art. 21 of the EBF) are for educational and indicative purposes only and do not constitute financial, legal or tax advice."),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = FinflowTextSecondary
    )
}

@Composable
private fun UpdateBlock(
    state: UpdateUiState,
    onCheck: () -> Unit,
    onDownload: (AppUpdateInfo) -> Unit,
    onInstall: (File) -> Unit
) {
    val strings = LocalAppStrings.current
    val wide = Modifier.fillMaxWidth()
    when (state) {
        is UpdateUiState.Idle -> BlockButton(strings.checkForUpdates, onCheck, wide, BlockPalette.Strong, height = 52.dp, fontSize = 16.sp)
        is UpdateUiState.Checking -> BlockButton(strings.checkingForUpdates, {}, wide, BlockPalette.Neutral, enabled = false, height = 52.dp, fontSize = 16.sp)
        is UpdateUiState.UpToDate -> BlockCard(colors = BlockPalette.Mint, onClick = onCheck) {
            Text(strings.updateUpToDate, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = BlockPalette.Mint.content)
            Text(tr("Toca para procurar outra vez", "Tap to check again"), fontSize = 14.sp, color = BlockPalette.Mint.content)
        }
        is UpdateUiState.Available -> BlockCard(colors = BlockPalette.Sky) {
            Text("${strings.updateAvailableTitle} (${state.info.tagName})", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = BlockPalette.Sky.content)
            if (state.info.releaseNotes.isNotBlank()) {
                Text(state.info.releaseNotes.take(200), fontSize = 14.sp, lineHeight = 19.sp, color = BlockPalette.Sky.content, modifier = Modifier.padding(vertical = 6.dp))
            }
            BlockButton(strings.updateDownloadButton, { onDownload(state.info) }, wide, BlockPalette.Ink, height = 52.dp, fontSize = 16.sp)
        }
        is UpdateUiState.Downloading -> BlockCard {
            Text("${strings.updateDownloading} ${state.progressPercent}%", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = FinflowTextPrimary)
            BlockBar(state.progressPercent / 100f, BlockPalette.Sky.container, Modifier.padding(top = 8.dp))
        }
        is UpdateUiState.ReadyToInstall -> BlockButton(strings.updateReadyToInstall, { onInstall(state.apkFile) }, wide)
        is UpdateUiState.Error -> BlockCard(colors = BlockPalette.Sun, onClick = onCheck) {
            Text(state.message, fontSize = 15.sp, lineHeight = 20.sp, color = BlockPalette.Sun.content)
            Text(tr("Toca para tentar outra vez", "Tap to try again"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = BlockPalette.Sun.content)
        }
    }
}

@Composable
private fun SystemLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, fontSize = 15.sp, color = FinflowTextSecondary, modifier = Modifier.weight(1f))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = FinflowTextPrimary)
    }
}
