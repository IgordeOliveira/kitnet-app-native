package com.igoroliveiradev.consumo.domain.split

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigInteger

class MoneyTest {
    @Test fun fromDecimalAndBack() {
        assertEquals(43790L, Money.fromDecimal(437.9))
        assertEquals(5995L, Money.fromDecimal(59.95))
        assertEquals(37795L, Money.fromDecimal(437.9) - Money.fromDecimal(59.95))
        assertEquals(377.95, Money.toDecimal(37795), 0.0)
        assertEquals(0.01, Money.toDecimal(1), 0.0)
    }

    @Test fun allocateFeeHalvesOddCentGoesToFirst() {
        assertEquals(listOf(2998L, 2997L), Money.allocate(5995, listOf(1L, 1L)))
        assertEquals(listOf(1000L, 1000L), Money.allocate(2000, listOf(1L, 1L)))
    }

    @Test fun allocateRemainderGoesToFirstPartsInOrder() {
        // Diferente do Dinero (que daria a sobra ao maior peso): aqui vai para a kitnet (índice 0).
        assertEquals(listOf(334L, 667L), Money.allocate(1001, listOf(1L, 2L)))
        assertEquals(listOf(668L, 333L), Money.allocate(1001, listOf(2L, 1L)))
        assertEquals(listOf(34L, 33L, 33L), Money.allocate(100, listOf(1L, 1L, 1L)))
    }

    @Test fun allocateSkipsZeroWeightsForRemainder() {
        assertEquals(listOf(0L, 1001L), Money.allocate(1001, listOf(0L, 7L)))
    }

    @Test fun consumptionWeightsScaleDecimals() {
        assertEquals(listOf(550, 325).map { BigInteger.valueOf(it.toLong()) }, Money.consumptionWeights(55.0, 32.5))
        assertEquals(listOf(42, 78).map { BigInteger.valueOf(it.toLong()) }, Money.consumptionWeights(42.0, 78.0))
        assertEquals(listOf(1205, 30).map { BigInteger.valueOf(it.toLong()) }, Money.consumptionWeights(12.05, 0.3))
    }

    @Test fun scaledWeightsAllocation() {
        val parts = Money.allocate(37795, Money.consumptionWeights(55.0, 32.5))
        assertEquals(listOf(23757L, 14038L), parts)
        assertEquals(37795L, parts.sum())
    }

    @Test fun partsAlwaysSumToTotal() {
        val weightsList = listOf(
            listOf(1L, 1L), listOf(1L, 2L), listOf(3L, 7L), listOf(42L, 78L),
            listOf(1L, 999_999L), listOf(13L, 0L), listOf(5L, 5L, 7L),
        )
        for (amount in listOf(0L, 1L, 7L, 99L, 5995L, 37795L, 123_456_789L)) {
            for (weights in weightsList) {
                assertEquals("$amount $weights", amount, Money.allocate(amount, weights).sum())
            }
        }
    }
}
