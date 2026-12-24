package com.financas.app.ui.screens.budgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.Update
import com.financas.app.core.i18n.tr
import com.financas.app.data.entity.InvestmentAssetEntity
import com.financas.app.domain.model.InvestmentType
import com.financas.app.domain.model.MoneyCents
import com.financas.app.ui.components.BlockButton
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockChipRow
import com.financas.app.ui.components.BlockDialog
import com.financas.app.ui.components.BlockInput
import com.financas.app.ui.components.BlockLabel
import com.financas.app.ui.components.BlockOptionRow
import com.financas.app.ui.components.BlockSheet
import com.financas.app.ui.components.BlockSwitchRow
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowCoral
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import java.util.Locale

private val DecimalKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
fun MarketQuotesDisclosureDialog(onDismiss: () -> Unit, onConfirm: (enableDaily: Boolean) -> Unit) {
    var enableDaily by remember { mutableStateOf(false) }
    BlockDialog(
        title = tr("Consultar cotações", "Fetch quotes"),
        onDismiss = onDismiss,
        confirmLabel = tr("Consultar", "Fetch"),
        onConfirm = { onConfirm(enableDaily) }
    ) {
        Text(
            tr("Para estimar o valor atual, o Finflow pede ao Yahoo Finance (query1.finance.yahoo.com) a cotação de cada ticker que guardou. O Yahoo fica a saber esses tickers e o endereço IP do telemóvel. Não são enviadas quantidades, valores nem dados pessoais.", "To estimate the current value, Finflow asks Yahoo Finance (query1.finance.yahoo.com) for the quote of each ticker you saved. Yahoo learns those tickers and the phone's IP address. No quantities, amounts or personal data are sent."),
            fontSize = 15.sp,
            lineHeight = 21.sp,
            color = FinflowTextPrimary
        )
        BlockSwitchRow(tr("Atualizar uma vez por dia", "Update once a day"), enableDaily, { enableDaily = it })
    }
}

@Composable
fun AddMoneyDialog(asset: InvestmentAssetEntity, onDismiss: () -> Unit, onConfirm: (Long) -> Unit) {
    var amountText by remember { mutableStateOf("") }
    val amountCents = parseEuroToCents(amountText)
    BlockDialog(
        title = tr("Reforçar", "Top up"),
        subtitle = asset.name,
        onDismiss = onDismiss,
        confirmLabel = tr("Reforçar", "Top up"),
        confirmEnabled = amountCents > 0L,
        onConfirm = { onConfirm(amountCents) }
    ) {
        BlockInput(tr("Valor do reforço (€)", "Top-up amount (€)"), amountText, { amountText = it }, placeholder = "100,00", keyboardOptions = DecimalKeyboard)
        Text(
            tr("Soma ao capital investido e ao valor atual. Fica registado como transferência, não como despesa.", "Adds to the invested capital and the current value. Recorded as a transfer, not an expense."),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = FinflowTextSecondary
        )
    }
}

