package com.igoroliveiradev.consumo.ui.editmonth

import android.app.KeyguardManager
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.ui.entry.EntryFormTags
import com.igoroliveiradev.consumo.ui.entry.EntryFormViewModel
import com.igoroliveiradev.consumo.ui.entry.FakeEntriesRepository
import com.igoroliveiradev.consumo.ui.entry.FakeSettingsRepository
import com.igoroliveiradev.consumo.ui.entry.entry
import com.igoroliveiradev.consumo.ui.home.utilityTypeCardTag
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditMonthScreenTest {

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
    }

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val settings = FakeSettingsRepository()
    private lateinit var entries: FakeEntriesRepository
    private var back = 0

    private val energyMar = entry("e-mar", UtilityType.ENERGY, 2, 2026)
    private val waterMar = entry("w-mar", UtilityType.WATER, 2, 2026)

    private fun setScreen(initial: List<Entry>, month: Int = 2, year: Int = 2026) {
        entries = FakeEntriesRepository(initial)
        lateinit var vm: EditMonthViewModel
        rule.runOnUiThread { vm = EditMonthViewModel(entries, month, year) }
        rule.setContent {
            ConsumoTheme {
                EditMonthScreen(
                    viewModel = vm,
                    onBack = { back++ },
                    entryFormFactory = { t, m, y, e -> EntryFormViewModel.factory(entries, settings, t, m, y, e) },
                )
            }
        }
    }

    private fun badgeOn(type: UtilityType) =
        rule.onNode(
            hasText(EDIT_MONTH_LAUNCHED_BADGE) and hasAnyAncestor(hasTestTag(utilityTypeCardTag(type))),
            useUnmergedTree = true,
        )

    @Test
    fun mostraTituloCabecalhoECartoesComSelo() {
        setScreen(listOf(energyMar))
        rule.onAllNodesWithText("Março 2026").assertCountEquals(2) // top bar + cabeçalho
        rule.onNodeWithText(EDIT_MONTH_SECTION_LABEL).assertIsDisplayed()
        badgeOn(UtilityType.ENERGY).assertIsDisplayed()
        badgeOn(UtilityType.WATER).assertDoesNotExist()

        rule.onNodeWithTag(EditMonthTags.TOP_BAR_BACK).performClick()
        assertEquals(1, back)
    }

    @Test
    fun completarMesPelaEdicao_abreFormularioNovoDeAgua() {
        setScreen(listOf(energyMar))
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.WATER)).performClick()
        rule.onNodeWithText("Editando Água").assertIsDisplayed()
        rule.onNodeWithTag(EntryFormTags.DELETE).assertDoesNotExist()
        rule.onNodeWithTag(EntryFormTags.TOTAL_CONSUMPTION).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun excluir_removeLancamentoEVoltaAosCartoes() {
        setScreen(listOf(energyMar, waterMar))
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.WATER)).performClick()
        rule.onNodeWithTag(EntryFormTags.DELETE).performScrollTo().performClick()

        rule.waitUntil(5_000) { entries.state.value.none { it.type == UtilityType.WATER } }
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.WATER)).assertIsDisplayed()
        badgeOn(UtilityType.WATER).assertDoesNotExist()
        badgeOn(UtilityType.ENERGY).assertIsDisplayed()
        assertNull(entries.state.value.firstOrNull { it.type == UtilityType.WATER })
    }

    @Test
    fun voltarDoSistema_fechaFormularioAntesDeSair() {
        setScreen(listOf(energyMar))
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.ENERGY)).performClick()
        rule.onNodeWithText("Editando Energia").assertIsDisplayed()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithTag(utilityTypeCardTag(UtilityType.ENERGY)).assertIsDisplayed()
        assertEquals(0, back)
    }

    @Test
    fun periodoInvalido() {
        setScreen(emptyList(), month = 12)
        rule.onNodeWithText(EDIT_MONTH_INVALID).assertIsDisplayed()
        rule.onNodeWithText(EDIT_MONTH_FALLBACK_TITLE).assertIsDisplayed()
    }
}
