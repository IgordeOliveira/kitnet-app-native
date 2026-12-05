package com.igoroliveiradev.consumo.domain.period

import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PeriodsTest {
    private fun entry(type: UtilityType, month: Int, year: Int, current: Double) = Entry(
        id = "$type-$month-$year", type = type, month = month, year = year,
        totalConsumption = 100.0, kitnetConsumption = 10.0,
        kitnetPreviousReading = current - 10, kitnetCurrentReading = current,
        totalAmount = 200.0, fixedFee = 20.0, createdAt = "2026-01-01T00:00:00Z",
    )

    @Test fun previousPeriod() {
        assertEquals(Period(11, 2025), getPreviousPeriod(0, 2026))
        assertEquals(Period(1, 2026), getPreviousPeriod(2, 2026))
    }

    @Test fun currentPeriodIsZeroBased() {
        assertEquals(Period(2, 2026), currentPeriod(LocalDate.of(2026, 3, 15)))
    }

    @Test fun previousReadingAcrossYear() {
        val entries = listOf(entry(UtilityType.WATER, 11, 2025, 310.0))
        assertEquals(310.0, getPreviousReadingForPeriod(entries, UtilityType.WATER, 0, 2026)!!, 0.0)
    }

    @Test fun previousReadingMissingOrWrongType() {
        val entries = listOf(entry(UtilityType.ENERGY, 1, 2026, 1200.0))
        assertNull(getPreviousReadingForPeriod(entries, UtilityType.WATER, 2, 2026))
        assertNull(getPreviousReadingForPeriod(emptyList(), UtilityType.ENERGY, 2, 2026))
        // Mês anterior não é o imediatamente anterior.
        assertNull(getPreviousReadingForPeriod(entries, UtilityType.ENERGY, 3, 2026))
        assertEquals(1200.0, getPreviousReadingForPeriod(entries, UtilityType.ENERGY, 2, 2026)!!, 0.0)
    }

    @Test fun previousReadingNonPositiveIsNull() {
        val entries = listOf(
            entry(UtilityType.ENERGY, 1, 2026, 0.0),
            entry(UtilityType.WATER, 1, 2026, -5.0),
        )
        assertNull(getPreviousReadingForPeriod(entries, UtilityType.ENERGY, 2, 2026))
        assertNull(getPreviousReadingForPeriod(entries, UtilityType.WATER, 2, 2026))
    }

    @Test fun entryLookup() {
        val e = entry(UtilityType.ENERGY, 2, 2026, 50.0)
        assertTrue(hasEntryForPeriod(listOf(e), UtilityType.ENERGY, 2, 2026))
        assertFalse(hasEntryForPeriod(listOf(e), UtilityType.WATER, 2, 2026))
        assertEquals(e, getEntryForPeriod(listOf(e), UtilityType.ENERGY, 2, 2026))
    }
}
