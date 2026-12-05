package com.igoroliveiradev.consumo.share

import android.content.ActivityNotFoundException
import android.content.Context
import com.igoroliveiradev.consumo.ConsumoApplication
import com.igoroliveiradev.consumo.data.EntriesRepository
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.summary.MonthSummaryBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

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

    /** Mensagem quando nenhum app recebe o compartilhamento (como no original). */
    const val NO_SHARE_TARGET_MESSAGE = "Compartilhamento não disponível neste dispositivo."

    /** Mensagem genérica quando uma exceção não traz mensagem. */
    const val PDF_FAILED_MESSAGE = "Não foi possível gerar o PDF."

    /**
     * Gera o PDF de [month] (0..11)/[year] e abre o seletor de compartilhamento.
     * Deve ser chamado a partir de uma coroutine na UI; o trabalho pesado roda fora da main thread.
     */
    suspend fun share(context: Context, month: Int, year: Int): ShareOutcome {
        val repository = runCatching {
            (context.applicationContext as ConsumoApplication).container.entriesRepository
        }.getOrElse { return ShareOutcome.Failed(it.message ?: PDF_FAILED_MESSAGE) }
        return share(context, month, year, repository, LocalDate.now())
    }

    /** [share] com o repositório e a data de emissão explícitos (usado nos testes). */
    internal suspend fun share(
        context: Context,
        month: Int,
        year: Int,
        repository: EntriesRepository,
        issuedOn: LocalDate,
    ): ShareOutcome = try {
        val energy = repository.getByPeriod(UtilityType.ENERGY, month, year)
        val water = repository.getByPeriod(UtilityType.WATER, month, year)
        val summary = MonthSummaryBuilder.build(month, year, energy, water, issuedOn)
        if (summary == null) {
            ShareOutcome.Failed(MonthSummaryBuilder.UNAVAILABLE_MESSAGE)
        } else {
            val file = withContext(Dispatchers.IO) { ShareLauncher.writePdf(context, summary) }
            withContext(Dispatchers.Main) {
                ShareLauncher.launch(context, ShareLauncher.chooserIntent(context, file, summary.shareTitle))
            }
            ShareOutcome.Shared
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: ActivityNotFoundException) {
        ShareOutcome.Failed(NO_SHARE_TARGET_MESSAGE)
    } catch (e: Exception) {
        ShareOutcome.Failed(e.message?.takeIf { it.isNotBlank() } ?: PDF_FAILED_MESSAGE)
    }
}
