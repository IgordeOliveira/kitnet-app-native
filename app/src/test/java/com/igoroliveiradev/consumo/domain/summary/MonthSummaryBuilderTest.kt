package com.igoroliveiradev.consumo.domain.summary

import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.roundToLong

class MonthSummaryBuilderTest {

    private val issued = LocalDate.of(2026, 4, 5)

    private fun entry(
        type: UtilityType,
        totalConsumption: Double,
        kitnetConsumption: Double,
        totalAmount: Double,
        fixedFee: Double,
        month: Int = 2,
        year: Int = 2026,
        previousReading: Double = 1000.0,
        currentReading: Double = previousReading + kitnetConsumption,
    ) = Entry(
        id = "$type-$year-$month",
        type = type,
        month = month,
        year = year,
        totalConsumption = totalConsumption,
        kitnetConsumption = kitnetConsumption,
        kitnetPreviousReading = previousReading,
        kitnetCurrentReading = currentReading,
        totalAmount = totalAmount,
        fixedFee = fixedFee,
        createdAt = "2026-03-12T13:00:00.000Z",
    )

    /** Caso A do split.test.ts: kitnet R$ 73,00 / casa R$ 127,00. */
    private val energyCaseA = entry(UtilityType.ENERGY, 120.0, 42.0, 200.0, 20.0)

    /** Kitnet R$ 40,00 / casa R$ 60,00 (30 + 10 / 50 + 10). */
    private val water40x60 = entry(UtilityType.WATER, 8.0, 3.0, 100.0, 20.0)

    private fun cents(value: Double): Long = (value * 100).roundToLong()

    private fun assertRowsAddUp(section: UtilitySummary, bill: Double) {
        assertEquals(
            "kitnet: proporcional + taxa == subtotal",
            section.subtotal.kitnetCents,
            section.proportional.kitnetCents + section.serviceFee.kitnetCents,
        )
        assertEquals(
            "casa: proporcional + taxa == subtotal",
            section.subtotal.houseCents,
            section.proportional.houseCents + section.serviceFee.houseCents,
        )
        assertEquals("subtotais == fatura", cents(bill), section.subtotal.kitnetCents + section.subtotal.houseCents)
    }

    // --- Cabeçalho ---

    @Test fun headerForMarch2026IssuedOnApril5() {
        val s = MonthSummaryBuilder.build(2, 2026, energyCaseA, water40x60, issued)!!
        assertEquals("Demonstrativo de Rateio", s.title)
        assertEquals("Março 2026", s.periodLabel)
        assertEquals("Competência: Março 2026", s.competenceLabel)
        assertEquals("Emitido em 05 de abril de 2026", s.issuedLabel)
        assertEquals("Ref. 03/2026", s.referenceLabel)
        assertEquals("resumo-2026-03.pdf", s.fileName)
        assertEquals("Compartilhar Março 2026", s.shareTitle)
        assertEquals(2, s.month)
        assertEquals(2026, s.year)
    }

    @Test fun issuedDateUsesTwoDigitDayAndLowercaseMonth() {
        assertEquals("31 de dezembro de 2026", MonthSummaryBuilder.formatIssuedDate(LocalDate.of(2026, 12, 31)))
        assertEquals("01 de março de 2027", MonthSummaryBuilder.formatIssuedDate(LocalDate.of(2027, 3, 1)))
    }

    @Test fun referenceForDecemberAndJanuary() {
        val dec = MonthSummaryBuilder.build(
            11, 2025,
            energyCaseA.copy(month = 11, year = 2025),
            water40x60.copy(month = 11, year = 2025),
            issued,
        )!!
        assertEquals("Ref. 12/2025", dec.referenceLabel)
        assertEquals("resumo-2025-12.pdf", dec.fileName)
        assertEquals("Competência: Dezembro 2025", dec.competenceLabel)

        val jan = MonthSummaryBuilder.build(
            0, 2026,
            energyCaseA.copy(month = 0),
            water40x60.copy(month = 0),
            issued,
        )!!
        assertEquals("Ref. 01/2026", jan.referenceLabel)
    }

    // --- Seção por conta ---

    @Test fun energySectionForBill43790WithFee5995() {
        val energy = entry(UtilityType.ENERGY, 87.5, 55.0, 437.9, 59.95)
        val s = MonthSummaryBuilder.build(2, 2026, energy, water40x60, issued)!!
        val e = s.energy
        assertEquals("Energia", e.label)
        assertEquals("Conta: R$ 437,90", e.accountLabel)
        assertEquals("63%", e.kitnetPercent)
        // Partes exatas do rateio (decisão 6), não ratio × (conta − taxa) e taxa / 2.
        assertEquals("R$ 237,57", e.proportional.kitnet)
        assertEquals("R$ 140,38", e.proportional.house)
        assertEquals("R$ 29,98", e.serviceFee.kitnet)
        assertEquals("R$ 29,97", e.serviceFee.house)
        assertEquals("R$ 267,55", e.subtotal.kitnet)
        assertEquals("R$ 170,35", e.subtotal.house)
        assertRowsAddUp(e, 437.9)
    }

