package com.igoroliveiradev.consumo.domain.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParsingTest {
    @Test fun maskMoney() {
        assertEquals("R$ 437,90", maskMoneyInput("43790"))
        assertEquals("R$ 1.234,56", maskMoneyInput("123456"))
        assertEquals("R$ 0,05", maskMoneyInput("5"))
        assertEquals("R$ 437,90", maskMoneyInput("R$ 437,90"))
        assertEquals("R$ 437,90", maskMoneyInput("0043790"))
        assertEquals("", maskMoneyInput("0"))
        assertEquals("", maskMoneyInput("000"))
        assertEquals("", maskMoneyInput(""))
        assertEquals("", maskMoneyInput("abc"))
    }

    @Test fun maskedValueParsesBack() {
        assertEquals(437.9, parseMoney(maskMoneyInput("43790"))!!, 0.0)
        assertEquals(1234.56, parseMoney(maskMoneyInput("123456"))!!, 0.0)
    }

    @Test fun parseMoneyFormats() {
        assertEquals(437.9, parseMoney("R$ 437,90")!!, 0.0)
        assertEquals(437.9, parseMoney("R$ 437,90")!!, 0.0)
        assertEquals(1234.56, parseMoney("R$ 1.234,56")!!, 0.0)
        assertEquals(12.3, parseMoney("12,3")!!, 0.0)
        assertEquals(20.0, parseMoney("20")!!, 0.0)
        assertNull(parseMoney(""))
        assertNull(parseMoney("R$ "))
        assertNull(parseMoney("abc"))
    }

    @Test fun parseConsumptionFormats() {
        assertEquals(1234.5, parseConsumption("1.234,5")!!, 0.0)
        assertEquals(45.5, parseConsumption("45.5")!!, 0.0)
        assertEquals(45.5, parseConsumption("45,5")!!, 0.0)
        assertEquals(120.0, parseConsumption(" 120 ")!!, 0.0)
        assertEquals(0.0, parseConsumption("0")!!, 0.0)
        assertNull(parseConsumption(""))
        assertNull(parseConsumption("   "))
        assertNull(parseConsumption("12a"))
        assertNull(parseConsumption("1f"))
        assertNull(parseConsumption("NaN"))
        assertNull(parseConsumption("Infinity"))
    }
}
