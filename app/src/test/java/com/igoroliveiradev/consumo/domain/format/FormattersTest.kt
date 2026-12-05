package com.igoroliveiradev.consumo.domain.format

import com.igoroliveiradev.consumo.domain.model.UtilityType
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test fun currency() {
        assertEquals("R$ 437,90", formatCurrency(437.9))
        assertEquals("R$ 1.234,56", formatCurrency(1234.56))
        assertEquals("R$ 0,00", formatCurrency(0.0))
    }

    @Test fun monthYear() {
        assertEquals("Março 2026", formatMonthYear(2, 2026))
        assertEquals("Dezembro 2025", formatMonthYear(11, 2025))
    }

    @Test fun consumption() {
        assertEquals("1.234,5 kWh", formatConsumption(1234.5, UtilityType.ENERGY))
        assertEquals("42 m³", formatConsumption(42.0, UtilityType.WATER))
    }

    @Test fun labels() {
        assertEquals("Energia", utilityLabel(UtilityType.ENERGY))
        assertEquals("Água", utilityLabel(UtilityType.WATER))
    }
}
