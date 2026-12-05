package com.igoroliveiradev.consumo.domain.history

import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryPagingTest {

    private fun energy(month: Int, year: Int) = Entry(
        id = "e-$year-$month",
        type = UtilityType.ENERGY,
        month = month,
        year = year,
        totalConsumption = 120.0,
        kitnetConsumption = 42.0,
        kitnetPreviousReading = 0.0,
        kitnetCurrentReading = 42.0,
        totalAmount = 200.0,
        fixedFee = 20.0,
        createdAt = "2026-01-01T00:00:00Z",
    )

    /** Mês atual = Dezembro/2026 (11) e 10 meses anteriores: Fev..Nov/2026. */
    private val tenPast = (1..10).map { energy(it, 2026) }

    @Test fun currentMonthIsAlwaysPresent_evenWithoutEntries() {
        val page = buildHistoryPage(tenPast, currentMonth = 11, currentYear = 2026, visiblePastCount = 4)
        assertEquals(11 to 2026, page.current.month to page.current.year)
        assertNull(page.current.energyEntry)
        assertEquals(10, page.past.size)
        assertFalse(page.isEmpty)
    }

    @Test fun currentMonthIsSeparatedFromPast() {
        val page = buildHistoryPage(tenPast + energy(11, 2026), 11, 2026, 4)
        assertTrue(page.current.energyEntry != null)
        assertEquals(10, page.past.size)
        assertTrue(page.past.none { it.isPeriod(11, 2026) })
    }

    @Test fun loadsInBatchesOfFour() {
        var count = HISTORY_BATCH_SIZE
        var page = buildHistoryPage(tenPast, 11, 2026, count)
        assertEquals(listOf(10, 9, 8, 7), page.visiblePast.map { it.month })
        assertTrue(page.hasMore)

        count = nextVisiblePastCount(count, page.past.size)
        page = buildHistoryPage(tenPast, 11, 2026, count)
        assertEquals(8, page.visiblePast.size)
        assertTrue(page.hasMore)

        count = nextVisiblePastCount(count, page.past.size)
        page = buildHistoryPage(tenPast, 11, 2026, count)
        assertEquals(10, page.visiblePast.size)
        assertFalse(page.hasMore)

        assertEquals(10, nextVisiblePastCount(count, page.past.size))
    }

    @Test fun empty() {
        val page = buildHistoryPage(emptyList(), 11, 2026, 4)
        assertTrue(page.isEmpty)
        assertTrue(page.past.isEmpty())
        assertFalse(page.hasMore)
    }
}