    @Test fun sectionTextsMatchExamplePdf() {
        // Seção Energia de examples/resumo-exemplo.pdf (Junho 2026).
        val energy = entry(
            UtilityType.ENERGY, 420.0, 84.0, 385.4, 28.5,
            month = 5, previousReading = 12450.0, currentReading = 12534.0,
        )
        val water = entry(
            UtilityType.WATER, 32.0, 9.0, 156.8, 18.2,
            month = 5, previousReading = 1180.0, currentReading = 1189.0,
        )
        val s = MonthSummaryBuilder.build(5, 2026, energy, water, LocalDate.of(2026, 6, 6))!!
        assertEquals("Competência: Junho 2026", s.competenceLabel)
        assertEquals("Emitido em 06 de junho de 2026", s.issuedLabel)
        assertEquals("Ref. 06/2026", s.referenceLabel)
        assertEquals(listOf(s.energy, s.water), s.sections)

        val e = s.energy
        assertEquals("Medição e consumo", e.measurementTitle)
        assertEquals(
            listOf(
                MeasurementRow("Consumo total da conta", value = "420 kWh"),
                MeasurementRow("Leitura kitnet", value = "12.450 → 12.534 kWh"),
                MeasurementRow("Consumo kitnet", hint = "(atual − anterior)", value = "84 kWh"),
                MeasurementRow("Consumo casa", hint = "(total − kitnet)", value = "336 kWh"),
                MeasurementRow("Participação da kitnet", value = "20%", valueSuffix = " do consumo total"),
            ),
            e.measurementRows,
        )
        assertEquals("Rateio do valor", e.chargesTitle)
        assertEquals(SummaryColumns("Descrição", "Kitnet", "Casa"), e.chargesColumns)
        assertEquals(
            listOf("Valor proporcional", "Taxa de serviço", "Subtotal energia"),
            e.chargeRows.map { it.label },
        )
        assertEquals("(proporção × (conta − taxa))", e.proportional.hint)
        assertEquals("(÷ 2)", e.serviceFee.hint)
        assertNull(e.subtotal.hint)
        assertTrue(e.subtotal.isTotal)
        assertFalse(e.proportional.isTotal)
        assertEquals(listOf("R$ 71,38", "R$ 14,25", "R$ 85,63"), e.chargeRows.map { it.kitnet })
        assertEquals(listOf("R$ 285,52", "R$ 14,25", "R$ 299,77"), e.chargeRows.map { it.house })

        val w = s.water
        assertEquals("Água", w.label)
        assertEquals("Conta: R$ 156,80", w.accountLabel)
        assertEquals("Subtotal água", w.subtotal.label)
        assertEquals("1.180 → 1.189 m³", w.measurementRows[1].value)
        assertEquals("23 m³", w.measurementRows[3].value)
        assertEquals("28%", w.kitnetPercent)
        // Divergência documentada (design, decisão 1): o exemplo (Dinero) mostra 38,98 / 99,62
        // e 48,08 / 108,72; aqui o centavo que sobra vai para a kitnet.
        assertEquals(listOf("R$ 38,99", "R$ 9,10", "R$ 48,09"), w.chargeRows.map { it.kitnet })
        assertEquals(listOf("R$ 99,61", "R$ 9,10", "R$ 108,71"), w.chargeRows.map { it.house })
        assertRowsAddUp(e, 385.4)
        assertRowsAddUp(w, 156.8)

        assertEquals("R$ 133,72", s.payable.total.kitnet)
        assertEquals("R$ 408,48", s.payable.total.house)
    }

    @Test fun decimalReadingsAndConsumption() {
        val energy = entry(
            UtilityType.ENERGY, 300.5, 55.3, 250.0, 30.0,
            previousReading = 1234.5, currentReading = 1289.8,
        )
        val e = MonthSummaryBuilder.build(2, 2026, energy, water40x60, issued)!!.energy
        assertEquals("300,5 kWh", e.measurementRows[0].value)
        assertEquals("1.234,5 → 1.289,8 kWh", e.measurementRows[1].value)
        assertEquals("55,3 kWh", e.measurementRows[2].value)
        assertEquals("245,2 kWh", e.measurementRows[3].value)
        assertRowsAddUp(e, 250.0)
    }

    @Test fun oddFeeCentGoesToKitnetAndRowsStillAddUp() {
        val water = entry(UtilityType.WATER, 20.0, 7.0, 99.99, 33.33)
        val w = MonthSummaryBuilder.build(2, 2026, energyCaseA, water, issued)!!.water
        assertEquals(1667L, w.serviceFee.kitnetCents)
        assertEquals(1666L, w.serviceFee.houseCents)
        assertRowsAddUp(w, 99.99)
    }

