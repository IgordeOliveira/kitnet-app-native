package com.igoroliveiradev.consumo.domain.history

import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthHistoryTest {

    /** Caso A: kitnet R$ 73,00 / casa R$ 127,00. */
    private fun energy(month: Int, year: Int) = entry(UtilityType.ENERGY, month, year, 120.0, 42.0, 200.0, 20.0)

    /** kitnet R$ 40,00 / casa R$ 60,00 (37,5% de 80 + 10). */
    private fun water(month: Int, year: Int) = entry(UtilityType.WATER, month, year, 100.0, 37.5, 100.0, 20.0)

    private fun entry(
        type: UtilityType,
        month: Int,
        year: Int,
        total: Double,
        kitnet: Double,
        amount: Double,
        fee: Double,
    ) = Entry(
        id = "${type.storageKey}-$year-$month",
        type = type,
        month = month,
        year = year,
        totalConsumption = total,
        kitnetConsumption = kitnet,
        kitnetPreviousReading = 0.0,
        kitnetCurrentReading = kitnet,
        totalAmount = amount,
        fixedFee = fee,
        createdAt = "2026-01-01T00:00:00Z",
    )

    // --- Agrupamento ---

    @Test fun groups_inDescendingOrder() {
        val groups = groupEntriesByMonth(
            listOf(energy(0, 2026), water(11, 2025), energy(2, 2026), water(0, 2026)),
        )
        assertEquals(listOf(2 to 2026, 0 to 2026, 11 to 2025), groups.map { it.month to it.year })
    }

    @Test fun groups_oneEnergyAndOneWaterPerMonth() {
        val groups = groupEntriesByMonth(listOf(energy(2, 2026), water(2, 2026)))
        assertEquals(1, groups.size)
        assertEquals(UtilityType.ENERGY, groups[0].energyEntry?.type)
        assertEquals(UtilityType.WATER, groups[0].waterEntry?.type)
        assertEquals("2026-02", groups[0].key)
    }

    @Test fun groups_emptyList() {
        assertTrue(groupEntriesByMonth(emptyList()).isEmpty())
    }

    // --- Status ---

    @Test fun status_complete() {
        val s = monthStatus(energy(2, 2026), water(2, 2026))
        assertEquals(MonthStatus.COMPLETE, s)
        assertEquals("Completo", s.label)
        assertTrue(s.complete)
    }

    @Test fun status_onlyEnergy_isFaltaAgua() {
        assertEquals("Falta agua", monthStatus(energy(2, 2026), null).label)
    }

    @Test fun status_onlyWater_isFaltaEnergia() {
        assertEquals("Falta energia", monthStatus(null, water(2, 2026)).label)
    }

    @Test fun status_none_isSemLancamentos() {
        val s = monthStatus(null, null)
        assertEquals("Sem lancamentos", s.label)
        assertFalse(s.complete)
    }

    // --- Totais ---

    @Test fun combined_sumsBothBills() {
        val total = combinedAmounts(energy(2, 2026), water(2, 2026))!!
        assertEquals(113.0, total.kitnet, 0.0)
        assertEquals(187.0, total.house, 0.0)
    }

    @Test fun combined_onlyLaunchedBills() {
        val total = combinedAmounts(energy(2, 2026), null)!!
        assertEquals(73.0, total.kitnet, 0.0)
        assertEquals(127.0, total.house, 0.0)
    }

    @Test fun combined_noBills_isNull() {
        assertNull(combinedAmounts(null, null))
    }

    @Test fun combined_ignoresInvalidSplit() {
        // Taxa >= valor: rateio indisponível, então só a água entra no total.
        val invalidEnergy = entry(UtilityType.ENERGY, 2, 2026, 100.0, 10.0, 20.0, 20.0)
        assertNull(utilityAmounts(invalidEnergy))
        val total = combinedAmounts(invalidEnergy, water(2, 2026))!!
        assertEquals(40.0, total.kitnet, 0.0)
        assertEquals(60.0, total.house, 0.0)
    }

    @Test fun combined_centsDoNotDrift() {
        // 0,1 + 0,2 em Double daria 0,30000000000000004; a soma é feita em centavos.
        val a = entry(UtilityType.ENERGY, 2, 2026, 10.0, 0.0, 0.3, 0.2)
        val b = entry(UtilityType.WATER, 2, 2026, 10.0, 0.0, 0.5, 0.4)
        val total = combinedAmounts(a, b)!!
        assertEquals(0.3, total.kitnet, 0.0)
        assertEquals(0.5, total.house, 0.0)
    }

    // --- Compartilhar / visão do cartão ---

    @Test fun canShare_onlyWhenCompleteAndValid() {
        assertTrue(canShareMonth(energy(2, 2026), water(2, 2026)))
        assertFalse(canShareMonth(energy(2, 2026), null))
        assertFalse(canShareMonth(null, water(2, 2026)))
        val invalidWater = entry(UtilityType.WATER, 2, 2026, 0.0, 0.0, 100.0, 20.0)
        assertFalse(canShareMonth(energy(2, 2026), invalidWater))
    }

    @Test fun overview_incompleteMonth() {
        val o = MonthGroup(2, 2026, energyEntry = energy(2, 2026)).toOverview()
        assertEquals(MonthStatus.MISSING_WATER, o.status)
        assertTrue(o.hasEnergy)
        assertFalse(o.hasWater)
        assertEquals(UtilityAmounts(73.0, 127.0), o.energy)
        assertNull(o.water)
        assertEquals(UtilityAmounts(73.0, 127.0), o.total)
        assertFalse(o.canShare)
    }

    @Test fun overview_emptyMonth() {
        val o = emptyMonthOverview(5, 2026)
        assertEquals(MonthStatus.EMPTY, o.status)
        assertNull(o.total)
        assertFalse(o.canShare)
    }
}
