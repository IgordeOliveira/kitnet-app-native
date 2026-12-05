package com.igoroliveiradev.consumo.ui.home

import com.igoroliveiradev.consumo.domain.history.MonthStatus
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.period.Period
import com.igoroliveiradev.consumo.ui.entry.entry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeHistoryTest {

    private val today = Period(11, 2026)

    private fun energy(month: Int, year: Int) = entry("e-$year-$month", UtilityType.ENERGY, month, year)
    private fun water(month: Int, year: Int) = entry("w-$year-$month", UtilityType.WATER, month, year)

    @Test
    fun `cinco meses anteriores com o atual selecionado mostram 2 e +3`() {
        val entries = (6..10).map { energy(it, 2026) }
        val h = buildHomeHistory(entries, today, selected = today)
        assertEquals(listOf(10, 9), h.recent.map { it.month })
        assertEquals(3, h.hiddenCount)
        assertNull(h.selected)
        assertNull(h.empty)
        assertEquals(MonthStatus.EMPTY, h.current.status)
    }

    @Test
    fun `sem lancamentos mostra o texto de vazio`() {
        val h = buildHomeHistory(emptyList(), today, selected = today)
        assertEquals(HomeEmptyState.NO_ENTRIES, h.empty)
        assertEquals("Nenhum registro ainda. Selecione acima para começar.", h.empty!!.message)
        assertEquals(emptyList<Any>(), h.recent)
        assertEquals(0, h.hiddenCount)
    }

    @Test
    fun `mes selecionado anterior com lancamentos fica destacado e sai dos recentes`() {
        val entries = listOf(energy(10, 2026), energy(9, 2026), water(9, 2026), energy(8, 2026), energy(7, 2026))
        val h = buildHomeHistory(entries, today, selected = Period(9, 2026))
        assertEquals(9, h.selected!!.month)
        assertEquals(MonthStatus.COMPLETE, h.selected!!.status)
        assertEquals(listOf(10, 8), h.recent.map { it.month })
        assertEquals(1, h.hiddenCount)
    }

    @Test
    fun `mes selecionado sem lancamentos nao aparece destacado`() {
        val entries = listOf(energy(10, 2026))
        val h = buildHomeHistory(entries, today, selected = Period(2, 2025))
        assertNull(h.selected)
        assertEquals(listOf(10), h.recent.map { it.month })
    }

    @Test
    fun `so o mes atual com lancamento nao mostra texto de vazio`() {
        val h = buildHomeHistory(listOf(water(11, 2026)), today, selected = today)
        assertNull(h.empty)
        assertEquals(MonthStatus.MISSING_ENERGY, h.current.status)
        assertEquals(emptyList<Any>(), h.recent)
    }

    @Test
    fun `mes atual nao conta como mes anterior`() {
        val entries = listOf(energy(11, 2026), energy(10, 2026), energy(9, 2026), energy(8, 2026))
        val h = buildHomeHistory(entries, today, selected = today)
        assertEquals(listOf(10, 9), h.recent.map { it.month })
        assertEquals(1, h.hiddenCount)
    }
}
