package com.igoroliveiradev.consumo.domain.period

import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import java.time.LocalDate

/** Mês/ano de competência. `month` é 0..11, como no original. Porta de `src/utils/entries.ts`. */
data class Period(val month: Int, val year: Int)

/** Mês atual (0..11) segundo [today]. */
fun currentPeriod(today: LocalDate = LocalDate.now()): Period =
    Period(month = today.monthValue - 1, year = today.year)

/** Mês anterior; Janeiro → Dezembro do ano anterior. */
fun getPreviousPeriod(month: Int, year: Int): Period =
    if (month == 0) Period(11, year - 1) else Period(month - 1, year)

fun getEntryForPeriod(entries: List<Entry>, type: UtilityType, month: Int, year: Int): Entry? =
    entries.firstOrNull { it.type == type && it.month == month && it.year == year }

fun hasEntryForPeriod(entries: List<Entry>, type: UtilityType, month: Int, year: Int): Boolean =
    getEntryForPeriod(entries, type, month, year) != null

/**
 * Leitura atual do lançamento do mesmo tipo no mês anterior, para pré-preencher a leitura
 * anterior da kitnet. Nula se não houver lançamento ou se a leitura for ≤ 0.
 */
fun getPreviousReadingForPeriod(
    entries: List<Entry>,
    type: UtilityType,
    month: Int,
    year: Int,
): Double? {
    val prev = getPreviousPeriod(month, year)
    val prevEntry = getEntryForPeriod(entries, type, prev.month, prev.year) ?: return null
    return prevEntry.kitnetCurrentReading.takeIf { it > 0 }
}
