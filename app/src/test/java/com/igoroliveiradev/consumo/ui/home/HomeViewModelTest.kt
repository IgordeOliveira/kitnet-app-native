package com.igoroliveiradev.consumo.ui.home

import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.period.Period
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
class HomeViewModelTest {

    private val today = Period(2, 2026)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(repo: FakeEntriesRepository = FakeEntriesRepository()) = HomeViewModel(repo) { today }

    @Test
    fun `comeca no mes atual com os dois tipos livres`() {
        val state = vm().uiState.value
        assertEquals(today, state.selected)
        assertTrue(state.isLaunchingCurrentMonth)
        assertFalse(state.energyDone)
        assertFalse(state.waterDone)
        assertFalse(state.isLoading)
        assertNull(state.selectedType)
    }

    @Test
    fun `tipo ja lancado no mes atual mostra Ja lancado e nao abre`() {
        val repo = FakeEntriesRepository(listOf(entry("e", UtilityType.ENERGY, 2, 2026)))
        val vm = vm(repo)
        assertTrue(vm.uiState.value.energyDone)
        assertEquals("Já lançado", vm.uiState.value.doneBadgeLabel)

        vm.onSelectType(UtilityType.ENERGY)
        assertNull(vm.uiState.value.selectedType)

        vm.onSelectType(UtilityType.WATER)
        assertEquals(UtilityType.WATER, vm.uiState.value.selectedType)
        assertTrue(vm.uiState.value.isFormOpen)
    }

    @Test
    fun `outro mes usa o selo com o nome do mes`() {
        val repo = FakeEntriesRepository(listOf(entry("w", UtilityType.WATER, 0, 2025)))
        val vm = vm(repo)
        vm.onMonthChange(0, 2025)
        val state = vm.uiState.value
        assertFalse(state.isLaunchingCurrentMonth)
        assertTrue(state.waterDone)
        assertEquals("Já lançado (Janeiro 2025)", state.doneBadgeLabel)
    }

    @Test
    fun `mes com energia e agua fica completo`() {
        val repo = FakeEntriesRepository(
            listOf(entry("e", UtilityType.ENERGY, 2, 2026), entry("w", UtilityType.WATER, 2, 2026)),
        )
        val vm = vm(repo)
        assertTrue(vm.uiState.value.monthComplete)
        vm.onSelectType(UtilityType.WATER)
        assertNull(vm.uiState.value.selectedType)
    }

    @Test
    fun `trocar o mes fecha o formulario`() {
        val vm = vm()
        vm.onSelectType(UtilityType.ENERGY)
        vm.onMonthChange(5, 2025)
        assertEquals(Period(5, 2025), vm.uiState.value.selected)
        assertNull(vm.uiState.value.selectedType)
    }

    @Test
    fun `voltar fecha o formulario sem trocar a chave`() {
        val vm = vm()
        vm.onSelectType(UtilityType.ENERGY)
        vm.onBackFromForm()
        assertNull(vm.uiState.value.selectedType)
        assertEquals(0, vm.uiState.value.formKey)
    }

    @Test
    fun `salvar fecha o formulario e renova a chave`() {
        val repo = FakeEntriesRepository()
        val vm = vm(repo)
        vm.onSelectType(UtilityType.ENERGY)
        repo.state.value = listOf(entry("e", UtilityType.ENERGY, 2, 2026))
        // O formulário segue aberto até o evento "salvo", mesmo com o tipo já lançado.
        assertEquals(UtilityType.ENERGY, vm.uiState.value.selectedType)

        vm.onSaved()
        val state = vm.uiState.value
        assertNull(state.selectedType)
        assertEquals(1, state.formKey)
        assertTrue(state.energyDone)
    }

    @Test
    fun `historico acompanha os lancamentos`() {
        val repo = FakeEntriesRepository()
        val vm = vm(repo)
        assertEquals(HomeEmptyState.NO_ENTRIES, vm.uiState.value.history.empty)

        repo.state.value = (0..4).map { entry("e$it", UtilityType.ENERGY, it, 2025) }
        val history = vm.uiState.value.history
        assertNull(history.empty)
        assertEquals(listOf(4, 3), history.recent.map { it.month })
        assertEquals(3, history.hiddenCount)
    }
}
