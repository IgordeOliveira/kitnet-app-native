package com.igoroliveiradev.consumo.domain.summary

import com.igoroliveiradev.consumo.domain.model.SplitResult
import com.igoroliveiradev.consumo.domain.model.UtilityType

/**
 * Conteúdo completo do "Demonstrativo de Rateio" de um mês, já formatado em pt-BR.
 * O renderer de PDF só desenha estes textos, sem calcular nada.
 *
 * Porta de `MonthSummary` (`kitnetapp/src/utils/monthSummary.ts`) somada aos textos fixos de
 * `shareMonthSummaryHtml.ts` e `examples/resumo-exemplo.pdf`. Gerado por [MonthSummaryBuilder].
 */
data class MonthSummary(
    /** 0..11. */
    val month: Int,
    val year: Int,
    /** "Março 2026". */
    val periodLabel: String,
    /** "Demonstrativo de Rateio" (o HTML exibe em caixa alta via CSS). */
    val title: String,
    /** "Competência: Março 2026". */
    val competenceLabel: String,
    /** "Emitido em 05 de abril de 2026". */
    val issuedLabel: String,
    /** "Ref. 03/2026". */
    val referenceLabel: String,
    /**
     * Texto descritivo abaixo do cabeçalho. Ele aparece em `examples/resumo-exemplo.pdf`, mas não
     * no `shareMonthSummaryHtml.ts` atual; o renderer decide se o exibe.
     */
    val description: String,
    val energy: UtilitySummary,
    val water: UtilitySummary,
    val payable: PayableSummary,
    /** "resumo-2026-03.pdf". */
    val fileName: String,
    /** Título do seletor de compartilhamento: "Compartilhar Março 2026". */
    val shareTitle: String,
) {
    /** Seções na ordem do PDF: Energia e depois Água. */
    val sections: List<UtilitySummary> get() = listOf(energy, water)
}

/** Seção de uma conta (Energia ou Água). */
data class UtilitySummary(
    val type: UtilityType,
    /** "Energia" / "Água" (o HTML exibe em caixa alta via CSS). */
    val label: String,
    /** "Conta: R$ 437,90". */
    val accountLabel: String,
    /** "Medição e consumo". */
    val measurementTitle: String,
    /** Consumo total, leitura kitnet, consumo kitnet, consumo casa e participação. */
    val measurementRows: List<MeasurementRow>,
    /** "Rateio do valor". */
    val chargesTitle: String,
    /** "Descrição" | "Kitnet" | "Casa". */
    val chargesColumns: SummaryColumns,
    /** "Valor proporcional": partes exatas do rateio, sem a taxa (design, decisão 6). */
    val proportional: AmountRow,
    /** "Taxa de serviço (÷ 2)": metades da taxa já alocadas (o centavo ímpar fica com a kitnet). */
    val serviceFee: AmountRow,
    /** "Subtotal energia": proporcional + taxa em cada coluna. */
    val subtotal: AmountRow,
    /** "20%": participação da kitnet arredondada para inteiro. */
    val kitnetPercent: String,
    /** Rateio de origem, para quem precisar dos valores numéricos. */
    val split: SplitResult,
) {
    /** Linhas da tabela "Rateio do valor", na ordem do PDF. */
    val chargeRows: List<AmountRow> get() = listOf(proportional, serviceFee, subtotal)
}

/**
 * Linha "rótulo → valor" do bloco "Medição e consumo".
 *
 * @property hint texto auxiliar menor ao lado do rótulo, ex.: "(atual − anterior)".
 * @property valueSuffix quando presente, [value] é exibido em destaque (negrito) e seguido deste
 *   texto em peso normal, ex.: **20%** " do consumo total".
 */
data class MeasurementRow(
    val label: String,
    val hint: String? = null,
    val value: String,
    val valueSuffix: String? = null,
)

/** Cabeçalho de uma tabela de três colunas. */
data class SummaryColumns(
    val description: String,
    val kitnet: String,
    val house: String,
)

/**
 * Linha com valores Kitnet e Casa.
 *
 * @property hint texto auxiliar menor ao lado do rótulo, ex.: "(÷ 2)".
 * @property kitnet valor formatado, ex.: "R$ 73,00".
 * @property kitnetCents o mesmo valor em centavos.
 * @property isTotal linha de total (subtotal da conta ou "Total do mês"), exibida em destaque.
 */
data class AmountRow(
    val label: String,
    val hint: String? = null,
    val kitnet: String,
    val house: String,
    val kitnetCents: Long,
    val houseCents: Long,
    val isTotal: Boolean = false,
)

/** Bloco escuro final "Resumo do mês — valores a pagar". */
data class PayableSummary(
    /** "Resumo do mês — valores a pagar". */
    val title: String,
    /** "Conta" | "Kitnet" | "Casa". */
    val columns: SummaryColumns,
    /** Uma linha por conta: Energia e Água, com os subtotais de cada uma. */
    val rows: List<AmountRow>,
    /** "Total do mês": soma das linhas em cada coluna. */
    val total: AmountRow,
    /**
     * Nota de rodapé. Ela aparece em `examples/resumo-exemplo.pdf`, mas não no
     * `shareMonthSummaryHtml.ts` atual; o renderer decide se a exibe.
     */
    val footnote: String,
)
