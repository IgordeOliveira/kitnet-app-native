package com.igoroliveiradev.consumo.ui.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.igoroliveiradev.consumo.data.EntriesRepository
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.period.Period
import com.igoroliveiradev.consumo.ui.components.MonthCardTags
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistoryScreenTest {

    companion object {
        /** Emulador dormindo/bloqueado impede a Activity de teste de ficar visível. */
        @JvmStatic
        @BeforeClass
        fun wakeDevice() {
            val ui = InstrumentationRegistry.getInstrumentation().uiAutomation
            listOf("input keyevent KEYCODE_WAKEUP", "wm dismiss-keyguard").forEach { cmd ->
                ui.executeShellCommand(cmd).close()
            }
            Thread.sleep(500)
        }

        /** Mês atual fixo: Dezembro/2026 (mês 11). */
        private val TODAY = Period(11, 2026)
    }

    @get:Rule
    val rule = createComposeRule()

    private class FakeEntriesRepository(initial: List<Entry>) : EntriesRepository {
        val flow = MutableStateFlow(initial)
        override val entries = flow
        override suspend fun getById(id: String) = flow.value.firstOrNull { it.id == id }
        override suspend fun getByPeriod(type: UtilityType, month: Int, year: Int) =
            flow.value.firstOrNull { it.type == type && it.month == month && it.year == year }
        override suspend fun add(entry: Entry) { flow.value = flow.value + entry }
        override suspend fun update(entry: Entry) { flow.value = flow.value.map { if (it.id == entry.id) entry else it } }
        override suspend fun remove(id: String) { flow.value = flow.value.filterNot { it.id == id } }
    }

    private fun entry(type: UtilityType, month: Int, year: Int) = Entry(
        id = "${type.storageKey}-$year-$month",
        type = type,
        month = month,
        year = year,
        totalConsumption = 120.0,
        kitnetConsumption = 42.0,
        kitnetPreviousReading = 100.0,
        kitnetCurrentReading = 142.0,
        totalAmount = 200.0,
        fixedFee = 20.0,
        createdAt = "2026-01-01T00:00:00Z",
    )

    /** 10 meses anteriores (Fev..Nov/2026), energia + água; o mês atual só tem energia. */
    private fun tenPastMonths(): List<Entry> =
        (1..10).flatMap { listOf(entry(UtilityType.ENERGY, it, 2026), entry(UtilityType.WATER, it, 2026)) } +
            entry(UtilityType.ENERGY, 11, 2026)

    private var opened: Pair<Int, Int>? = null
    private var shared: Pair<Int, Int>? = null

    private fun setScreen(entries: List<Entry>): HistoryViewModel {
        val vm = HistoryViewModel(FakeEntriesRepository(entries), today = { TODAY })
        rule.setContent {
            ConsumoTheme {
                // Altura fixa: garante que só o primeiro lote cabe antes de rolar.
                Box(Modifier.fillMaxWidth().height(640.dp)) {
                    HistoryScreen(
                        onOpenMonth = { m, y -> opened = m to y },
                        onShareMonth = { m, y -> shared = m to y },
                        viewModel = vm,
                    )
                }
            }
        }
        rule.waitForIdle()
        return vm
    }

    @Test
    fun scrollingToEnd_loadsPastMonthsInBatchesOfFour() {
        val vm = setScreen(tenPastMonths())

        rule.onNodeWithText(HISTORY_TITLE).assertIsDisplayed()
        rule.onNodeWithText("MES ATUAL").assertIsDisplayed()
        rule.onNodeWithText("Falta agua").assertIsDisplayed()
        rule.onNodeWithTag(HistoryTags.LIST).performScrollToNode(hasText("MESES ANTERIORES (10)"))
        rule.onNodeWithText("MESES ANTERIORES (10)").assertIsDisplayed()
        assertEquals(4, vm.uiState.value.visiblePast.size)
        // Novembro..Agosto carregados; Julho (06) ainda não.
        rule.onNodeWithTag(MonthCardTags.card(6, 2026)).assertDoesNotExist()

        // Rola até o fim da lista (rodapé "Carregando mais meses..."): mais 4 meses entram.
        // Itens: título, banner, rótulo, meses visíveis e o rodapé por último.
        rule.onNodeWithText(HISTORY_LOADING_MORE).assertDoesNotExist()
        rule.onNodeWithTag(HistoryTags.LIST).performScrollToIndex(footerIndex(4))
        rule.waitForIdle()
        assertEquals(8, vm.uiState.value.visiblePast.size)
        rule.onNodeWithTag(MonthCardTags.card(6, 2026)).assertIsDisplayed()

        // Último lote (2 meses) e rodapé final.
        rule.onNodeWithTag(HistoryTags.LIST).performScrollToIndex(footerIndex(8))
        rule.waitForIdle()
        assertEquals(10, vm.uiState.value.visiblePast.size)
        rule.onNodeWithTag(HistoryTags.LIST).performScrollToIndex(footerIndex(10))
        rule.onNodeWithText(HISTORY_ALL_LOADED).assertIsDisplayed()
        rule.onNodeWithText(HISTORY_LOADING_MORE).assertDoesNotExist()
        rule.onNodeWithTag(MonthCardTags.card(1, 2026)).assertIsDisplayed()
    }

    /** Índice do rodapé com [visible] meses anteriores carregados. */
    private fun footerIndex(visible: Int) = 3 + visible

    @Test
    fun empty_showsCurrentBannerAndEmptyText() {
        setScreen(emptyList())
        rule.onNodeWithText("DEZEMBRO").assertIsDisplayed()
        rule.onNodeWithText("Sem lancamentos").assertIsDisplayed()
        rule.onNodeWithText(HISTORY_EMPTY).assertIsDisplayed()
        rule.onNodeWithText("MESES ANTERIORES", substring = true).assertDoesNotExist()
    }

    @Test
    fun tapOpensMonth() {
        setScreen(tenPastMonths())
        rule.onNodeWithTag(MonthCardTags.card(11, 2026)).performClick()
        assertEquals(11 to 2026, opened)
    }

    @Test
    fun longPressIncompleteMonth_showsOnlyEditAndCancel() {
        setScreen(tenPastMonths())
        rule.onNodeWithTag(MonthCardTags.card(11, 2026)).performTouchInput { longClick() }
        rule.onNodeWithText("Dezembro 2026").assertIsDisplayed()
        rule.onNodeWithText("Complete energia e água para compartilhar o resumo.").assertIsDisplayed()
        rule.onNodeWithText("Compartilhar").assertDoesNotExist()
        rule.onNodeWithText("Cancelar").assertIsDisplayed()
        rule.onNodeWithText("Editar").performClick()
        assertEquals(11 to 2026, opened)
        rule.onNodeWithText("Dezembro 2026").assertDoesNotExist()
    }

    @Test
    fun longPressCompleteMonth_canShare() {
        setScreen(tenPastMonths())
        rule.onNodeWithTag(HistoryTags.LIST).performScrollToNode(hasTestTag(MonthCardTags.card(10, 2026)))
        rule.onNodeWithTag(MonthCardTags.card(10, 2026)).performTouchInput { longClick() }
        rule.onNodeWithText("Novembro 2026").assertIsDisplayed()
        rule.onNodeWithText("Escolha uma ação para este mês.").assertIsDisplayed()
        rule.onNodeWithText("Compartilhar").performClick()
        assertEquals(10 to 2026, shared)
        rule.onNodeWithText("Novembro 2026").assertDoesNotExist()
    }
}
