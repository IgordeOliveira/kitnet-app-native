package com.igoroliveiradev.consumo.ui.navigation

import android.app.KeyguardManager
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.period.Period
import com.igoroliveiradev.consumo.share.ShareOutcome
import com.igoroliveiradev.consumo.ui.components.MonthCardTags
import com.igoroliveiradev.consumo.ui.editmonth.EDIT_MONTH_SECTION_LABEL
import com.igoroliveiradev.consumo.ui.editmonth.EditMonthTags
import com.igoroliveiradev.consumo.ui.entry.FakeEntriesRepository
import com.igoroliveiradev.consumo.ui.entry.FakeSettingsRepository
import com.igoroliveiradev.consumo.ui.entry.entry
import com.igoroliveiradev.consumo.ui.history.HistoryTags
import com.igoroliveiradev.consumo.ui.home.HomeTags
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppNavHostTest {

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

        private val TODAY = Period(11, 2026)
    }

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val shared = mutableListOf<Pair<Int, Int>>()

    @Before
    fun setUp() {
        // Mês atual + 5 anteriores completos: a Início mostra 2 e o atalho "+3 meses".
        val months = (6..11).flatMap { m ->
            listOf(entry("e$m", UtilityType.ENERGY, m, 2026), entry("w$m", UtilityType.WATER, m, 2026))
        }
        val deps = AppDependencies(
            entriesRepository = FakeEntriesRepository(months),
            settingsRepository = FakeSettingsRepository(),
            today = { TODAY },
            shareMonth = { _, m, y ->
                shared += m to y
                ShareOutcome.Failed("PDF indisponível no teste.")
            },
        )
        rule.setContent { ConsumoTheme { AppNavHost(dependencies = deps) } }
    }

    private fun back() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun inicioParaEditarMesEVolta() {
        rule.onNodeWithTag(HomeTags.LIST).performScrollToNode(hasTestTag(MonthCardTags.card(10, 2026)))
        rule.onNodeWithTag(MonthCardTags.card(10, 2026)).performClick()
        rule.onNodeWithText(EDIT_MONTH_SECTION_LABEL).assertIsDisplayed()
        rule.onNodeWithTag(EditMonthTags.PERIOD).assertIsDisplayed().assertTextEquals("Novembro 2026")

        rule.onNodeWithTag(EditMonthTags.TOP_BAR_BACK).performClick()
        rule.onNodeWithTag(HomeTags.LIST).assertIsDisplayed()
        rule.onNodeWithText(EDIT_MONTH_SECTION_LABEL).assertDoesNotExist()
    }

    @Test
    fun inicioParaHistoricoParaEditarMesEVoltaAteInicio() {
        rule.onNodeWithTag(HomeTags.LIST).performScrollToNode(hasTestTag(HomeTags.HISTORY_LINK))
        rule.onNodeWithText("+3 meses").assertIsDisplayed()
        rule.onNodeWithTag(HomeTags.HISTORY_LINK).performClick()
        rule.onNodeWithTag(HistoryTags.LIST).assertIsDisplayed()
        rule.onNodeWithText("MESES ANTERIORES (5)").assertIsDisplayed()

        rule.onNodeWithTag(MonthCardTags.card(11, 2026)).performClick()
        rule.onNodeWithText(EDIT_MONTH_SECTION_LABEL).assertIsDisplayed()

        back()
        rule.onNodeWithTag(HistoryTags.LIST).assertIsDisplayed()
        back()
        rule.onNodeWithTag(HomeTags.LIST).assertIsDisplayed()
    }

    @Test
    fun compartilharComFalhaMostraDialogo() {
        rule.onNodeWithTag(HomeTags.LIST).performScrollToNode(hasTestTag(MonthCardTags.card(11, 2026)))
        rule.onNodeWithTag(MonthCardTags.card(11, 2026)).performTouchInput { longClick() }
        rule.onNodeWithText("Compartilhar").performClick()
        rule.onNodeWithText("PDF indisponível no teste.").assertIsDisplayed()
        rule.onNodeWithText(SHARE_DIALOG_TITLE).assertIsDisplayed()
        assertEquals(listOf(11 to 2026), shared)

        rule.onNodeWithText("OK").performClick()
        rule.onNodeWithText("PDF indisponível no teste.").assertDoesNotExist()
    }
}
