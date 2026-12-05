package com.igoroliveiradev.consumo.domain.split

import java.math.BigDecimal
import java.math.BigInteger

/**
 * Dinheiro em centavos (`Long`). Porta de `kitnetapp/src/utils/money.ts` (design.md, decisão 1).
 *
 * Diferença intencional em relação ao Dinero.js 2.0.2 do original: lá, o centavo que sobra vai
 * para o maior peso, e pesos decimais devolvem partes com frações de centavo (ex.: 237,569).
 * Aqui as partes são sempre centavos inteiros e a sobra vai para as primeiras partes, na ordem
 * dos pesos (kitnet, depois casa), como manda a spec `bill-split`.
 */
object Money {
    private const val CENTS_PER_UNIT = 100

    /** Reais → centavos: `round(valor × 100)`, igual a `moneyFromFloat`. */
    fun fromDecimal(value: Double): Long {
        require(value.isFinite()) { "Valor monetário inválido: $value" }
        return Math.round(value * CENTS_PER_UNIT)
    }

    /** Centavos → reais. */
    fun toDecimal(cents: Long): Double = BigDecimal.valueOf(cents, 2).toDouble()

    /**
     * Divide [amount] centavos na proporção de [weights]. Cada parte é arredondada para baixo
     * e os centavos que sobram vão um a um para as primeiras partes com peso > 0, na ordem.
     * A soma das partes é sempre igual a [amount].
     */
    fun allocate(amount: Long, weights: List<BigInteger>): List<Long> {
        require(amount >= 0) { "amount deve ser ≥ 0" }
        require(weights.isNotEmpty()) { "weights não pode ser vazio" }
        require(weights.all { it.signum() >= 0 }) { "weights deve ser ≥ 0" }
        val total = weights.fold(BigInteger.ZERO, BigInteger::add)
        require(total.signum() > 0) { "pelo menos um peso deve ser > 0" }

        val big = BigInteger.valueOf(amount)
        val shares = weights.map { big.multiply(it).divide(total).toLong() }.toLongArray()
        var remainder = amount - shares.sum()
        val receivers = weights.indices.filter { weights[it].signum() > 0 }
        var i = 0
        while (remainder > 0) {
            shares[receivers[i % receivers.size]] += 1
            remainder--
            i++
        }
        return shares.toList()
    }

    /** Atalho para pesos inteiros, ex.: `allocate(5995, listOf(1, 1))` = [2998, 2997]. */
    @JvmName("allocateLong")
    fun allocate(amount: Long, weights: List<Long>): List<Long> =
        allocate(amount, weights.map(BigInteger::valueOf))

    /**
     * Pesos inteiros a partir de consumos decimais, como `consumptionRatios`: se algum valor tem
     * casas decimais, ambos são escalados por 10^casas (o maior número de casas entre os dois).
     * Ex.: (55, 32.5) → [550, 325].
     */
    fun consumptionWeights(kitnetConsumption: Double, houseConsumption: Double): List<BigInteger> {
        val values = listOf(kitnetConsumption, houseConsumption).map { BigDecimal(it.toString()) }
        val scale = values.maxOf { decimalPlaces(it) }
        return values.map { it.movePointRight(scale).setScale(0, java.math.RoundingMode.HALF_UP).toBigIntegerExact() }
    }

    private fun decimalPlaces(value: BigDecimal): Int =
        value.stripTrailingZeros().scale().coerceAtLeast(0)
}
