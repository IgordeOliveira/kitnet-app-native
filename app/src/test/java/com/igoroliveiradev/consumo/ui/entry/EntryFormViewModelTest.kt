package com.igoroliveiradev.consumo.ui.entry

import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.validation.EntryValidator
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EntryFormViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(
        entries: FakeEntriesRepository = FakeEntriesRepository(),
        settings: FakeSettingsRepository = FakeSettingsRepository(),
        type: UtilityType = UtilityType.ENERGY,
        month: Int = 2,
        year: Int = 2026,
        initial: Entry? = null,
    ) = EntryFormViewModel(
        entries, settings, type, month, year, initial,
        now = { Instant.parse("2026-03-10T12:00:00Z") },
    )

    private fun EntryFormViewModel.fillCaseA() {
        onTotalConsumptionChange("120")
        onPreviousReadingChange("0")
        onCurrentReadingChange("42")
        onTotalAmountChange("20000")
        onFixedFeeChange("2000")
    }

    // --- Pré-preenchimentos ---

    @Test
    fun newEntry_prefillsLastFeeOfSameType() {
        val settings = FakeSettingsRepository(mapOf(UtilityType.ENERGY to 12.3, UtilityType.WATER to 5.0))
        val v = vm(settings = settings)
        assertEquals("R$ 12,30", v.uiState.value.values.fixedFee)
    }

    @Test
    fun newEntry_withoutSavedFee_leavesFeeEmpty() {
        assertEquals("", vm().uiState.value.values.fixedFee)
    }

    @Test
    fun newEntry_prefillsPreviousReadingAcrossYearBoundary() {
        val repo = FakeEntriesRepository(listOf(entry("w", UtilityType.WATER, 11, 2025, current = 310.0)))
        val v = vm(entries = repo, type = UtilityType.WATER, month = 0, year = 2026)
        assertEquals("310", v.uiState.value.values.kitnetPreviousReading)
    }

    @Test
    fun newEntry_withoutPreviousMonth_leavesPreviousReadingEmpty() {
        val repo = FakeEntriesRepository(listOf(entry("e", UtilityType.WATER, 1, 2026, current = 310.0)))
        val v = vm(entries = repo, type = UtilityType.ENERGY, month = 2, year = 2026)
        assertEquals("", v.uiState.value.values.kitnetPreviousReading)
    }

    @Test
    fun newEntry_previousReadingFollowsEntriesUntilEdited() {
        val repo = FakeEntriesRepository()
        val v = vm(entries = repo)
        assertEquals("", v.uiState.value.values.kitnetPreviousReading)

        // Os lançamentos chegam depois (Flow do Room): a leitura anterior é preenchida.
        repo.state.value = listOf(entry("feb", UtilityType.ENERGY, 1, 2026, current = 1200.5))
        assertEquals("1200.5", v.uiState.value.values.kitnetPreviousReading)

        // Editada pelo usuário, não é mais sobrescrita.
        v.onPreviousReadingChange("1100")
        repo.state.value = listOf(entry("feb", UtilityType.ENERGY, 1, 2026, current = 1300.0))
        assertEquals("1100", v.uiState.value.values.kitnetPreviousReading)
    }

    @Test
    fun editing_loadsEntryValuesAndIgnoresPrefill() {
        val existing = entry("mar", UtilityType.ENERGY, 2, 2026, previous = 1200.0, current = 1242.0, total = 45.5, amount = 437.9, fee = 12.3)
        val repo = FakeEntriesRepository(listOf(existing, entry("feb", UtilityType.ENERGY, 1, 2026, current = 999.0)))
        val settings = FakeSettingsRepository(mapOf(UtilityType.ENERGY to 50.0))
        val v = vm(entries = repo, settings = settings, initial = existing)
        val values = v.uiState.value.values
        assertEquals("45.5", values.totalConsumption)
        assertEquals("1200", values.kitnetPreviousReading)
        assertEquals("1242", values.kitnetCurrentReading)
        assertEquals("R$ 437,90", values.totalAmount)
        assertEquals("R$ 12,30", values.fixedFee)
        assertTrue(v.uiState.value.isEditing)
    }

    // --- Prévia e máscara ---

    @Test
    fun caseA_previewShows35PercentAnd73_127() {
        val v = vm()
        v.fillCaseA()
        val state = v.uiState.value
        assertEquals("R$ 200,00", state.values.totalAmount)
        assertNotNull(state.split)
        val split = state.split!!
        assertEquals(0.35, split.ratio, 1e-9)
        assertEquals(73.0, split.kitnetAmount, 0.0)
        assertEquals(127.0, split.mainHouseAmount, 0.0)
    }

    @Test
    fun incompleteForm_hasNoPreview() {
        val v = vm()
        v.onTotalConsumptionChange("120")
        assertNull(v.uiState.value.split)
    }

    // --- Validação ---

    @Test
    fun errorsHiddenUntilSaveAttempt() {
        val v = vm()
        v.onTotalConsumptionChange("120")
        assertTrue(v.uiState.value.errors.isEmpty())
        v.save()
        assertTrue(v.uiState.value.errors.contains(EntryValidator.MSG_PREVIOUS_READING))
    }

    @Test
    fun currentBelowPrevious_showsErrorAndDoesNotSave() = runTest(dispatcher) {
        val repo = FakeEntriesRepository()
        val v = vm(entries = repo)
        v.fillCaseA()
        v.onPreviousReadingChange("500")
        v.onCurrentReadingChange("480")
        v.save()
        assertTrue(v.uiState.value.errors.contains(EntryValidator.MSG_READING_ORDER))
        assertTrue(repo.state.value.isEmpty())
    }

    @Test
    fun duplicateInList_showsDuplicateMessage() {
        val repo = FakeEntriesRepository(listOf(entry("x", UtilityType.ENERGY, 2, 2026)))
        val v = vm(entries = repo)
        v.fillCaseA()
        v.save()
        assertEquals(listOf(EntryValidator.MSG_DUPLICATE), v.uiState.value.errors)
        assertEquals(1, repo.state.value.size)
    }

    @Test
    fun duplicateFromRepository_showsDuplicateMessage() = runTest(dispatcher) {
        val repo = FakeEntriesRepository().apply { failNextWithDuplicate = true }
        val settings = FakeSettingsRepository()
        val v = vm(entries = repo, settings = settings)
        val events = mutableListOf<EntryFormEvent>()
        val job = launch { v.events.collect { events += it } }
        v.fillCaseA()
        v.save()
        assertEquals(listOf(EntryValidator.MSG_DUPLICATE), v.uiState.value.errors)
        assertFalse(v.uiState.value.submitting)
        assertTrue(events.isEmpty())
        assertEquals(0.0, settings.lastFee(UtilityType.ENERGY), 0.0)

        // Editar um campo limpa o erro do repositório.
        v.onTotalConsumptionChange("121")
        assertTrue(v.uiState.value.errors.isEmpty())
        job.cancel()
    }

    // --- Salvar e excluir ---

    @Test
    fun save_insertsEntryAndSavesLastFee() = runTest(dispatcher) {
        val repo = FakeEntriesRepository()
        val settings = FakeSettingsRepository(mapOf(UtilityType.ENERGY to 10.0))
        val v = vm(entries = repo, settings = settings)
        v.fillCaseA()
        v.onFixedFeeChange("2050") // R$ 20,50
        v.save()
        assertEquals(EntryFormEvent.Saved, v.events.first())

        val saved = repo.state.value.single()
        assertEquals("new-id", saved.id)
        assertEquals(UtilityType.ENERGY, saved.type)
        assertEquals(2, saved.month)
        assertEquals(2026, saved.year)
        assertEquals(120.0, saved.totalConsumption, 0.0)
        assertEquals(42.0, saved.kitnetConsumption, 0.0)
        assertEquals(200.0, saved.totalAmount, 0.0)
        assertEquals(20.5, saved.fixedFee, 0.0)
        assertEquals("2026-03-10T12:00:00.000Z", saved.createdAt)
        assertEquals(20.5, settings.lastFee(UtilityType.ENERGY), 0.0)
    }

    @Test
    fun editing_updatesWithoutDuplicateAndKeepsIdAndCreatedAt() = runTest(dispatcher) {
        val existing = entry("mar", UtilityType.WATER, 2, 2026, previous = 10.0, current = 20.0, total = 50.0, amount = 100.0, fee = 10.0)
        val repo = FakeEntriesRepository(listOf(existing))
        val settings = FakeSettingsRepository()
        val v = vm(entries = repo, settings = settings, type = UtilityType.WATER, initial = existing)
        v.onCurrentReadingChange("25")
        v.save()
        assertEquals(EntryFormEvent.Saved, v.events.first())
        assertTrue(v.uiState.value.errors.isEmpty())

        val updated = repo.state.value.single()
        assertEquals("mar", updated.id)
        assertEquals(existing.createdAt, updated.createdAt)
        assertEquals(15.0, updated.kitnetConsumption, 0.0)
        assertEquals(10.0, settings.lastFee(UtilityType.WATER), 0.0)
    }

    @Test
    fun delete_removesEntryAndEmitsDeleted() = runTest(dispatcher) {
        val existing = entry("mar", UtilityType.WATER, 2, 2026)
        val repo = FakeEntriesRepository(listOf(existing))
        val v = vm(entries = repo, type = UtilityType.WATER, initial = existing)
        v.delete()
        assertEquals(EntryFormEvent.Deleted, v.events.first())
        assertTrue(repo.state.value.isEmpty())
    }

    @Test
    fun formatReading_matchesJsString() {
        assertEquals("120", formatReading(120.0))
        assertEquals("45.5", formatReading(45.5))
        assertEquals("10000000", formatReading(1.0e7))
        assertEquals("0", formatReading(0.0))
    }
}
