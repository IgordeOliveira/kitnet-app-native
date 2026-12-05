package com.igoroliveiradev.consumo.share

import android.content.Context

/** Resultado de uma tentativa de compartilhar o resumo de um mês. */
sealed interface ShareOutcome {
    /** O seletor de compartilhamento do Android foi aberto. */
    data object Shared : ShareOutcome

    /** Falhou; [message] vai para um diálogo com título "Compartilhar" (spec `month-summary-sharing`). */
    data class Failed(val message: String) : ShareOutcome
}

/**
 * Ponto de entrada único do compartilhamento do resumo mensal em PDF.
 *
 * Contrato entre o grupo 8 (navegação/telas, que só CHAMA [share]) e as tarefas 9.4–9.5
 * (que implementam o corpo: buscar os lançamentos do mês, montar o resumo com
 * `MonthSummaryBuilder`, renderizar o PDF e abrir o chooser via FileProvider).
 * Não altere a assinatura sem alinhar os dois lados.
 */
object MonthShare {
    /**
     * Gera o PDF de [month] (0..11)/[year] e abre o seletor de compartilhamento.
     * Deve ser chamado a partir de uma coroutine na UI; o trabalho pesado roda fora da main thread.
     */
    suspend fun share(context: Context, month: Int, year: Int): ShareOutcome =
        ShareOutcome.Failed("Compartilhamento ainda não implementado (tarefas 9.4–9.5).")
}
