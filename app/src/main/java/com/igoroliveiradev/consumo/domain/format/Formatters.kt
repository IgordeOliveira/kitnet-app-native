package com.igoroliveiradev.consumo.domain.format

import com.igoroliveiradev.consumo.domain.model.UtilityType
import java.text.NumberFormat
import java.util.Locale

/** Porta de `kitnetapp/src/utils/format.ts`. Locale pt-BR fixo (design.md, decisão 7). */

val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

val MONTH_NAMES: List<String> = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro",
)

val MONTH_SHORT_NAMES: List<String> = listOf(
    "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
    "Jul", "Ago", "Set", "Out", "Nov", "Dez",
)

/** `month` 0..11 → "Março 2026". */
fun formatMonthYear(month: Int, year: Int): String = "${MONTH_NAMES[month]} $year"

/** 437.9 → "R$ 437,90" (espaço normal, não NBSP). */
fun formatCurrency(value: Double): String {
    val nf = NumberFormat.getCurrencyInstance(PT_BR).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return nf.format(value).replace(' ', ' ')
}

/** 1234.5 → "1.234,5 kWh" / "m³". Até 3 casas, como `toLocaleString('pt-BR')`. */
fun formatConsumption(value: Double, type: UtilityType): String {
    val nf = NumberFormat.getNumberInstance(PT_BR).apply { maximumFractionDigits = 3 }
    return "${nf.format(value)} ${unitLabel(type)}"
}

fun unitLabel(type: UtilityType): String = when (type) {
    UtilityType.ENERGY -> "kWh"
    UtilityType.WATER -> "m³"
}

fun utilityLabel(type: UtilityType): String = when (type) {
    UtilityType.ENERGY -> "Energia"
    UtilityType.WATER -> "Água"
}
