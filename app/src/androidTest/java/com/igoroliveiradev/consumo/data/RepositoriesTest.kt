package com.igoroliveiradev.consumo.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.igoroliveiradev.consumo.data.local.AppDatabase
import com.igoroliveiradev.consumo.domain.model.AppSettings
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RepositoriesTest {
    private lateinit var db: AppDatabase
    private lateinit var entries: EntriesRepository
    private lateinit var settings: SettingsRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        entries = RoomEntriesRepository(db.entryDao())
        settings = RoomSettingsRepository(db.settingsDao())
    }

    @After
    fun tearDown() = db.close()

    private fun entry(
        type: UtilityType,
        month: Int,
        year: Int,
        id: String = entries.newId(),
        totalAmount: Double = 200.0,
    ) = Entry(
        id = id,
        type = type,
        month = month,
        year = year,
        totalConsumption = 120.0,
        kitnetConsumption = 42.0,
        kitnetPreviousReading = 1200.0,
        kitnetCurrentReading = 1242.0,
        totalAmount = totalAmount,
        fixedFee = 20.0,
        createdAt = "2026-03-10T12:00:00.000Z",
    )

    @Test
    fun inserirEListarOrdenadoPorAnoEMesDesc() = runTest {
        val jan25 = entry(UtilityType.ENERGY, 0, 2025)
        val dez25 = entry(UtilityType.WATER, 11, 2025)
        val mar26 = entry(UtilityType.ENERGY, 2, 2026)
        val fev26 = entry(UtilityType.WATER, 1, 2026)
        listOf(jan25, dez25, mar26, fev26).forEach { entries.add(it) }

        val list = entries.entries.first()
        assertEquals(listOf(mar26, fev26, dez25, jan25), list)
        assertEquals(dez25, entries.getById(dez25.id))
        assertEquals(mar26, entries.getByPeriod(UtilityType.ENERGY, 2, 2026))
        assertNull(entries.getByPeriod(UtilityType.WATER, 2, 2026))
    }

    @Test
    fun rejeitarDuplicadoDoMesmoTipoEMes() = runTest {
        entries.add(entry(UtilityType.ENERGY, 2, 2026))
        try {
            entries.add(entry(UtilityType.ENERGY, 2, 2026))
            fail("esperava DuplicateEntryException")
        } catch (e: DuplicateEntryException) {
            assertEquals("Já existe um lançamento deste tipo para este mês.", e.message)
        }
        // Outro tipo no mesmo mês é permitido.
        entries.add(entry(UtilityType.WATER, 2, 2026))
        assertEquals(2, entries.entries.first().size)
    }

    @Test
    fun atualizarSemMudarPeriodoNaoEDuplicadoEPreservaCreatedAt() = runTest {
        val original = entry(UtilityType.ENERGY, 2, 2026)
        entries.add(original)
        entries.update(original.copy(totalAmount = 250.0, createdAt = "outro"))
        val saved = entries.getById(original.id)!!
        assertEquals(250.0, saved.totalAmount, 0.0)
        assertEquals(original.createdAt, saved.createdAt)
    }

    @Test
    fun atualizarParaPeriodoOcupadoEDuplicado() = runTest {
        entries.add(entry(UtilityType.ENERGY, 2, 2026))
        val other = entry(UtilityType.ENERGY, 3, 2026)
        entries.add(other)
        try {
            entries.update(other.copy(month = 2))
            fail("esperava DuplicateEntryException")
        } catch (_: DuplicateEntryException) {
        }
    }

    @Test
    fun remover() = runTest {
        val e = entry(UtilityType.WATER, 2, 2026)
        entries.add(e)
        entries.remove(e.id)
        assertTrue(entries.entries.first().isEmpty())
        assertNull(entries.getById(e.id))
    }

    @Test
    fun salvarELerUltimaTaxa() = runTest {
        assertEquals(0.0, settings.lastFee(UtilityType.ENERGY), 0.0)
        assertEquals(AppSettings(), settings.settings.first())

        settings.saveLastFee(UtilityType.ENERGY, 12.3)
        settings.saveLastFee(UtilityType.WATER, 8.5)
        settings.saveLastFee(UtilityType.ENERGY, 15.75) // sobrescreve (upsert)

        assertEquals(15.75, settings.lastFee(UtilityType.ENERGY), 0.0)
        assertEquals(8.5, settings.lastFee(UtilityType.WATER), 0.0)
        assertEquals(AppSettings(lastFeeEnergy = 15.75, lastFeeWater = 8.5), settings.settings.first())
    }
}
