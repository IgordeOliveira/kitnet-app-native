package com.igoroliveiradev.consumo.domain.split

import com.igoroliveiradev.consumo.domain.model.SplitInput
import com.igoroliveiradev.consumo.domain.model.SplitResult

/** Porta de `kitnetapp/src/engine/split.ts` (spec `bill-split`). */
object SplitCalculator {

    /** Consumo da kitnet = atual − anterior; nulo se algum valor falta ou se atual < anterior. */
    fun calcKitnetConsumption(previous: Double?, current: Double?): Double? {
        if (previous == null || current == null || previous.isNaN() || current.isNaN()) return null
        if (current < previous) return null
        return current - previous
    }

    fun calcHouseConsumption(totalConsumption: Double, kitnetConsumption: Double): Double =
        totalConsumption - kitnetConsumption

    /**
     * Divide a fatura entre kitnet e casa. A taxa (já incluída em `totalAmount`) é deduzida antes
     * da proporção e dividida 50/50, com o centavo ímpar para a kitnet. Garante, em centavos:
     * kitnetPart + housePart + taxa == fatura e kitnetAmount + mainHouseAmount == fatura.
     *
     * Retorna nulo quando o rateio é indisponível (ver requisito "Entradas válidas").
     */
    fun calculate(input: SplitInput): SplitResult? {
        val totalConsumption = input.totalConsumption
        val kitnetConsumption = input.kitnetConsumption
        val totalAmount = input.totalAmount
        val fixedFee = input.fixedFee
        val values = listOf(totalConsumption, kitnetConsumption, totalAmount, fixedFee)
        if (values.any { !it.isFinite() }) return null

        if (totalConsumption <= 0) return null
        if (kitnetConsumption < 0) return null
        if (kitnetConsumption > totalConsumption) return null
        if (fixedFee <= 0) return null
        if (totalAmount <= fixedFee) return null

        val ratio = kitnetConsumption / totalConsumption
        val houseConsumption = calcHouseConsumption(totalConsumption, kitnetConsumption)

        val total = Money.fromDecimal(totalAmount)
        val fee = Money.fromDecimal(fixedFee)
        // Valores como 0,001 viram 0 centavos: tratar como indisponível em vez de dividir por zero.
        if (fee <= 0 || total <= fee) return null
        val amountBeforeFee = total - fee

        val (kitnetPart, housePart) = Money.allocate(
            amountBeforeFee,
            Money.consumptionWeights(kitnetConsumption, houseConsumption),
        )
        val (kitnetFee, houseFee) = Money.allocate(fee, listOf(1L, 1L))
        val kitnetAmount = kitnetPart + kitnetFee
        val mainHouseAmount = total - kitnetAmount

        return SplitResult(
            ratio = ratio,
            amountBeforeFee = Money.toDecimal(amountBeforeFee),
            kitnetPart = Money.toDecimal(kitnetPart),
            housePart = Money.toDecimal(housePart),
            kitnetFeeShare = Money.toDecimal(kitnetFee),
            houseFeeShare = Money.toDecimal(houseFee),
            kitnetAmount = Money.toDecimal(kitnetAmount),
            mainHouseAmount = Money.toDecimal(mainHouseAmount),
            kitnetConsumption = kitnetConsumption,
            houseConsumption = houseConsumption,
        )
    }
}
