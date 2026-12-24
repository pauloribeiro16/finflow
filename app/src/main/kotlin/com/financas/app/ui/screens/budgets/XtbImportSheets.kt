package com.financas.app.ui.screens.budgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.model.XtbParsedReport
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockInput
import com.financas.app.ui.components.BlockSheet
import com.financas.app.ui.components.BlockSwitchRow
import com.financas.app.ui.components.BlockTile
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary

@Composable
fun XtbImportChooserSheet(onDismiss: () -> Unit, onPickFile: () -> Unit, onAnalyzeText: (String) -> Unit) {
    var rawText by remember { mutableStateOf("") }
    BlockSheet(
        title = tr("Importar da XTB", "Import from XTB"),
        subtitle = tr("Lido só neste telemóvel. Atualiza posições sem duplicar.", "Read only on this phone. Updates positions without duplicates."),
        onDismiss = onDismiss
    ) {
        BlockButton(tr("Escolher ficheiro", "Choose file"), onPickFile, Modifier.fillMaxWidth(), leading = Icons.Outlined.FileUpload)
        Text(tr("Aceita .csv, .xlsx e .txt", "Accepts .csv, .xlsx and .txt"), fontSize = 13.sp, color = FinflowTextSecondary)
        BlockInput(
            tr("Ou cola o texto do relatório", "Or paste the report text"),
            rawText,
            { rawText = it },
            Modifier.heightIn(max = 180.dp),
            singleLine = false,
            minHeight = 130.dp
        )
        BlockButton(tr("Analisar texto", "Analyse text"), { onAnalyzeText(rawText) }, Modifier.fillMaxWidth(), BlockPalette.Strong, enabled = rawText.isNotBlank(), height = 52.dp, fontSize = 16.sp)
    }
}

@Composable
fun XtbImportPreviewSheet(report: XtbParsedReport, onDismiss: () -> Unit, onConfirmSync: (importCashOperations: Boolean) -> Unit) {
    var importCashOps by remember { mutableStateOf(true) }
    val isPrivacy = LocalPrivacyMode.current
    val money: (Long) -> String = { MoneyCents.formatCents(it, isPrivacy) }
    BlockSheet(
        title = tr("Confirma o relatório", "Check the report"),
        subtitle = tr("${report.openPositions.size} posições abertas", "${report.openPositions.size} open positions"),
        onDismiss = onDismiss
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            BlockTile(tr("Valor de mercado", "Market value"), money(report.openPositionValueCents), BlockPalette.Sky, Modifier.weight(1f).fillMaxHeight(), valueSize = 20.sp, padding = 12.dp)
            BlockTile(
                tr("Resultado", "Result"),
                signedMoney(report.openPositionProfitCents, isPrivacy),
                if (report.openPositionProfitCents >= 0L) BlockPalette.Mint else BlockPalette.Tomato,
                Modifier.weight(1f).fillMaxHeight(),
                valueSize = 20.sp,
                padding = 12.dp
            )
        }
        report.openPositions.forEach { position ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(position.name, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = FinflowTextPrimary)
                    Text(tr("${position.ticker}, ${position.volume} unidades", "${position.ticker}, ${position.volume} units"), fontSize = 13.sp, color = FinflowTextSecondary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(money(position.currentValueCents), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
                    Text(
                        listOf(signedMoney(position.profitLossCents, isPrivacy), signedPercent(position.profitLossPercentage, isPrivacy)).filter { it.isNotEmpty() }.joinToString(", "),
                        fontSize = 13.sp,
                        color = resultColor(position.profitLossCents)
                    )
                }
            }
        }
        if (report.cashOperations.isNotEmpty()) {
            val income = report.cashOperations.count { it.type.contains("Dividend", ignoreCase = true) || it.type.contains("Interest", ignoreCase = true) }
            BlockSwitchRow(
                tr("Registar dividendos e juros", "Record dividends and interest"),
                importCashOps,
                { importCashOps = it },
                subtitle = tr("$income movimentos encontrados, sem repetir", "$income transactions found, no repeats")
            )
        }
        BlockButton(tr("Confirmar importação", "Confirm import"), { onConfirmSync(importCashOps) }, Modifier.fillMaxWidth())
    }
}
