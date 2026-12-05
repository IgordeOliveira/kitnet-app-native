package com.igoroliveiradev.consumo.domain.validation

import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.EntryFormValues
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.validation.EntryValidator.MSG_AMOUNT_NOT_ABOVE_FEE
import com.igoroliveiradev.consumo.domain.validation.EntryValidator.MSG_CURRENT_READING
import com.igoroliveiradev.consumo.domain.validation.EntryValidator.MSG_DUPLICATE
import com.igoroliveiradev.consumo.domain.validation.EntryValidator.MSG_FEE
import com.igoroliveiradev.consumo.domain.validation.EntryValidator.MSG_KITNET_CONSUMPTION
import com.igoroliveiradev.consumo.domain.validation.EntryValidator.MSG_KITNET_OVER_TOTAL
import com.igoroliveiradev.consumo.domain.validation.EntryValidator.MSG_PREVIOUS_READING
import com.igoroliveiradev.consumo.domain.validation.EntryValidator.MSG_READING_ORDER
import com.igoroliveiradev.consumo.domain.validation.EntryValidator.MSG_TOTAL_AMOUNT
import com.igoroliveiradev.consumo.domain.validation.EntryValidator.MSG_TOTAL_CONSUMPTION
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntryValidatorTest {

    private val valid = EntryFormValues(
        type = UtilityType.ENERGY, month = 2, year = 2026,
        totalConsumption = "120",
        kitnetPreviousReading = "1200",
        kitnetCurrentReading = "1242",
        totalAmount = "R$ 200,00",
        fixedFee = "R$ 20,00",
    )

    private val existingEnergyMarch = Entry(
        id = "e1", type = UtilityType.ENERGY, month = 2, year = 2026,
        totalConsumption = 120.0, kitnetConsumption = 42.0,
        kitnetPreviousReading = 1200.0, kitnetCurrentReading = 1242.0,
        totalAmount = 200.0, fixedFee = 20.0, createdAt = "2026-03-10T00:00:00Z",
    )

    private fun errors(values: EntryFormValues, existing: List<Entry> = emptyList(), editingId: String? = null) =
        EntryValidator.validate(values, existing, editingId).errors

    @Test fun validForm() {
        val r = EntryValidator.validate(valid, emptyList())
        assertTrue(r.valid)
        assertEquals(emptyList<String>(), r.errors)
    }

    @Test fun parsedValues() {
        val p = EntryValidator.parse(valid)
        assertEquals(42.0, p.kitnetConsumption!!, 0.0)
        assertEquals(200.0, p.totalAmount!!, 0.0)
        assertEquals(20.0, p.fixedFee!!, 0.0)
    }

    @Test fun emptyFormListsAllMessagesInOrder() {
        val empty = EntryFormValues(UtilityType.WATER, 0, 2026)
        assertEquals(
            listOf(MSG_TOTAL_CONSUMPTION, MSG_PREVIOUS_READING, MSG_CURRENT_READING, MSG_TOTAL_AMOUNT, MSG_FEE),
            errors(empty),
        )
    }

    @Test fun totalConsumptionZero() {
        assertEquals(
            listOf(MSG_TOTAL_CONSUMPTION),
            errors(valid.copy(totalConsumption = "0", kitnetCurrentReading = "1200")),
        )
        // Como no original, 0 ainda é comparado ao consumo da kitnet (42 > 0).
        assertEquals(
            listOf(MSG_TOTAL_CONSUMPTION, MSG_KITNET_OVER_TOTAL),
            errors(valid.copy(totalConsumption = "0")),
        )
    }

    @Test fun negativeReadings() {
        assertEquals(
            listOf(MSG_PREVIOUS_READING),
            errors(valid.copy(kitnetPreviousReading = "-1", kitnetCurrentReading = "42")),
        )
    }

    @Test fun currentBelowPrevious() {
        assertEquals(
            // O original também acrescenta a mensagem de consumo não calculável.
            listOf(MSG_READING_ORDER, MSG_KITNET_CONSUMPTION),
            errors(valid.copy(kitnetPreviousReading = "500", kitnetCurrentReading = "480")),
        )
    }

    @Test fun kitnetAboveTotal() {
        assertEquals(
            listOf(MSG_KITNET_OVER_TOTAL),
            errors(valid.copy(kitnetPreviousReading = "0", kitnetCurrentReading = "121")),
        )
    }

    @Test fun amountMissingOrZero() {
        assertEquals(listOf(MSG_TOTAL_AMOUNT), errors(valid.copy(totalAmount = "")))
        // "0" e taxa 20: fatura ≤ 0 e fatura ≤ taxa.
        assertEquals(
            listOf(MSG_TOTAL_AMOUNT, MSG_AMOUNT_NOT_ABOVE_FEE),
            errors(valid.copy(totalAmount = "0")),
        )
    }

    @Test fun feeMissing() {
        assertEquals(listOf(MSG_FEE), errors(valid.copy(fixedFee = "")))
    }

    @Test fun amountNotAboveFee() {
        assertEquals(
            listOf(MSG_AMOUNT_NOT_ABOVE_FEE),
            errors(valid.copy(totalAmount = "R$ 50,00", fixedFee = "R$ 50,00")),
        )
    }

    @Test fun duplicateBlocked() {
        assertEquals(listOf(MSG_DUPLICATE), errors(valid, listOf(existingEnergyMarch)))
    }

    @Test fun editingSameEntryIsNotDuplicate() {
        assertTrue(errors(valid, listOf(existingEnergyMarch), editingId = "e1").isEmpty())
    }

    @Test fun otherTypeOrMonthIsNotDuplicate() {
        assertTrue(errors(valid.copy(type = UtilityType.WATER), listOf(existingEnergyMarch)).isEmpty())
        assertTrue(errors(valid.copy(month = 3), listOf(existingEnergyMarch)).isEmpty())
        assertTrue(errors(valid.copy(year = 2025), listOf(existingEnergyMarch)).isEmpty())
    }

    @Test fun editingAnotherEntryStillDuplicate() {
        assertFalse(EntryValidator.validate(valid, listOf(existingEnergyMarch), editingId = "other").valid)
    }

    @Test fun multipleErrorsKeepOriginalOrder() {
        val values = valid.copy(
            totalConsumption = "10",
            kitnetPreviousReading = "0",
            kitnetCurrentReading = "42",
            totalAmount = "R$ 20,00",
            fixedFee = "R$ 20,00",
        )
        assertEquals(
            listOf(MSG_KITNET_OVER_TOTAL, MSG_AMOUNT_NOT_ABOVE_FEE, MSG_DUPLICATE),
            errors(values, listOf(existingEnergyMarch)),
        )
    }
}
