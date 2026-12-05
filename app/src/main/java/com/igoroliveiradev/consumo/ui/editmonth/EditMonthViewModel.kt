package com.igoroliveiradev.consumo.ui.editmonth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.igoroliveiradev.consumo.data.EntriesRepository
import com.igoroliveiradev.consumo.domain.format.formatMonthYear
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.period.getEntryForPeriod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

const val EDIT_MONTH_FALLBACK_TITLE = "Editar mês"
const val EDIT_MONTH_INVALID = "Período inválido."

data class EditMonthUiState(
    /** 0..11; fora disso o período é inválido. */
    val month: Int,
    val year: Int,
    val energyEntry: Entry? = null,
    val waterEntry: Entry? = null,
    /** Tipo com o formulário aberto; nulo = cartões Energia/Água. */
    val selectedType: UtilityType? = null,
    /** Lançamento que o formulário aberto edita; nulo = lançamento novo. */
    val formEntry: Entry? = null,
    /** Muda a cada salvamento/exclusão, para o próximo formulário abrir do zero. */
    val formKey: Int = 0,
    /** Ainda não chegou a primeira leitura do banco. */
    val isLoading: Boolean = true,
) {
    val isValidPeriod: Boolean get() = month in 0..11 && year > 0

    /** "Março 2026", ou "Editar mês" se o período for inválido. */
    val title: String
        get() = if (isValidPeriod) formatMonthYear(month, year) else EDIT_MONTH_FALLBACK_TITLE

    fun entry(type: UtilityType): Entry? = when (type) {
        UtilityType.ENERGY -> energyEntry
        UtilityType.WATER -> waterEntry
    }
}

/**
 * Formulário aberto. [entry] é o lançamento do tipo no momento em que o formulário abriu
 * (nulo = novo): fica congelado para que excluir/salvar não troque o formulário antes do
 * evento de conclusão chegar.
 */
private data class FormSelection(val type: UtilityType? = null, val entry: Entry? = null, val formKey: Int = 0)

/** Porta do estado de `app/edit-month/[key].tsx`. [month] é 0..11. */
class EditMonthViewModel(
    repository: EntriesRepository,
    private val month: Int,
    private val year: Int,
) : ViewModel() {

    private val selection = MutableStateFlow(FormSelection())

    val uiState: StateFlow<EditMonthUiState> =
        combine(repository.entries, selection) { entries, sel ->
            EditMonthUiState(
                month = month,
                year = year,
                energyEntry = getEntryForPeriod(entries, UtilityType.ENERGY, month, year),
                waterEntry = getEntryForPeriod(entries, UtilityType.WATER, month, year),
                selectedType = sel.type,
                formEntry = sel.entry,
                formKey = sel.formKey,
                isLoading = false,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, EditMonthUiState(month, year))

    /** Abre o formulário do tipo (edição se existir, novo se não). Ignorado enquanto carrega. */
    fun onSelectType(type: UtilityType) {
        val state = uiState.value
        if (state.isLoading || !state.isValidPeriod) return
        selection.update { it.copy(type = type, entry = state.entry(type)) }
    }

    /** Fecha o formulário (chevron do cartão ou botão voltar do sistema). */
    fun onBackFromForm() {
        selection.update { it.copy(type = null, entry = null) }
    }

    /** Depois de salvar ou excluir: volta aos cartões e o próximo formulário abre do zero. */
    fun onFormFinished() {
        selection.update { FormSelection(formKey = it.formKey + 1) }
    }

    companion object {
        fun factory(repository: EntriesRepository, month: Int, year: Int) =
            viewModelFactory { initializer { EditMonthViewModel(repository, month, year) } }
    }
}