@Composable
fun AllocateAssetDialog(
    source: InvestmentAssetEntity,
    targets: List<InvestmentAssetEntity>,
    onDismiss: () -> Unit,
    onConfirm: (String, Long) -> Unit
) {
    val isPrivacy = LocalPrivacyMode.current
    val money: (Long) -> String = { MoneyCents.formatCents(it, isPrivacy) }
    val maxCents = source.currentValueCents
    var selectedTargetId by remember { mutableStateOf<String?>(null) }
    var amountText by remember { mutableStateOf(MoneyCents.formatForInput(maxCents)) }
    val amountCents = parseEuroToCents(amountText)

    BlockDialog(
        title = tr("Alocar saldo", "Allocate balance"),
        subtitle = tr("${source.name}, disponível ${money(maxCents)}", "${source.name}, ${money(maxCents)} available"),
        onDismiss = onDismiss,
        confirmLabel = tr("Alocar", "Allocate"),
        confirmEnabled = selectedTargetId != null && amountCents in 1L..maxCents,
        onConfirm = { selectedTargetId?.let { onConfirm(it, amountCents) } }
    ) {
        BlockLabel(tr("Para onde vai", "Where it goes"))
        if (targets.isEmpty()) {
            Text(tr("Ainda não tens outras aplicações. Cria primeiro uma em \"Nova aplicação\".", "You don't have other holdings yet. First create one under \"New holding\"."), fontSize = 15.sp, lineHeight = 21.sp, color = FinflowTextPrimary)
        }
        targets.forEach { target ->
            BlockOptionRow(target.name, selected = selectedTargetId == target.id, secondary = target.institution) { selectedTargetId = target.id }
        }
        BlockInput(tr("Valor a alocar (€)", "Amount to allocate (€)"), amountText, { amountText = it }, keyboardOptions = DecimalKeyboard)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("25%" to maxCents / 4L, "50%" to maxCents / 2L, "75%" to maxCents * 3L / 4L, tr("Tudo", "All") to maxCents).forEach { (label, cents) ->
                BlockButton(
                    label,
                    onClick = { amountText = MoneyCents.formatForInput(cents) },
                    modifier = Modifier.weight(1f),
                    colors = if (amountCents == cents) BlockPalette.Strong else BlockPalette.Neutral,
                    height = 48.dp,
                    fontSize = 14.sp
                )
            }
        }
        if (amountCents > maxCents) {
            Text(tr("O valor passa o saldo disponível de ${money(maxCents)}.", "The amount is over the available ${money(maxCents)}."), fontSize = 14.sp, color = FinflowCoral)
        } else if (amountCents in 1L until maxCents) {
            Text(tr("Ficam ${money(maxCents - amountCents)} em espera para alocares depois.", "${money(maxCents - amountCents)} stays on hold for later."), fontSize = 14.sp, color = FinflowTextSecondary)
        }
    }
}

