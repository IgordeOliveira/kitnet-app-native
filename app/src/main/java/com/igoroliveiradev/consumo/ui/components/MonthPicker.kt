package com.igoroliveiradev.consumo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.igoroliveiradev.consumo.domain.format.MONTH_SHORT_NAMES
import com.igoroliveiradev.consumo.domain.format.formatMonthYear
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme
import java.util.Calendar

object MonthPickerTags {
    const val CHIP = "monthPicker.chip"
    const val YEAR = "monthPicker.year"
    const val PREV_YEAR = "monthPicker.prevYear"
    const val NEXT_YEAR = "monthPicker.nextYear"
    fun month(index: Int) = "monthPicker.month.$index"
}

private fun thisYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

/**
 * Porta de `kitnetapp/src/components/MonthPicker.tsx`.
 *
 * O mês/ano selecionados vêm por parâmetro e a escolha sai por [onChange] (`month` 0..11).
 * Só a abertura do diálogo e o ano em rascunho são estado interno de UI.
 * O ano do diálogo não passa de [maxYear] (ano atual).
 */
@Composable
fun MonthPicker(
    month: Int,
    year: Int,
    onChange: (month: Int, year: Int) -> Unit,
    modifier: Modifier = Modifier,
    maxYear: Int = thisYear(),
) {
    var open by remember { mutableStateOf(false) }
    var draftYear by remember { mutableIntStateOf(year) }
    val colors = MaterialTheme.colorScheme

    Surface(
        onClick = {
            draftYear = year
            open = true
        },
        modifier = modifier.testTag(MonthPickerTags.CHIP),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.5.dp, colors.primary),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                formatMonthYear(month, year),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    if (open) {
        MonthPickerDialog(
            selectedMonth = month,
            selectedYear = year,
            draftYear = draftYear,
            maxYear = maxYear,
            onDraftYearChange = { draftYear = it },
            onSelect = { m ->
                onChange(m, draftYear)
                open = false
            },
            onDismiss = { open = false },
        )
    }
}

@Composable
private fun MonthPickerDialog(
    selectedMonth: Int,
    selectedYear: Int,
    draftYear: Int,
    maxYear: Int,
    onDraftYearChange: (Int) -> Unit,
    onSelect: (month: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        MonthPickerSheet(selectedMonth, selectedYear, draftYear, maxYear, onDraftYearChange, onSelect)
    }
}

@Composable
private fun MonthPickerSheet(
    selectedMonth: Int,
    selectedYear: Int,
    draftYear: Int,
    maxYear: Int,
    onDraftYearChange: (Int) -> Unit,
    onSelect: (month: Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        shadowElevation = 8.dp,
    ) {
        Column(
            Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            ) {
                IconButton(
                    onClick = { onDraftYearChange(draftYear - 1) },
                    modifier = Modifier.testTag(MonthPickerTags.PREV_YEAR),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Ano anterior",
                        tint = colors.primary,
                    )
                }
                Text(
                    draftYear.toString(),
                    modifier = Modifier.testTag(MonthPickerTags.YEAR),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                IconButton(
                    onClick = { onDraftYearChange(minOf(draftYear + 1, maxYear)) },
                    modifier = Modifier.testTag(MonthPickerTags.NEXT_YEAR),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Próximo ano",
                        tint = colors.primary,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MONTH_SHORT_NAMES.chunked(3).forEachIndexed { row, labels ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        labels.forEachIndexed { col, label ->
                            val idx = row * 3 + col
                            val selected = idx == selectedMonth && draftYear == selectedYear
                            Box(
                                Modifier
                                    .weight(1f)
                                    .background(
                                        if (selected) colors.primaryContainer else colors.surface,
                                        RoundedCornerShape(8.dp),
                                    )
                                    .clickable(role = Role.Button) { onSelect(idx) }
                                    .testTag(MonthPickerTags.month(idx))
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MonthPickerChipPreview() {
    ConsumoTheme {
        Box(Modifier.padding(16.dp)) {
            MonthPicker(month = 2, year = 2025, onChange = { _, _ -> })
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun MonthPickerSheetPreview() {
    ConsumoTheme {
        Box(Modifier.padding(24.dp)) {
            MonthPickerSheet(
                selectedMonth = 2,
                selectedYear = 2025,
                draftYear = 2025,
                maxYear = 2026,
                onDraftYearChange = {},
                onSelect = {},
            )
        }
    }
}
