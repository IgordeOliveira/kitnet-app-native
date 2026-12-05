package com.igoroliveiradev.consumo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EntryIdsTest {
    @Test
    fun formatoTimestampTracoOitoCaracteresBase36() {
        val id = EntryIds.create(nowMillis = 1764950400000, random = Random(42))
        assertTrue(id, Regex("^1764950400000-[0-9a-z]{8}$").matches(id))
    }

    @Test
    fun idsSeguidosSaoDiferentes() {
        val ids = List(1000) { EntryIds.create(nowMillis = 1L) }.toSet()
        assertEquals(1000, ids.size)
    }

    @Test
    fun parseFeeComoNumberOuZero() {
        assertEquals(12.3, RoomSettingsRepository.parseFee("12.3"), 0.0)
        assertEquals(0.0, RoomSettingsRepository.parseFee(null), 0.0)
        assertEquals(0.0, RoomSettingsRepository.parseFee("abc"), 0.0)
        assertEquals(0.0, RoomSettingsRepository.parseFee("NaN"), 0.0)
        assertEquals(12.0, RoomSettingsRepository.parseFee("12"), 0.0)
        assertNotEquals(RoomSettingsRepository.keyFor(com.igoroliveiradev.consumo.domain.model.UtilityType.ENERGY),
            RoomSettingsRepository.keyFor(com.igoroliveiradev.consumo.domain.model.UtilityType.WATER))
    }
}
