package com.igoroliveiradev.consumo.domain.model

/** Tipo de conta. Porta de `kitnetapp/src/types/index.ts`. */
enum class UtilityType(val storageKey: String) {
    ENERGY("energy"),
    WATER("water");

    companion object {
        fun fromStorageKey(key: String): UtilityType =
            entries.first { it.storageKey == key }
    }
}

/**
 * Lançamento mensal. `month` é 0..11 (igual ao original); valores monetários em reais (Double)
 * nas bordas — o cálculo usa centavos (ver design.md, decisão 1).
 */
data class Entry(
    val id: String,
    val type: UtilityType,
    val month: Int,
    val year: Int,
    val totalConsumption: Double,
    val kitnetConsumption: Double,
    val kitnetPreviousReading: Double,
    val kitnetCurrentReading: Double,
    val totalAmount: Double,
    val fixedFee: Double,
    /** ISO-8601. */
    val createdAt: String,
)

data class SplitInput(
    val totalConsumption: Double,
    val kitnetConsumption: Double,
    val totalAmount: Double,
    val fixedFee: Double,
)

/**
 * Resultado do rateio. Invariantes:
 * kitnetPart + housePart + fixedFee == totalAmount;
 * kitnetAmount + mainHouseAmount == totalAmount.
 */
data class SplitResult(
    val ratio: Double,
    /** Valor de consumo: fatura − taxa. */
    val amountBeforeFee: Double,
    /** Parte da kitnet só do consumo (sem taxa). */
    val kitnetPart: Double,
    /** Parte da casa só do consumo (sem taxa). */
    val housePart: Double,
    /** Metade da taxa atribuída à kitnet (fica com o centavo ímpar). */
    val kitnetFeeShare: Double,
    /** Metade da taxa atribuída à casa. */
    val houseFeeShare: Double,
    /** Total a cobrar da kitnet: kitnetPart + kitnetFeeShare. */
    val kitnetAmount: Double,
    /** Total a cobrar da casa: totalAmount − kitnetAmount. */
    val mainHouseAmount: Double,
    val kitnetConsumption: Double,
    val houseConsumption: Double,
)

data class AppSettings(
    val lastFeeEnergy: Double = 0.0,
    val lastFeeWater: Double = 0.0,
)

/** Valores crus do formulário (strings como digitadas). */
data class EntryFormValues(
    val type: UtilityType,
    val month: Int,
    val year: Int,
    val totalConsumption: String = "",
    val kitnetPreviousReading: String = "",
    val kitnetCurrentReading: String = "",
    val totalAmount: String = "",
    val fixedFee: String = "",
)
