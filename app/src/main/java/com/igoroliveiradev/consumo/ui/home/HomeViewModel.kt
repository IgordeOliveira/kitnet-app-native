package com.igoroliveiradev.consumo.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.igoroliveiradev.consumo.data.EntriesRepository
import com.igoroliveiradev.consumo.domain.format.formatMonthYear
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.period.Period
import com.igoroliveiradev.consumo.domain.period.currentPeriod
import com.igoroliveiradev.consumo.domain.period.hasEntryForPeriod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Estado da escolha do lançamento no header (mês, tipo e "geração" do formulário). */
private data class LaunchSelection(
    val period: Period,
    val type: UtilityType? = null,
    val formKey: Int = 0,
)

data class HomeUiState(
    val today: Period,
    /** Mês/ano selecionado no `MonthPicker` (mês 0..11). */
    val selected: Period,
    /** Tipo com o formulário aberto; nulo = escolha de tipo (cartões). */
    val selectedType: UtilityType? = null,
    /** Muda a cada salvamento, para o próximo formulário abrir do zero. */
    val formKey: Int = 0,
    val energyDone: Boolean = false,
    val waterDone: Boolean = false,
    val history: HomeHistory,
    /** Ainda não chegou a primeira leitura do banco. */
    val isLoading: Boolean = true,
) {
    val monthComplete: Boolean get() = energyDone && waterDone
    val isLaunchingCurrentMonth: Boolean get() = selected == today
    val selectedPeriodLabel: String get() = formatMonthYear(selected.month, selected.year)

    /** O formulário está aberto: o header fica travado expandido. */
    val isFormOpen: Boolean get() = selectedType != null

    fun isDone(type: UtilityType): Boolean = when (type) {
        UtilityType.ENERGY -> energyDone
        UtilityType.WATER -> waterDone
    }

    /** Selo de um tipo já lançado: "Já lançado" ou "Já lançado (Mês Ano)". */
    val doneBadgeLabel: String
        get() = if (isLaunchingCurrentMonth) "Já lançado" else "Já lançado ($selectedPeriodLabel)"
}

/** Porta do estado de `app/(tabs)/index.tsx`. */
class HomeViewModel(
    repository: EntriesRepository,
    private val today: () -> Period = { currentPeriod() },
) : ViewModel() {

    private val selection = MutableStateFlow(LaunchSelection(today()))

    val uiState: StateFlow<HomeUiState> =
        combine(repository.entries, selection) { entries, sel -> buildState(entries, sel, loaded = true) }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                buildState(emptyList(), selection.value, loaded = false),
            )

    private fun buildState(entries: List<Entry>, sel: LaunchSelection, loaded: Boolean): HomeUiState {
        val now = today()
        val (month, year) = sel.period
        return HomeUiState(
            today = now,
            selected = sel.period,
            selectedType = sel.type,
            formKey = sel.formKey,
            energyDone = hasEntryForPeriod(entries, UtilityType.ENERGY, month, year),
            waterDone = hasEntryForPeriod(entries, UtilityType.WATER, month, year),
            history = buildHomeHistory(entries, now, sel.period),
            isLoading = !loaded,
        )
    }

    /** Troca o mês do lançamento e volta à escolha de tipo. */
    fun onMonthChange(month: Int, year: Int) {
        selection.update { it.copy(period = Period(month, year), type = null) }
    }

    /** Abre o formulário do tipo; ignorado se o tipo já foi lançado no mês ou se ainda carrega. */
    fun onSelectType(type: UtilityType) {
        val state = uiState.value
        if (state.isLoading || state.isDone(type) || state.monthComplete) return
        selection.update { it.copy(type = type) }
    }

    /** Fecha o formulário (chevron do cartão ou botão voltar do sistema). */
    fun onBackFromForm() {
        selection.update { it.copy(type = null) }
    }

    /** Depois de salvar: fecha o formulário e o próximo abre do zero. */
    fun onSaved() {
        selection.update { it.copy(type = null, formKey = it.formKey + 1) }
    }

    companion object {
        fun factory(repository: EntriesRepository, today: () -> Period = { currentPeriod() }) =
            viewModelFactory { initializer { HomeViewModel(repository, today) } }
    }
}
