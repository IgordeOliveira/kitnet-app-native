package com.igoroliveiradev.consumo.ui.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.igoroliveiradev.consumo.ConsumoApplication
import com.igoroliveiradev.consumo.data.DuplicateEntryException
import com.igoroliveiradev.consumo.data.EntriesRepository
import com.igoroliveiradev.consumo.data.SettingsRepository
import com.igoroliveiradev.consumo.domain.format.formatCurrency
import com.igoroliveiradev.consumo.domain.format.maskMoneyInput
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.EntryFormValues
import com.igoroliveiradev.consumo.domain.model.SplitInput
import com.igoroliveiradev.consumo.domain.model.SplitResult
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.period.getPreviousReadingForPeriod
import com.igoroliveiradev.consumo.domain.split.SplitCalculator
import com.igoroliveiradev.consumo.domain.validation.EntryValidator
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado exibido pelo [EntryForm]. */
data class EntryFormUiState(
    val values: EntryFormValues,
    /** `true` quando o formulário edita um lançamento existente. */
    val isEditing: Boolean,
    /** Erros visíveis: vazio até a primeira tentativa de salvar. */
    val errors: List<String> = emptyList(),
    /** Prévia do rateio (equivalente ao `useSplit`); nula se os valores não permitem calcular. */
    val split: SplitResult? = null,
    val submitting: Boolean = false,
)

/** Eventos de uma só vez para a UI. */
sealed interface EntryFormEvent {
    data object Saved : EntryFormEvent
    data object Deleted : EntryFormEvent
}

/**
 * Estado do formulário de lançamento. Porta da lógica de `kitnetapp/src/components/EntryForm.tsx`
 * e `src/hooks/useSplit.ts`.
 *
 * Num lançamento novo ([initialEntry] nulo), a taxa vem da última taxa salva do [type] e a leitura
 * anterior vem do mês anterior, até o usuário editar o campo. Na edição, os campos vêm do lançamento.
 */
