package com.igoroliveiradev.consumo.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.igoroliveiradev.consumo.domain.format.formatMonthYear
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme

/** Porta de `kitnetapp/src/utils/monthActions.ts` (`showMonthActions`). */

const val MONTH_ACTIONS_SHARE_MESSAGE = "Escolha uma ação para este mês."
const val MONTH_ACTIONS_INCOMPLETE_MESSAGE = "Complete energia e água para compartilhar o resumo."

/**
 * Diálogo do toque longo num mês: "Editar", "Compartilhar" (só se [canShare]) e "Cancelar".
 * Cada ação fecha o diálogo ([onDismiss]) antes de chamar o callback.
 */
@Composable
fun MonthActionsDialog(
    month: Int,
    year: Int,
    canShare: Boolean,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(formatMonthYear(month, year)) },
        text = { Text(if (canShare) MONTH_ACTIONS_SHARE_MESSAGE else MONTH_ACTIONS_INCOMPLETE_MESSAGE) },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
        confirmButton = {
            Row {
                if (canShare) {
                    TextButton(onClick = { onDismiss(); onShare() }) { Text("Compartilhar") }
                }
                TextButton(onClick = { onDismiss(); onEdit() }) { Text("Editar") }
            }
        },
    )
}

@Preview(name = "Mês completo")
@Composable
private fun MonthActionsDialogSharePreview() {
    ConsumoTheme {
        MonthActionsDialog(2, 2026, canShare = true, onEdit = {}, onShare = {}, onDismiss = {})
    }
}

@Preview(name = "Mês incompleto")
@Composable
private fun MonthActionsDialogIncompletePreview() {
    ConsumoTheme {
        MonthActionsDialog(2, 2026, canShare = false, onEdit = {}, onShare = {}, onDismiss = {})
    }
}
