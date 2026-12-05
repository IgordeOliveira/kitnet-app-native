package com.igoroliveiradev.consumo.domain.summary

import com.igoroliveiradev.consumo.domain.format.MONTH_NAMES
import com.igoroliveiradev.consumo.domain.format.PT_BR
import com.igoroliveiradev.consumo.domain.format.formatConsumption
import com.igoroliveiradev.consumo.domain.format.formatCurrency
import com.igoroliveiradev.consumo.domain.format.formatMonthYear
import com.igoroliveiradev.consumo.domain.format.unitLabel
import com.igoroliveiradev.consumo.domain.format.utilityLabel
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.SplitInput
import com.igoroliveiradev.consumo.domain.model.SplitResult
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.split.Money
import com.igoroliveiradev.consumo.domain.split.SplitCalculator
import java.text.NumberFormat
import java.time.LocalDate
import kotlin.math.roundToLong

/**
 * Monta o [MonthSummary] de um mês (spec `month-summary-sharing`). Porta de `buildMonthSummary`
 * (`kitnetapp/src/utils/monthSummary.ts`) e dos textos de `shareMonthSummaryHtml.ts`.
 *
 * Correção intencional (design, decisão 6): no original, "Valor proporcional" era
 * `ratio × (conta − taxa)` sem arredondar e "Taxa de serviço" era `taxa / 2`, e as linhas podiam
 * não somar o subtotal por 1 centavo. Aqui elas usam as partes exatas do rateio
 * ([SplitResult.kitnetPart]/[SplitResult.housePart] e [SplitResult.kitnetFeeShare]/
 * [SplitResult.houseFeeShare]), então proporcional + taxa == subtotal em cada coluna.
 *
 * Domínio puro: não depende de Android nem do relógio (a data de emissão é um parâmetro).
 */
object MonthSummaryBuilder {

    /** Mensagem exibida quando o resumo não pode ser gerado. */
    const val UNAVAILABLE_MESSAGE = "Não foi possível gerar o resumo deste mês."

    const val TITLE = "Demonstrativo de Rateio"
    const val DESCRIPTION =
        "Detalhamento do rateio de energia e água entre kitnet e casa principal, " +
            "com base no consumo medido e no valor das contas."
    const val PAYABLE_TITLE = "Resumo do mês — valores a pagar"
    const val TOTAL_LABEL = "Total do mês"
    const val FOOTNOTE =
        "Valores calculados por participação no consumo, com taxa de serviço dividida igualmente."

    /**
     * Gera o resumo do mês [month] (0..11) de [year].
     *
     * @param energy lançamento de energia do mês.
     * @param water lançamento de água do mês.
     * @param issuedOn data de emissão exibida em "Emitido em ...".
     * @return `null` quando falta uma das contas, quando um lançamento não é do tipo ou do mês
     *   esperado, ou quando o rateio de alguma das contas é inválido.
     */
    fun build(
        month: Int,
        year: Int,
        energy: Entry?,
        water: Entry?,
        issuedOn: LocalDate,
    ): MonthSummary? {
        if (month !in 0..11) return null
        val energySummary = buildUtility(energy, UtilityType.ENERGY, month, year) ?: return null
        val waterSummary = buildUtility(water, UtilityType.WATER, month, year) ?: return null

        val periodLabel = formatMonthYear(month, year)
        val monthNumber = (month + 1).toString().padStart(2, '0')
        val payableRows = listOf(energySummary, waterSummary).map { section ->
            amountRow(
                label = section.label,
                kitnetCents = section.subtotal.kitnetCents,
                houseCents = section.subtotal.houseCents,
            )
        }

        return MonthSummary(
            month = month,
            year = year,
            periodLabel = periodLabel,
            title = TITLE,
            competenceLabel = "Competência: $periodLabel",
            issuedLabel = "Emitido em ${formatIssuedDate(issuedOn)}",
            referenceLabel = "Ref. $monthNumber/$year",
            description = DESCRIPTION,
            energy = energySummary,
            water = waterSummary,
            payable = PayableSummary(
                title = PAYABLE_TITLE,
                columns = SummaryColumns("Conta", "Kitnet", "Casa"),
                rows = payableRows,
                total = amountRow(
                    label = TOTAL_LABEL,
                    kitnetCents = payableRows.sumOf { it.kitnetCents },
                    houseCents = payableRows.sumOf { it.houseCents },
                    isTotal = true,
                ),
                footnote = FOOTNOTE,
            ),
            fileName = "resumo-$year-$monthNumber.pdf",
            shareTitle = "Compartilhar $periodLabel",
        )
    }

