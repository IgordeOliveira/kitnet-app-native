package com.igoroliveiradev.consumo.domain.validation

import com.igoroliveiradev.consumo.domain.format.parseConsumption
import com.igoroliveiradev.consumo.domain.format.parseMoney
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.EntryFormValues
import com.igoroliveiradev.consumo.domain.model.SplitInput
import com.igoroliveiradev.consumo.domain.split.SplitCalculator
import kotlin.math.abs

data class ValidationResult(val errors: List<String>) {
    val valid: Boolean get() = errors.isEmpty()
}

/** Valores numéricos do formulário; `null` onde o original tem `NaN`. */
data class ParsedEntryValues(
    val totalConsumption: Double?,
    val kitnetPreviousReading: Double?,
    val kitnetCurrentReading: Double?,
    val kitnetConsumption: Double?,
    val totalAmount: Double?,
    val fixedFee: Double?,
)

/** Porta de `validateEntryForm`/`formValuesToNumbers` (`kitnetapp/src/engine/validations.ts`). */
object EntryValidator {

    const val MSG_TOTAL_CONSUMPTION =
        "Informe o total da conta (consumo do medidor da casa, inclui a kitnet)."
    const val MSG_PREVIOUS_READING = "Informe a leitura anterior da kitnet."
    const val MSG_CURRENT_READING = "Informe a leitura atual da kitnet."
    const val MSG_READING_ORDER = "A leitura atual deve ser maior ou igual à leitura anterior."
    const val MSG_KITNET_CONSUMPTION = "Não foi possível calcular o consumo da kitnet."
    const val MSG_KITNET_OVER_TOTAL =
        "O consumo da kitnet (atual − anterior) não pode ser maior que o total da conta."
    const val MSG_TOTAL_AMOUNT =
        "Informe o valor total a pagar da fatura (já inclui a taxa de serviço)."
    const val MSG_FEE = "Informe a taxa de serviço."
    const val MSG_AMOUNT_NOT_ABOVE_FEE =
        "O valor total da fatura deve ser maior que a taxa de serviço (a taxa já está incluída no total)."
    const val MSG_DUPLICATE = "Já existe um lançamento deste tipo para este mês."
    const val MSG_SPLIT = "Não foi possível calcular a divisão do valor."

    fun parse(values: EntryFormValues): ParsedEntryValues {
        val previous = parseConsumption(values.kitnetPreviousReading)
        val current = parseConsumption(values.kitnetCurrentReading)
        return ParsedEntryValues(
            totalConsumption = parseConsumption(values.totalConsumption),
            kitnetPreviousReading = previous,
            kitnetCurrentReading = current,
            kitnetConsumption = SplitCalculator.calcKitnetConsumption(previous, current),
            totalAmount = parseMoney(values.totalAmount),
            fixedFee = parseMoney(values.fixedFee),
        )
    }

    /**
     * Valida o formulário e devolve todas as mensagens aplicáveis, na ordem do original.
     * [editingId] é o id do lançamento em edição, que não conta como duplicado.
     */
    fun validate(
        values: EntryFormValues,
        existing: List<Entry>,
        editingId: String? = null,
    ): ValidationResult {
        val errors = mutableListOf<String>()
        val p = parse(values)
        val total = p.totalConsumption
        val previous = p.kitnetPreviousReading
        val current = p.kitnetCurrentReading
        val kitnet = p.kitnetConsumption
        val amount = p.totalAmount
        val fee = p.fixedFee

        if (total == null || total <= 0) errors += MSG_TOTAL_CONSUMPTION
        if (previous == null || previous < 0) errors += MSG_PREVIOUS_READING
        if (current == null || current < 0) errors += MSG_CURRENT_READING
        if (previous != null && current != null && current < previous) errors += MSG_READING_ORDER
        if (kitnet == null && previous != null && current != null) errors += MSG_KITNET_CONSUMPTION
        if (kitnet != null && total != null && kitnet > total) errors += MSG_KITNET_OVER_TOTAL
        if (amount == null || amount <= 0) errors += MSG_TOTAL_AMOUNT
        if (fee == null || fee <= 0) errors += MSG_FEE
        if (amount != null && fee != null && amount <= fee) errors += MSG_AMOUNT_NOT_ABOVE_FEE

        val duplicate = existing.any {
            it.id != editingId &&
                it.type == values.type &&
                it.month == values.month &&
                it.year == values.year
        }
        if (duplicate) errors += MSG_DUPLICATE

        if (errors.isEmpty() && kitnet != null) {
            // Sem erros acima, total, amount e fee são não nulos.
            val split = SplitCalculator.calculate(SplitInput(total!!, kitnet, amount!!, fee!!))
            if (split == null || abs(split.kitnetAmount + split.mainHouseAmount - amount) > 0.01) {
                errors += MSG_SPLIT
            }
        }

        return ValidationResult(errors)
    }
}
