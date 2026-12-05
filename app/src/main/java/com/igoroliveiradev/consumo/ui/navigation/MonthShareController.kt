package com.igoroliveiradev.consumo.ui.navigation

import android.content.Context
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.igoroliveiradev.consumo.share.ShareOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

const val SHARE_DIALOG_TITLE = "Compartilhar"

/** Mensagem genérica quando o compartilhamento lança uma exceção sem mensagem (como no original). */
const val SHARE_GENERIC_ERROR = "Erro ao compartilhar."

/** Função de compartilhamento: `MonthShare.share` em produção, um fake nos testes. */
typealias ShareMonthFunction = suspend (context: Context, month: Int, year: Int) -> ShareOutcome

/**
 * Liga a ação "Compartilhar" (Início e Histórico) ao `MonthShare` e guarda o erro a exibir
 * no diálogo "Compartilhar" (spec `month-summary-sharing`).
 */
@Stable
class MonthShareController internal constructor(
    private val scope: CoroutineScope,
    /** Compartilhamento já ligado ao contexto atual. */
    private val shareFn: suspend (month: Int, year: Int) -> ShareOutcome,
) {
    /** Mensagem do diálogo de erro; nulo = sem diálogo. */
    var errorMessage by mutableStateOf<String?>(null)
        private set

    /** Um compartilhamento em andamento ignora novos toques. */
    var isSharing by mutableStateOf(false)
        private set

    fun share(month: Int, year: Int) {
        if (isSharing) return
        isSharing = true
        scope.launch {
            try {
                val outcome = shareFn(month, year)
                if (outcome is ShareOutcome.Failed) errorMessage = outcome.message
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = e.message ?: SHARE_GENERIC_ERROR
            } finally {
                isSharing = false
            }
        }
    }

    fun dismissError() {
        errorMessage = null
    }
}

@Composable
fun rememberMonthShareController(share: ShareMonthFunction): MonthShareController {
    val scope = rememberCoroutineScope()
    val context by rememberUpdatedState(LocalContext.current)
    val currentShare by rememberUpdatedState(share)
    return remember(scope) { MonthShareController(scope) { month, year -> currentShare(context, month, year) } }
}

/** Diálogo "Compartilhar" com a mensagem de erro, quando houver. */
@Composable
fun ShareErrorDialog(controller: MonthShareController) {
    val message = controller.errorMessage ?: return
    AlertDialog(
        onDismissRequest = controller::dismissError,
        title = { Text(SHARE_DIALOG_TITLE) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = controller::dismissError) { Text("OK") } },
    )
}
