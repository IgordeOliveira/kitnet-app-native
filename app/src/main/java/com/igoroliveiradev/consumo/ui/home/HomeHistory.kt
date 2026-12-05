package com.igoroliveiradev.consumo.ui.home

import com.igoroliveiradev.consumo.domain.history.MonthGroup
import com.igoroliveiradev.consumo.domain.history.MonthOverview
import com.igoroliveiradev.consumo.domain.history.groupEntriesByMonth
import com.igoroliveiradev.consumo.domain.history.toOverview
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.period.Period

/** Quantos meses anteriores a tela inicial mostra antes do atalho "Ver historico completo". */
const val HOME_RECENT_MONTHS = 2

const val HOME_EMPTY_NO_ENTRIES = "Nenhum registro ainda. Selecione acima para começar."
const val HOME_EMPTY_NO_PAST =
    "Nenhum mês anterior com lançamentos. Os registros aparecem aqui quando você salvar."

/** Texto exibido no fim da lista "HISTÓRICO" quando não há o que mostrar. */
enum class HomeEmptyState(val message: String) {
    /** Não existe nenhum lançamento. */
    NO_ENTRIES(HOME_EMPTY_NO_ENTRIES),

    /**
     * Há lançamentos, mas nenhum mês anterior e o mês atual vazio. Mantido por paridade com o
     * original, embora na prática não ocorra (todo lançamento é do mês atual ou de um anterior).
     */
    NO_PAST(HOME_EMPTY_NO_PAST),
}

/** Lista "HISTÓRICO" da tela inicial (spec `monthly-history`, "Resumo na tela inicial"). */
data class HomeHistory(
    /** Banner do mês atual (sempre presente). */
    val current: MonthOverview,
    /** Mês selecionado para lançamento, destacado; só quando não é o atual e tem lançamentos. */
    val selected: MonthOverview?,
    /** Até [HOME_RECENT_MONTHS] meses anteriores mais recentes (sem repetir o selecionado). */
    val recent: List<MonthOverview>,
    /** Meses anteriores que ficaram de fora ("+N meses"). */
    val hiddenCount: Int,
    val empty: HomeEmptyState?,
)

/** Porta da lógica de `app/(tabs)/index.tsx` que monta a lista abaixo do header. */
fun buildHomeHistory(entries: List<Entry>, today: Period, selected: Period): HomeHistory {
    val groups = groupEntriesByMonth(entries)
    val currentGroup = groups.firstOrNull { it.isPeriod(today.month, today.year) }
    val past = groups.filterNot { it.isPeriod(today.month, today.year) }
    val launchingCurrent = selected == today
    val selectedGroup = if (launchingCurrent) null else groups.firstOrNull { it.isPeriod(selected.month, selected.year) }
    val visiblePast = past.filter { launchingCurrent || !it.isPeriod(selected.month, selected.year) }
    val recent = visiblePast.take(HOME_RECENT_MONTHS)

    val currentHasEntries = currentGroup?.let { it.energyEntry != null || it.waterEntry != null } == true
    val empty = when {
        entries.isEmpty() -> HomeEmptyState.NO_ENTRIES
        past.isEmpty() && !currentHasEntries -> HomeEmptyState.NO_PAST
        else -> null
    }

    return HomeHistory(
        current = (currentGroup ?: MonthGroup(today.month, today.year)).toOverview(),
        selected = selectedGroup?.toOverview(),
        recent = recent.map { it.toOverview() },
        hiddenCount = visiblePast.size - recent.size,
        empty = empty,
    )
}