    /** O mês pode ser compartilhado: tem energia e água do mês e os dois rateios são válidos. */
    fun canShare(month: Int, year: Int, energy: Entry?, water: Entry?): Boolean =
        month in 0..11 &&
            buildUtility(energy, UtilityType.ENERGY, month, year) != null &&
            buildUtility(water, UtilityType.WATER, month, year) != null

    /** "05 de abril de 2026", como `toLocaleDateString('pt-BR', {day: '2-digit', month: 'long', year: 'numeric'})`. */
    internal fun formatIssuedDate(date: LocalDate): String {
        val day = date.dayOfMonth.toString().padStart(2, '0')
        val monthName = MONTH_NAMES[date.monthValue - 1].lowercase(PT_BR)
        return "$day de $monthName de ${date.year}"
    }

    private fun buildUtility(entry: Entry?, type: UtilityType, month: Int, year: Int): UtilitySummary? {
        if (entry == null || entry.type != type || entry.month != month || entry.year != year) return null
        val split = SplitCalculator.calculate(
            SplitInput(
                totalConsumption = entry.totalConsumption,
                kitnetConsumption = entry.kitnetConsumption,
                totalAmount = entry.totalAmount,
                fixedFee = entry.fixedFee,
            ),
        ) ?: return null

        val label = utilityLabel(type)
        val kitnetPercent = "${(split.ratio * 100).roundToLong()}%"
        val proportional = amountRow(
            label = "Valor proporcional",
            hint = "(proporção × (conta − taxa))",
            kitnetCents = Money.fromDecimal(split.kitnetPart),
            houseCents = Money.fromDecimal(split.housePart),
        )
        val serviceFee = amountRow(
            label = "Taxa de serviço",
            hint = "(÷ 2)",
            kitnetCents = Money.fromDecimal(split.kitnetFeeShare),
            houseCents = Money.fromDecimal(split.houseFeeShare),
        )
        val subtotal = amountRow(
            label = "Subtotal ${label.lowercase(PT_BR)}",
            kitnetCents = Money.fromDecimal(split.kitnetAmount),
            houseCents = Money.fromDecimal(split.mainHouseAmount),
            isTotal = true,
        )

        return UtilitySummary(
            type = type,
            label = label,
            accountLabel = "Conta: ${formatCurrency(entry.totalAmount)}",
            measurementTitle = "Medição e consumo",
            measurementRows = listOf(
                MeasurementRow("Consumo total da conta", value = formatConsumption(entry.totalConsumption, type)),
                MeasurementRow(
                    "Leitura kitnet",
                    value = "${formatReading(entry.kitnetPreviousReading)} → " +
                        "${formatReading(entry.kitnetCurrentReading)} ${unitLabel(type)}",
                ),
                MeasurementRow(
                    "Consumo kitnet",
                    hint = "(atual − anterior)",
                    value = formatConsumption(split.kitnetConsumption, type),
                ),
                MeasurementRow(
                    "Consumo casa",
                    hint = "(total − kitnet)",
                    value = formatConsumption(split.houseConsumption, type),
                ),
                MeasurementRow(
                    "Participação da kitnet",
                    value = kitnetPercent,
                    valueSuffix = " do consumo total",
                ),
            ),
            chargesTitle = "Rateio do valor",
            chargesColumns = SummaryColumns("Descrição", "Kitnet", "Casa"),
            proportional = proportional,
            serviceFee = serviceFee,
            subtotal = subtotal,
            kitnetPercent = kitnetPercent,
            split = split,
        )
    }

    private fun amountRow(
        label: String,
        kitnetCents: Long,
        houseCents: Long,
        hint: String? = null,
        isTotal: Boolean = false,
    ) = AmountRow(
        label = label,
        hint = hint,
        kitnet = formatCurrency(Money.toDecimal(kitnetCents)),
        house = formatCurrency(Money.toDecimal(houseCents)),
        kitnetCents = kitnetCents,
        houseCents = houseCents,
        isTotal = isTotal,
    )

    /** Leitura sem unidade, como `toLocaleString('pt-BR')`: "12.450", "1.234,5". */
    private fun formatReading(value: Double): String =
        NumberFormat.getNumberInstance(PT_BR).apply { maximumFractionDigits = 3 }.format(value)
}
