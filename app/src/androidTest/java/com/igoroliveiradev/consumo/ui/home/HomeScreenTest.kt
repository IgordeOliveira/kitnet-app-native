package com.igoroliveiradev.consumo.ui.home

import android.app.KeyguardManager
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.period.Period
import com.igoroliveiradev.consumo.ui.components.MonthCardTags
import com.igoroliveiradev.consumo.ui.entry.EntryFormTags
import com.igoroliveiradev.consumo.ui.entry.EntryFormViewModel
import com.igoroliveiradev.consumo.ui.entry.FakeEntriesRepository
import com.igoroliveiradev.consumo.ui.entry.FakeSettingsRepository
import com.igoroliveiradev.consumo.ui.entry.entry
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme
import org.junit.Assert.assertEquals
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    companion object {
        /**
         * Emulador dormindo/bloqueado impede a Activity de teste de ficar visível.
         * Só usa o UiAutomation se a tela estiver apagada/bloqueada: outro cliente (ex.: o helper
         * do agent-device) pode já segurá-lo, e uma conexão falha derruba o runner no fim.
         */
        @JvmStatic
        @BeforeClass
        fun wakeDevice() {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val awake = context.getSystemService(PowerManager::class.java).isInteractive
            val locked = context.getSystemService(KeyguardManager::class.java).isKeyguardLocked
            if (awake && !locked) return
            runCatching {
                val ui = InstrumentationRegistry.getInstrumentation().uiAutomation
                listOf("input keyevent KEYCODE_WAKEUP", "wm dismiss-keyguard").forEach { cmd ->
                    ui.executeShellCommand(cmd).close()
                }
                Thread.sleep(500)
            }
        }

        /** Mês atual fixo: Dezembro/2026 (mês 11). */
        private val TODAY = Period(11, 2026)
    }

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val settings = FakeSettingsRepository()
    private lateinit var entries: FakeEntriesRepository
    private lateinit var viewModel: HomeViewModel
    private val opened = mutableListOf<Pair<Int, Int>>()
    private val shared = mutableListOf<Pair<Int, Int>>()
    private var historyOpened = 0

    private fun setHome(initial: List<com.igoroliveiradev.consumo.domain.model.Entry> = emptyList()) {
        entries = FakeEntriesRepository(initial)
        rule.runOnUiThread { viewModel = HomeViewModel(entries) { TODAY } }
        rule.setContent {
            ConsumoTheme {
                HomeScreen(
                    viewModel = viewModel,
                    onOpenMonth = { m, y -> opened += m to y },
                    onOpenHistory = { historyOpened++ },
                    onShareMonth = { m, y -> shared += m to y },
                    entryFormFactory = { t, m, y -> EntryFormViewModel.factory(entries, settings, t, m, y) },
                )
            }
        }
    }

    private fun scrollListTo(text: String) {
        rule.onNodeWithTag(HomeTags.LIST).performScrollToNode(hasText(text))
    }

    private fun type(tag: String, text: String) {
        rule.onNodeWithTag(tag).performScrollTo().performTextInput(text)
    }

    @Test
    fun semLancamentos_mostraCartoesETextoDeVazio() {
        setHome()
        rule.onNodeWithText("Controle de consumo").assertIsDisplayed()
        rule.onNodeWithText("NOVO LANÇAMENTO").assertIsDisplayed()
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.ENERGY)).assertIsEnabled()
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.WATER)).assertIsEnabled()
        scrollListTo(HOME_EMPTY_NO_ENTRIES)
        rule.onNodeWithText(HOME_EMPTY_NO_ENTRIES).assertIsDisplayed()
        rule.onNodeWithText("HISTÓRICO").assertIsDisplayed()
    }

    @Test
    fun tipoJaLancado_ficaDesabilitadoComSelo() {
        setHome(listOf(entry("e", UtilityType.ENERGY, 11, 2026)))
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.ENERGY)).assertIsNotEnabled()
        rule.onNodeWithText("Já lançado").assertIsDisplayed()
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.WATER)).assertIsEnabled()
    }

    @Test
    fun mesCompleto_mostraMesJaLancado() {
        setHome(listOf(entry("e", UtilityType.ENERGY, 11, 2026), entry("w", UtilityType.WATER, 11, 2026)))
        rule.onNodeWithTag(HomeTags.MONTH_DONE).assertIsDisplayed()
        rule.onNodeWithText("Mês já lançado").assertIsDisplayed()
        rule.onNodeWithText("Dezembro 2026 — Energia e Água registrados").assertIsDisplayed()
    }

    @Test
    fun cincoMesesAnteriores_mostraDoisEAtalhoMaisTres() {
        setHome((5..9).map { entry("e$it", UtilityType.ENERGY, it, 2026) })
        rule.onNodeWithTag(HomeTags.LIST).performScrollToNode(hasTestTag(HomeTags.HISTORY_LINK))
        rule.onNodeWithText("Ver historico completo").assertIsDisplayed()
        rule.onNodeWithText("+3 meses").assertIsDisplayed()
        rule.onNodeWithTag(MonthCardTags.card(9, 2026)).assertExists()
        rule.onNodeWithTag(MonthCardTags.card(8, 2026)).assertExists()
        rule.onNodeWithTag(MonthCardTags.card(7, 2026)).assertDoesNotExist()

        rule.onNodeWithTag(HomeTags.HISTORY_LINK).performClick()
        assertEquals(1, historyOpened)
    }

    @Test
    fun outroMes_destacaOMesELancadoComNome() {
        setHome(
            listOf(
                entry("w", UtilityType.WATER, 0, 2025),
                entry("e1", UtilityType.ENERGY, 10, 2026),
            ),
        )
        rule.runOnUiThread { viewModel.onMonthChange(0, 2025) }
        rule.onNodeWithText("Já lançado (Janeiro 2025)").assertIsDisplayed()
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.WATER)).assertIsNotEnabled()
        scrollListTo("Mês do lançamento (Janeiro 2025)")
        rule.onNodeWithTag(HomeTags.SELECTED_HINT).assertIsDisplayed()
        rule.onNodeWithTag(MonthCardTags.card(0, 2025)).assertExists()
    }

    @Test
    fun escolherTipo_abreFormularioEVoltarDoSistemaFecha() {
        setHome()
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.WATER)).performClick()
        rule.onNodeWithText("Lançando Água").assertIsDisplayed()
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.WATER)).assertDoesNotExist()

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.WATER)).assertIsDisplayed()
        rule.onNodeWithText("Lançando Água").assertDoesNotExist()
    }

    @Test
    fun chevronDoCartao_fechaFormulario() {
        setHome()
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.ENERGY)).performClick()
        rule.onNodeWithTag(EntryFormTags.BACK).performClick()
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.ENERGY)).assertIsDisplayed()
    }

    @Test
    fun salvar_fechaFormularioEMarcaTipoComoLancado() {
        setHome()
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.ENERGY)).performClick()
        type(EntryFormTags.TOTAL_CONSUMPTION, "120")
        type(EntryFormTags.TOTAL_AMOUNT, "20000")
        type(EntryFormTags.FIXED_FEE, "2000")
        type(EntryFormTags.PREVIOUS_READING, "0")
        type(EntryFormTags.CURRENT_READING, "42")
        rule.onNodeWithTag(EntryFormTags.SAVE).performScrollTo().performClick()

        rule.waitUntil(5_000) { entries.state.value.isNotEmpty() }
        rule.onNodeWithTag(HomeTags.LIST).performScrollToNode(hasTestTag(utilityTypeCardTag(UtilityType.ENERGY)))
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.ENERGY)).assertIsNotEnabled()
        rule.onNodeWithText("Já lançado").assertIsDisplayed()
        assertEquals(UtilityType.ENERGY, entries.state.value.single().type)
        assertEquals(Period(11, 2026), entries.state.value.single().let { Period(it.month, it.year) })
    }

    @Test
    fun toqueEToqueLongoNumMes() {
        setHome(listOf(entry("e", UtilityType.ENERGY, 10, 2026), entry("w", UtilityType.WATER, 10, 2026)))
        rule.onNodeWithTag(HomeTags.LIST).performScrollToNode(hasTestTag(MonthCardTags.card(10, 2026)))
        rule.onNodeWithTag(MonthCardTags.card(10, 2026)).performClick()
        assertEquals(listOf(10 to 2026), opened)

        rule.onNodeWithTag(MonthCardTags.card(10, 2026)).performTouchInput { longClick() }
        rule.onNodeWithText("Compartilhar").performClick()
        assertEquals(listOf(10 to 2026), shared)
    }
}
