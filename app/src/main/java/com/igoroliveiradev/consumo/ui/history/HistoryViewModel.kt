package com.igoroliveiradev.consumo.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.igoroliveiradev.consumo.ConsumoApplication
import com.igoroliveiradev.consumo.data.EntriesRepository
import com.igoroliveiradev.consumo.domain.history.HISTORY_BATCH_SIZE
import com.igoroliveiradev.consumo.domain.history.MonthOverview
import com.igoroliveiradev.consumo.domain.history.buildHistoryPage
import com.igoroliveiradev.consumo.domain.history.emptyMonthOverview
import com.igoroliveiradev.consumo.domain.history.nextVisiblePastCount
import com.igoroliveiradev.consumo.domain.history.toOverview
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.period.Period
import com.igoroliveiradev.consumo.domain.period.currentPeriod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryUiState(
    /** Mês corrente (sempre presente, mesmo sem lançamentos). */
    val current: MonthOverview,
    /** Total de meses anteriores ("MESES ANTERIORES (N)"). */
    val pastCount: Int = 0,
    /** Meses anteriores já carregados, do mais recente ao mais antigo. */
    val visiblePast: List<MonthOverview> = emptyList(),
    val hasMore: Boolean = false,
    /** Não existe nenhum lançamento. */
    val isEmpty: Boolean = true,
    /** Ainda não chegou a primeira leitura do banco. */
    val isLoading: Boolean = true,
)

/** Porta do estado de `app/(tabs)/history.tsx`: paginação em lotes de [HISTORY_BATCH_SIZE]. */
class HistoryViewModel(
    repository: EntriesRepository,
    private val today: () -> Period = { currentPeriod() },
) : ViewModel() {

    private val entries = MutableStateFlow<List<Entry>?>(null)
    private val visiblePastCount = MutableStateFlow(HISTORY_BATCH_SIZE)

    init {
        viewModelScope.launch {
            repository.entries.collect { list ->
                // Como no original: volta ao primeiro lote quando a quantidade de lançamentos muda.
                if (entries.value?.size != list.size) visiblePastCount.value = HISTORY_BATCH_SIZE
                entries.value = list
            }
        }
    }

    val uiState: StateFlow<HistoryUiState> =
        combine(entries.filterNotNull(), visiblePastCount) { list, count ->
            val period = today()
            val page = buildHistoryPage(list, period.month, period.year, count)
            HistoryUiState(
                current = page.current.toOverview(),
                pastCount = page.past.size,
                visiblePast = page.visiblePast.map { it.toOverview() },
                hasMore = page.hasMore,
                isEmpty = page.isEmpty,
                isLoading = false,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            today().let { HistoryUiState(current = emptyMonthOverview(it.month, it.year)) },
        )

    /** Carrega o próximo lote; sem efeito se não houver mais meses. */
    fun loadMore() {
        val state = uiState.value
        if (!state.hasMore) return
        visiblePastCount.update { nextVisiblePastCount(it, state.pastCount) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as ConsumoApplication
                HistoryViewModel(app.container.entriesRepository)
            }
        }
    }
}
