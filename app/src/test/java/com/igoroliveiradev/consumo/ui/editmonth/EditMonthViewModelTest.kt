package com.igoroliveiradev.consumo.ui.editmonth

import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.ui.entry.FakeEntriesRepository
import com.igoroliveiradev.consumo.ui.entry.entry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditMonthViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val energyMar = entry("e-mar", UtilityType.ENERGY, 2, 2026)
    private val waterMar = entry("w-mar", UtilityType.WATER, 2, 2026)
    private val energyFeb = entry("e-feb", UtilityType.ENERGY, 1, 2026)

    @Test
    fun `carrega so os lancamentos do mes`() {
        val repo = FakeEntriesRepository(listOf(energyMar, energyFeb))
        val state = EditMonthViewModel(repo, 2, 2026).uiState.value
        assertEquals("Março 2026", state.title)
        assertEquals(energyMar, state.energyEntry)
        assertNull(state.waterEntry)
        assertFalse(state.isLoading)
    }

    @Test
    fun `abrir um tipo lancado edita o lancamento`() {
        val vm = EditMonthViewModel(FakeEntriesRepository(listOf(energyMar, waterMar)), 2, 2026)
        vm.onSelectType(UtilityType.WATER)
        assertEquals(UtilityType.WATER, vm.uiState.value.selectedType)
        assertEquals(waterMar, vm.uiState.value.formEntry)
    }

    @Test
    fun `completar mes pela edicao abre um formulario novo`() {
        val vm = EditMonthViewModel(FakeEntriesRepository(listOf(energyMar)), 2, 2026)
        vm.onSelectType(UtilityType.WATER)
        assertEquals(UtilityType.WATER, vm.uiState.value.selectedType)
        assertNull(vm.uiState.value.formEntry)
    }

    @Test
    fun `excluir mantem o formulario ate o evento e depois volta aos cartoes`() {
        val repo = FakeEntriesRepository(listOf(energyMar, waterMar))
        val vm = EditMonthViewModel(repo, 2, 2026)
        vm.onSelectType(UtilityType.WATER)

        repo.state.value = listOf(energyMar) // exclusão chegou ao banco antes do evento
        assertEquals(waterMar, vm.uiState.value.formEntry)
        assertNull(vm.uiState.value.waterEntry)

        vm.onFormFinished()
        val state = vm.uiState.value
        assertNull(state.selectedType)
        assertNull(state.formEntry)
        assertEquals(1, state.formKey)
    }

    @Test
    fun `voltar fecha o formulario`() {
        val vm = EditMonthViewModel(FakeEntriesRepository(listOf(energyMar)), 2, 2026)
        vm.onSelectType(UtilityType.ENERGY)
        vm.onBackFromForm()
        assertNull(vm.uiState.value.selectedType)
        assertNull(vm.uiState.value.formEntry)
        assertEquals(0, vm.uiState.value.formKey)
    }

    @Test
    fun `periodo invalido nao abre formulario`() {
        val vm = EditMonthViewModel(FakeEntriesRepository(), 12, 2026)
        assertFalse(vm.uiState.value.isValidPeriod)
        assertEquals("Editar mês", vm.uiState.value.title)
        vm.onSelectType(UtilityType.ENERGY)
        assertNull(vm.uiState.value.selectedType)
        assertTrue(EditMonthViewModel(FakeEntriesRepository(), 0, 2026).uiState.value.isValidPeriod)
    }
}
