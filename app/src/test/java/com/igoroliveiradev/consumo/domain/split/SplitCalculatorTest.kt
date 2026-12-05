package com.igoroliveiradev.consumo.domain.split

import com.igoroliveiradev.consumo.domain.model.SplitInput
import com.igoroliveiradev.consumo.domain.model.SplitResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToLong

class SplitCalculatorTest {

    private fun cents(value: Double): Long = (value * 100).roundToLong()

    /** Invariantes em centavos: partes + taxa == fatura; kitnet + casa == fatura; metades == taxa. */
    private fun assertInvariants(input: SplitInput, r: SplitResult) {
        val total = cents(input.totalAmount)
        val fee = cents(input.fixedFee)
        assertEquals(total, cents(r.kitnetPart) + cents(r.housePart) + fee)
        assertEquals(total, cents(r.kitnetAmount) + cents(r.mainHouseAmount))
        assertEquals(fee, cents(r.kitnetFeeShare) + cents(r.houseFeeShare))
        assertEquals(cents(r.kitnetAmount), cents(r.kitnetPart) + cents(r.kitnetFeeShare))
        assertEquals(cents(r.mainHouseAmount), cents(r.housePart) + cents(r.houseFeeShare))
        assertEquals(total - fee, cents(r.amountBeforeFee))
    }

    private fun split(total: Double, kitnet: Double, amount: Double, fee: Double): SplitResult? =
        SplitCalculator.calculate(SplitInput(total, kitnet, amount, fee))

    // --- Casos portados de split.test.ts ---

    @Test fun caseA() {
        val input = SplitInput(120.0, 42.0, 200.0, 20.0)
        val r = SplitCalculator.calculate(input)
        assertNotNull(r); r!!
        assertEquals(0.35, r.ratio, 1e-12)
        assertEquals(180.0, r.amountBeforeFee, 0.0)
        assertEquals(63.0, r.kitnetPart, 0.0)
        assertEquals(117.0, r.housePart, 0.0)
        assertEquals(10.0, r.kitnetFeeShare, 0.0)
        assertEquals(10.0, r.houseFeeShare, 0.0)
        assertEquals(73.0, r.kitnetAmount, 0.0)
        assertEquals(127.0, r.mainHouseAmount, 0.0)
        assertEquals(42.0, r.kitnetConsumption, 0.0)
        assertEquals(78.0, r.houseConsumption, 0.0)
        assertInvariants(input, r)
    }

    @Test fun caseB() {
        val input = SplitInput(87.5, 55.0, 437.9, 59.95)
        val r = SplitCalculator.calculate(input)
        assertNotNull(r); r!!
        assertEquals(377.95, r.amountBeforeFee, 0.0)
        // 37795 × 550/875 = 23756,43 → 23757 (sobra de 1 centavo para a kitnet).
        assertEquals(237.57, r.kitnetPart, 0.0)
        assertEquals(140.38, r.housePart, 0.0)
        assertEquals(29.98, r.kitnetFeeShare, 0.0)
        assertEquals(29.97, r.houseFeeShare, 0.0)
        assertEquals(267.55, r.kitnetAmount, 0.0)
        assertEquals(170.35, r.mainHouseAmount, 0.0)
        assertInvariants(input, r)
        // A proporção não é aplicada sobre o total (taxa deduzida antes).
        val naiveKitnet = Math.round(r.ratio * 437.9 * 100) / 100.0
        assertTrue(abs(r.kitnetPart - naiveKitnet) > 0.01)
    }

    @Test fun rejectsZeroFee() {
        assertNull(split(100.0, 30.0, 200.0, 0.0))
    }

    @Test fun rejectsTotalEqualToFee() {
        assertNull(split(100.0, 30.0, 59.95, 59.95))
    }

    // --- Cenários da spec bill-split ---

    @Test fun oddCentFeeGoesToKitnet() {
        val input = SplitInput(100.0, 30.0, 200.0, 59.95)
        val r = SplitCalculator.calculate(input)!!
        assertEquals(29.98, r.kitnetFeeShare, 0.0)
        assertEquals(29.97, r.houseFeeShare, 0.0)
        assertInvariants(input, r)
    }

    @Test fun rejectsKitnetAboveTotal() {
        assertNull(split(100.0, 100.5, 200.0, 20.0))
    }

    @Test fun rejectsZeroTotalConsumption() {
        assertNull(split(0.0, 0.0, 200.0, 20.0))
    }

    @Test fun rejectsNegativeKitnetAndAmountBelowFee() {
        assertNull(split(100.0, -1.0, 200.0, 20.0))
        assertNull(split(100.0, 30.0, 10.0, 20.0))
        assertNull(split(100.0, 30.0, 200.0, -5.0))
        assertNull(split(Double.NaN, 30.0, 200.0, 20.0))
    }

    @Test fun kitnetZeroConsumptionPaysOnlyHalfFee() {
        val input = SplitInput(100.0, 0.0, 200.0, 20.0)
        val r = SplitCalculator.calculate(input)!!
        assertEquals(0.0, r.kitnetPart, 0.0)
        assertEquals(180.0, r.housePart, 0.0)
        assertEquals(10.0, r.kitnetAmount, 0.0)
        assertEquals(190.0, r.mainHouseAmount, 0.0)
        assertInvariants(input, r)
    }

    @Test fun kitnetConsumesEverything() {
        val input = SplitInput(50.0, 50.0, 100.01, 0.03)
        val r = SplitCalculator.calculate(input)!!
        assertEquals(99.98, r.kitnetPart, 0.0)
        assertEquals(0.0, r.housePart, 0.0)
        assertEquals(0.02, r.kitnetFeeShare, 0.0)
        assertInvariants(input, r)
    }

    @Test fun manyInputsKeepInvariants() {
        val consumptions = listOf(1.0 to 0.3, 87.5 to 55.0, 120.0 to 42.0, 333.3 to 111.1, 7.0 to 3.0, 12.05 to 0.35)
        val bills = listOf(10.01 to 0.01, 437.9 to 59.95, 99.99 to 33.33, 1234.57 to 12.3)
        for ((total, kitnet) in consumptions) for ((amount, fee) in bills) {
            val input = SplitInput(total, kitnet, amount, fee)
            val r = SplitCalculator.calculate(input)
            assertNotNull(input.toString(), r)
            assertInvariants(input, r!!)
        }
    }

    @Test fun kitnetConsumptionFromReadings() {
        assertEquals(42.0, SplitCalculator.calcKitnetConsumption(1200.0, 1242.0)!!, 0.0)
        assertEquals(0.0, SplitCalculator.calcKitnetConsumption(500.0, 500.0)!!, 0.0)
        assertNull(SplitCalculator.calcKitnetConsumption(500.0, 480.0))
        assertNull(SplitCalculator.calcKitnetConsumption(null, 480.0))
        assertNull(SplitCalculator.calcKitnetConsumption(Double.NaN, 480.0))
    }

    @Test fun houseConsumption() {
        assertEquals(78.0, SplitCalculator.calcHouseConsumption(120.0, 42.0), 0.0)
    }
}
