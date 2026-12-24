package com.financas.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalAppStrings
import com.financas.app.ui.theme.AccentBlue
import com.financas.app.ui.theme.DarkSurface
import com.financas.app.ui.theme.DarkSurfaceHighlight
import com.financas.app.ui.theme.DarkSurfaceVariant
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.theme.FinflowTextInverse
import com.financas.app.ui.theme.TextPrimary
import com.financas.app.ui.theme.TextSecondary
import com.financas.app.ui.util.DateDropdownUtils
import java.time.LocalDate

@Composable
fun MonthSelector(
    monthTitle: String,
    selectedYearMonth: Int,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectYearMonth: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalAppLanguage.current
    val localizedTitle = remember(selectedYearMonth, monthTitle, language) {
        if (selectedYearMonth > 0) {
            val year = selectedYearMonth / 100
            val month = selectedYearMonth % 100
            val ym = java.time.YearMonth.of(year, month)
            val formatter = java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", language.locale)
            ym.format(formatter).replaceFirstChar { if (it.isLowerCase()) it.titlecase(language.locale) else it.toString() }
        } else {
            monthTitle
        }
    }
    var showDialog by remember { mutableStateOf(false) }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPreviousMonth, modifier = Modifier.size(40.dp, 48.dp)) {
            Icon(Icons.Outlined.ChevronLeft, contentDescription = tr("Mês anterior", "Previous month"), tint = TextPrimary)
        }
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .heightIn(min = 44.dp)
                .clip(FinflowShapes.Control)
                .clickable { showDialog = true }
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = localizedTitle,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = tr("Selecionar mês", "Select month"), tint = TextPrimary)
        }
        IconButton(onClick = onNextMonth, modifier = Modifier.size(40.dp, 48.dp)) {
            Icon(Icons.Outlined.ChevronRight, contentDescription = tr("Mês seguinte", "Next month"), tint = TextPrimary)
        }
    }

    if (showDialog) {
        MonthPickerDialog(
            currentYearMonth = selectedYearMonth,
            onDismiss = { showDialog = false },
            onMonthSelected = { ym ->
                onSelectYearMonth(ym)
                showDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthPickerDialog(
    currentYearMonth: Int,
    onDismiss: () -> Unit,
    onMonthSelected: (Int) -> Unit
) {
    val initialYear = currentYearMonth / 100
    val initialMonth = currentYearMonth % 100
    var activeYear by remember { mutableIntStateOf(initialYear) }
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isEnglish = language == AppLanguage.EN

    BasicAlertDialog(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .clip(FinflowShapes.Card)
                .background(DarkSurface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (isEnglish) "Select month and year" else "Selecionar mês e ano",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            // Year selector chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateDropdownUtils.DEFAULT_YEARS.forEach { year ->
                    val isSelected = year == activeYear
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(FinflowShapes.Control)
                            .background(if (isSelected) AccentBlue else DarkSurfaceVariant)
                            .clickable { activeYear = year }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = year.toString(),
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) FinflowTextInverse else TextSecondary
                        )
                    }
                }
            }

            // 12 Months in 4x3 Grid
            val months = DateDropdownUtils.getMonthShortNames(isEnglish)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (row in 0 until 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0 until 4) {
                            val monthIdx = row * 4 + col + 1
                            val monthLabel = months[monthIdx - 1]
                            val isCurrentSelection = (activeYear == initialYear && monthIdx == initialMonth)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(FinflowShapes.Control)
                                    .background(
                                        when {
                                            isCurrentSelection -> AccentBlue
                                            else -> DarkSurfaceHighlight
                                        }
                                    )
                                    .clickable {
                                        onMonthSelected(activeYear * 100 + monthIdx)
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = monthLabel,
                                    fontSize = 13.sp,
                                    fontWeight = if (isCurrentSelection) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCurrentSelection) FinflowTextInverse else TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Footer actions: "Current month" and "Cancel"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        val now = LocalDate.now()
                        onMonthSelected(now.year * 100 + now.monthValue)
                    }
                ) {
                    Text(if (isEnglish) "Current month" else "Mês atual", color = AccentBlue, fontSize = 13.sp)
                }

                TextButton(onClick = onDismiss) {
                    Text(strings.cancel, color = TextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}
