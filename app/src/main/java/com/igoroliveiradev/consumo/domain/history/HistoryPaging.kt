package com.igoroliveiradev.consumo.domain.history

import com.igoroliveiradev.consumo.domain.model.Entry

/** Meses anteriores carregados a cada vez que a lista chega ao fim (`HISTORY_BATCH_SIZE`). */
const val HISTORY_BATCH_SIZE = 4

/**
 * Fatia do histórico completo: o mês atual (sempre presente, mesmo vazio) e os meses
 * anteriores, dos quais só os primeiros [visiblePast] estão carregados.
 */
data class HistoryPage(
    val current: MonthGroup,
    /** Todos os meses que não são o atual, do mais recente ao mais antigo. */
    val past: List<MonthGroup>,
    val visiblePast: List<MonthGroup>,
    /** Não existe nenhum lançamento. */
    val isEmpty: Boolean,
) {
    val hasMore: Boolean get() = visiblePast.size < past.size
}

fun buildHistoryPage(
    entries: List<Entry>,
    currentMonth: Int,
    currentYear: Int,
    visiblePastCount: Int,
): HistoryPage {
    val groups = groupEntriesByMonth(entries)
    val current = groups.firstOrNull { it.isPeriod(currentMonth, currentYear) }
        ?: MonthGroup(currentMonth, currentYear)
    val past = groups.filterNot { it.isPeriod(currentMonth, currentYear) }
    return HistoryPage(
        current = current,
        past = past,
        visiblePast = past.take(visiblePastCount.coerceAtLeast(0)),
        isEmpty = groups.isEmpty(),
    )
}

/** Próxima quantidade visível: mais um lote, sem passar do total. */
fun nextVisiblePastCount(current: Int, pastSize: Int): Int =
    minOf(current + HISTORY_BATCH_SIZE, pastSize)