    @Test fun rowsAddUpForManyInputs() {
        val consumptions = listOf(1.0 to 0.3, 87.5 to 55.0, 120.0 to 42.0, 333.3 to 111.1, 7.0 to 3.0, 12.05 to 0.35, 50.0 to 0.0)
        val bills = listOf(10.01 to 0.01, 437.9 to 59.95, 99.99 to 33.33, 1234.57 to 12.3, 156.8 to 18.2)
        for ((total, kitnet) in consumptions) for ((amount, fee) in bills) {
            val energy = entry(UtilityType.ENERGY, total, kitnet, amount, fee)
            val water = entry(UtilityType.WATER, total, kitnet, amount, fee)
            val s = MonthSummaryBuilder.build(2, 2026, energy, water, issued)
            assertNotNull("$total/$kitnet/$amount/$fee", s)
            assertRowsAddUp(s!!.energy, amount)
            assertRowsAddUp(s.water, amount)
            assertEquals(2 * cents(amount), s.payable.total.kitnetCents + s.payable.total.houseCents)
        }
    }

    // --- Resumo a pagar ---

    @Test fun monthTotalSumsBothBills() {
        val s = MonthSummaryBuilder.build(2, 2026, energyCaseA, water40x60, issued)!!
        val p = s.payable
        assertEquals("Resumo do mês — valores a pagar", p.title)
        assertEquals(SummaryColumns("Conta", "Kitnet", "Casa"), p.columns)
        assertEquals(listOf("Energia", "Água"), p.rows.map { it.label })
        assertEquals(listOf("R$ 73,00", "R$ 40,00"), p.rows.map { it.kitnet })
        assertEquals(listOf("R$ 127,00", "R$ 60,00"), p.rows.map { it.house })
        assertEquals("Total do mês", p.total.label)
        assertEquals("R$ 113,00", p.total.kitnet)
        assertEquals("R$ 187,00", p.total.house)
        assertEquals(11300L, p.total.kitnetCents)
        assertEquals(18700L, p.total.houseCents)
        assertTrue(p.total.isTotal)
        assertFalse(p.rows.any { it.isTotal })
        // As linhas do resumo repetem os subtotais das seções.
        assertEquals(s.energy.subtotal.kitnetCents, p.rows[0].kitnetCents)
        assertEquals(s.water.subtotal.houseCents, p.rows[1].houseCents)
        assertEquals(MonthSummaryBuilder.FOOTNOTE, p.footnote)
    }

    // --- Elegibilidade ---

    @Test fun nullWhenABillIsMissing() {
        assertNull(MonthSummaryBuilder.build(2, 2026, energyCaseA, null, issued))
        assertNull(MonthSummaryBuilder.build(2, 2026, null, water40x60, issued))
        assertNull(MonthSummaryBuilder.build(2, 2026, null, null, issued))
        assertFalse(MonthSummaryBuilder.canShare(2, 2026, energyCaseA, null))
        assertFalse(MonthSummaryBuilder.canShare(2, 2026, null, water40x60))
    }

    @Test fun nullWhenASplitIsInvalid() {
        val zeroFee = water40x60.copy(fixedFee = 0.0)
        val kitnetAboveTotal = energyCaseA.copy(kitnetConsumption = 130.0)
        val amountBelowFee = water40x60.copy(totalAmount = 10.0)
        assertNull(MonthSummaryBuilder.build(2, 2026, energyCaseA, zeroFee, issued))
        assertNull(MonthSummaryBuilder.build(2, 2026, kitnetAboveTotal, water40x60, issued))
        assertNull(MonthSummaryBuilder.build(2, 2026, energyCaseA, amountBelowFee, issued))
        assertFalse(MonthSummaryBuilder.canShare(2, 2026, energyCaseA, zeroFee))
    }

    @Test fun nullWhenEntryHasWrongTypeOrPeriod() {
        assertNull(MonthSummaryBuilder.build(2, 2026, water40x60, water40x60, issued))
        assertNull(MonthSummaryBuilder.build(2, 2026, energyCaseA, water40x60.copy(month = 1), issued))
        assertNull(MonthSummaryBuilder.build(2, 2026, energyCaseA.copy(year = 2025), water40x60, issued))
        assertNull(MonthSummaryBuilder.build(12, 2026, energyCaseA, water40x60, issued))
    }

    @Test fun canShareCompleteMonth() {
        assertTrue(MonthSummaryBuilder.canShare(2, 2026, energyCaseA, water40x60))
        assertEquals("Não foi possível gerar o resumo deste mês.", MonthSummaryBuilder.UNAVAILABLE_MESSAGE)
    }
}