@Composable
fun AddEditInvestmentSheet(
    initialAsset: InvestmentAssetEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        type: String,
        institution: String,
        investedCents: Long,
        currentValueCents: Long,
        monthlyContributionCents: Long,
        notes: String,
        ticker: String?,
        units: Double?
    ) -> Unit
) {
    var name by remember { mutableStateOf(initialAsset?.name ?: "") }
    var selectedType by remember { mutableStateOf(initialAsset?.let { InvestmentType.fromKey(it.type) } ?: InvestmentType.PPR) }
    var institution by remember { mutableStateOf(initialAsset?.institution ?: "") }
    var investedText by remember { mutableStateOf(initialAsset?.let { MoneyCents.formatForInput(it.investedCents) } ?: "") }
    var currentValueText by remember { mutableStateOf(initialAsset?.let { MoneyCents.formatForInput(it.currentValueCents) } ?: "") }
    var monthlyText by remember { mutableStateOf(initialAsset?.let { if (it.monthlyContributionCents > 0) MoneyCents.formatForInput(it.monthlyContributionCents) else "" } ?: "") }
    var ticker by remember { mutableStateOf(initialAsset?.ticker ?: "") }
    var unitsText by remember { mutableStateOf(initialAsset?.units?.let { String.format(Locale.ROOT, "%.4f", it) } ?: "") }
    var notes by remember { mutableStateOf(initialAsset?.notes ?: "") }
    var nameError by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    BlockSheet(
        title = if (initialAsset == null) tr("Nova aplicação", "New holding") else tr("Editar aplicação", "Edit holding"),
        onDismiss = onDismiss
    ) {
        BlockLabel(tr("Tipo", "Type"))
        BlockChipRow {
            InvestmentType.entries.forEach { type -> BlockChip(type.localizedLabel(), selected = selectedType == type) { selectedType = type } }
        }
        BlockInput(
            tr("Nome", "Name"),
            name,
            {
                name = it
                if (it.isNotBlank()) nameError = false
            },
            placeholder = tr("Ex.: ETF mundial", "E.g. World ETF"),
            error = if (nameError) tr("Escreve o nome da aplicação", "Enter the holding name") else null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        BlockInput(tr("Banco ou corretora", "Bank or broker"), institution, { institution = it }, placeholder = tr("Ex.: XTB", "E.g. XTB"), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
        BlockChipRow {
            listOf("Optimize", "XTB", "CGD", "Trade Republic", "Banco Invest", "IGCP / CTT").forEach { option ->
                BlockChip(option, selected = institution == option) { institution = option }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BlockInput(tr("Investido (€)", "Invested (€)"), investedText, { investedText = it }, Modifier.weight(1f), keyboardOptions = DecimalKeyboard)
            BlockInput(tr("Vale hoje (€)", "Worth today (€)"), currentValueText, { currentValueText = it }, Modifier.weight(1f), keyboardOptions = DecimalKeyboard)
        }
        BlockInput(tr("Reforço por mês em € (opcional)", "Monthly top-up in € (optional)"), monthlyText, { monthlyText = it }, keyboardOptions = DecimalKeyboard)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BlockInput("Ticker (Yahoo)", ticker, { ticker = it.uppercase() }, Modifier.weight(1f), placeholder = tr("opcional", "optional"))
            BlockInput(tr("Unidades", "Units"), unitsText, { unitsText = it.replace(',', '.') }, Modifier.weight(1f), placeholder = tr("opcional", "optional"), keyboardOptions = DecimalKeyboard)
        }
        BlockInput(
            tr("Notas (opcional)", "Notes (optional)"),
            notes,
            { notes = it },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )
        BlockButton(
            if (initialAsset == null) tr("Guardar aplicação", "Save holding") else tr("Guardar alterações", "Save changes"),
            modifier = Modifier.fillMaxWidth(),
            onClick = save@{
                focusManager.clearFocus()
                if (name.isBlank()) {
                    nameError = true
                    return@save
                }
                val investedCents = parseEuroToCents(investedText)
                val rawValueCents = parseEuroToCents(currentValueText)
                val valueCents = if (rawValueCents > 0L) rawValueCents else investedCents
                val finalInvestedCents = if (investedCents > 0L) investedCents else valueCents
                val monthlyCents = parseEuroToCents(monthlyText)
                val finalTicker = ticker.trim().takeIf { it.isNotBlank() }
                val finalUnits = unitsText.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
                onSave(
                    name.trim(),
                    selectedType.key,
                    institution.trim().ifBlank { "Geral" },
                    finalInvestedCents,
                    valueCents,
                    monthlyCents,
                    notes.trim(),
                    finalTicker,
                    finalUnits
                )
            }
        )
    }
}

@Composable
fun QuickUpdateAssetDialog(asset: InvestmentAssetEntity, onDismiss: () -> Unit, onUpdate: (Long) -> Unit) {
    var amountText by remember { mutableStateOf(MoneyCents.formatForInput(asset.currentValueCents)) }
    BlockDialog(
        title = tr("Atualizar saldo", "Update balance"),
        subtitle = tr("${asset.name}, antes ${MoneyCents.formatCents(asset.currentValueCents, LocalPrivacyMode.current)}", "${asset.name}, was ${MoneyCents.formatCents(asset.currentValueCents, LocalPrivacyMode.current)}"),
        onDismiss = onDismiss,
        confirmLabel = tr("Atualizar", "Update"),
        confirmEnabled = amountText.isNotBlank(),
        onConfirm = {
            val cents = parseEuroToCents(amountText)
            if (cents >= 0L) onUpdate(cents)
        }
    ) {
        BlockInput(tr("Quanto vale hoje (€)", "Worth today (€)"), amountText, { amountText = it }, keyboardOptions = DecimalKeyboard)
    }
}