class EntryFormViewModel(
    private val entriesRepository: EntriesRepository,
    private val settingsRepository: SettingsRepository,
    val type: UtilityType,
    val month: Int,
    val year: Int,
    private val initialEntry: Entry? = null,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {

    private data class LocalState(
        val values: EntryFormValues,
        val attempted: Boolean = false,
        val submitting: Boolean = false,
        /** Erro vindo do repositório ao salvar (duplicado detectado pelo índice único). */
        val submitError: String? = null,
    )

    private val local = MutableStateFlow(LocalState(initialValues()))

    /** Depois que o usuário edita a leitura anterior, ela não é mais sobrescrita. */
    private var previousReadingTouched = initialEntry != null

    /** Depois que o usuário edita a taxa, a última taxa carregada não a sobrescreve. */
    private var feeTouched = initialEntry != null

    private val entries: StateFlow<List<Entry>> =
        entriesRepository.entries.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _events = Channel<EntryFormEvent>(Channel.BUFFERED)
    val events: Flow<EntryFormEvent> = _events.receiveAsFlow()

    val uiState: StateFlow<EntryFormUiState> =
        combine(local, entries, ::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(local.value, entries.value))

    init {
        if (initialEntry == null) {
            viewModelScope.launch {
                val fee = settingsRepository.lastFee(type)
                if (!feeTouched && fee > 0) {
                    local.update { it.copy(values = it.values.copy(fixedFee = formatCurrency(fee))) }
                }
            }
            viewModelScope.launch {
                entries.collect { list ->
                    if (previousReadingTouched) return@collect
                    val reading = getPreviousReadingForPeriod(list, type, month, year)
                    val next = reading?.let(::formatReading) ?: ""
                    local.update {
                        if (it.values.kitnetPreviousReading == next) it
                        else it.copy(values = it.values.copy(kitnetPreviousReading = next))
                    }
                }
            }
        }
    }

    private fun initialValues(): EntryFormValues {
        val entry = initialEntry ?: return EntryFormValues(type = type, month = month, year = year)
        return EntryFormValues(
            type = entry.type,
            month = entry.month,
            year = entry.year,
            totalConsumption = formatReading(entry.totalConsumption),
            kitnetPreviousReading = formatReading(entry.kitnetPreviousReading),
            kitnetCurrentReading = formatReading(entry.kitnetCurrentReading),
            totalAmount = if (entry.totalAmount > 0) formatCurrency(entry.totalAmount) else "",
            fixedFee = if (entry.fixedFee > 0) formatCurrency(entry.fixedFee) else "",
        )
    }

    private fun toUiState(state: LocalState, entries: List<Entry>): EntryFormUiState {
        val errors = if (state.attempted) {
            (EntryValidator.validate(state.values, entries, initialEntry?.id).errors +
                listOfNotNull(state.submitError)).distinct()
        } else {
            emptyList()
        }
        return EntryFormUiState(
            values = state.values,
            isEditing = initialEntry != null,
            errors = errors,
            split = previewSplit(state.values),
            submitting = state.submitting,
        )
    }

    private fun edit(transform: (EntryFormValues) -> EntryFormValues) {
        local.update { it.copy(values = transform(it.values), submitError = null) }
    }

    fun onTotalConsumptionChange(text: String) = edit { it.copy(totalConsumption = text) }

    /** Recebe o texto digitado; aplica a máscara BRL. */
    fun onTotalAmountChange(text: String) =
        edit { it.copy(totalAmount = maskMoneyInput(text)) }

    /** Recebe o texto digitado; aplica a máscara BRL. */
    fun onFixedFeeChange(text: String) {
        feeTouched = true
        edit { it.copy(fixedFee = maskMoneyInput(text)) }
    }

    fun onPreviousReadingChange(text: String) {
        previousReadingTouched = true
        edit { it.copy(kitnetPreviousReading = text) }
    }

    fun onCurrentReadingChange(text: String) = edit { it.copy(kitnetCurrentReading = text) }

    /** Valida (mostrando os erros a partir daqui) e, se válido, insere ou atualiza e grava a última taxa. */
    fun save() {
        val state = local.value
        if (state.submitting) return
        local.update { it.copy(attempted = true, submitError = null) }

        val values = state.values
        val validation = EntryValidator.validate(values, entries.value, initialEntry?.id)
        if (!validation.valid || previewSplit(values) == null) return
        val p = EntryValidator.parse(values)

        local.update { it.copy(submitting = true) }
        viewModelScope.launch {
            try {
                val entry = Entry(
                    id = initialEntry?.id ?: entriesRepository.newId(),
                    type = values.type,
                    month = values.month,
                    year = values.year,
                    totalConsumption = p.totalConsumption!!,
                    kitnetConsumption = p.kitnetConsumption!!,
                    kitnetPreviousReading = p.kitnetPreviousReading!!,
                    kitnetCurrentReading = p.kitnetCurrentReading!!,
                    totalAmount = p.totalAmount!!,
                    fixedFee = p.fixedFee!!,
                    createdAt = initialEntry?.createdAt ?: ISO_MILLIS.format(now()),
                )
                if (initialEntry != null) entriesRepository.update(entry) else entriesRepository.add(entry)
                settingsRepository.saveLastFee(values.type, entry.fixedFee)
                _events.send(EntryFormEvent.Saved)
            } catch (e: DuplicateEntryException) {
                local.update { it.copy(submitError = EntryValidator.MSG_DUPLICATE) }
            } finally {
                local.update { it.copy(submitting = false) }
            }
        }
    }

    /** Exclui o lançamento em edição. Sem efeito num lançamento novo. */
    fun delete() {
        val entry = initialEntry ?: return
        if (local.value.submitting) return
        local.update { it.copy(submitting = true) }
        viewModelScope.launch {
            try {
                entriesRepository.remove(entry.id)
                _events.send(EntryFormEvent.Deleted)
            } finally {
                local.update { it.copy(submitting = false) }
            }
        }
    }

    companion object {
        /** Igual a `new Date().toISOString()`: UTC com milissegundos. */
        private val ISO_MILLIS: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

        /** Factory com repositórios explícitos (testes, ou quem já tem o container). */
        fun factory(
            entriesRepository: EntriesRepository,
            settingsRepository: SettingsRepository,
            type: UtilityType,
            month: Int,
            year: Int,
            initialEntry: Entry? = null,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                EntryFormViewModel(entriesRepository, settingsRepository, type, month, year, initialEntry)
            }
        }

        /** Factory que pega os repositórios do `AppContainer` da [ConsumoApplication]. */
        fun factory(
            type: UtilityType,
            month: Int,
            year: Int,
            initialEntry: Entry? = null,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as ConsumoApplication).container
                EntryFormViewModel(
                    container.entriesRepository,
                    container.settingsRepository,
                    type,
                    month,
                    year,
                    initialEntry,
                )
            }
        }
    }
}

/**
 * Prévia do rateio a partir do formulário, equivalente ao `useSplit` do original:
 * nula se algum valor não é numérico ou se o rateio é indisponível.
 */
internal fun previewSplit(values: EntryFormValues): SplitResult? {
    val p = EntryValidator.parse(values)
    return SplitCalculator.calculate(
        SplitInput(
            totalConsumption = p.totalConsumption ?: return null,
            kitnetConsumption = p.kitnetConsumption ?: return null,
            totalAmount = p.totalAmount ?: return null,
            fixedFee = p.fixedFee ?: return null,
        ),
    )
}

/** Número como `String(n)` no JS: 120.0 → "120", 45.5 → "45.5", sem notação científica. */
internal fun formatReading(value: Double): String =
    if (!value.isFinite()) value.toString()
    else BigDecimal(value.toString()).stripTrailingZeros().toPlainString()
