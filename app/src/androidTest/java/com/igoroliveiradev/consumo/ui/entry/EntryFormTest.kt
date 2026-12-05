package com.igoroliveiradev.consumo.ui.entry

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.validation.EntryValidator
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EntryFormTest {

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
    }

    @get:Rule
    val rule = createComposeRule()

    private val entries = FakeEntriesRepository()
    private val settings = FakeSettingsRepository()
    private var saved = 0
    private var deleted = 0
    private var back = 0

    private fun setForm(
        type: UtilityType = UtilityType.ENERGY,
        initial: Entry? = null,
    ) {
        rule.setContent {
            ConsumoTheme {
                Box(Modifier.verticalScroll(rememberScrollState())) {
                    EntryForm(
                        initialEntry = initial,
                        type = type,
                        month = 2,
                        year = 2026,
                        onSaved = { saved++ },
                        onBack = { back++ },
                        onDeleted = { deleted++ },
                        factory = EntryFormViewModel.factory(entries, settings, type, 2, 2026, initial),
                    )
                }
            }
        }
    }

    private fun type(tag: String, text: String) {
        rule.onNodeWithTag(tag).performScrollTo().performTextClearance()
        rule.onNodeWithTag(tag).performTextInput(text)
    }

    private fun fillCaseA() {
        type(EntryFormTags.TOTAL_CONSUMPTION, "120")
        type(EntryFormTags.TOTAL_AMOUNT, "20000")
        type(EntryFormTags.FIXED_FEE, "2000")
        type(EntryFormTags.PREVIOUS_READING, "0")
        type(EntryFormTags.CURRENT_READING, "42")
    }

    @Test
    fun caseA_showsLivePreview73And127() {
        setForm()
        rule.onNodeWithText("Lançando Energia").assertIsDisplayed()
        rule.onNodeWithTag(EntryFormTags.PREVIEW).assertDoesNotExist()

        fillCaseA()

        rule.onNodeWithTag(EntryFormTags.TOTAL_AMOUNT).assertTextContains("R$ 200,00")
        rule.onNodeWithTag(EntryFormTags.FIXED_FEE).assertTextContains("R$ 20,00")
        rule.onNodeWithTag(EntryFormTags.PREVIEW).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Kitnet: 35% do consumo total").assertIsDisplayed()
        rule.onNodeWithText("R$ 73,00").assertIsDisplayed()
        rule.onNodeWithText("R$ 127,00").assertIsDisplayed()
        rule.onNodeWithText("Kitnet: 42 kWh (42 − 0)").assertIsDisplayed()
        rule.onNodeWithText("Casa: 78 kWh (120 − 42)").assertIsDisplayed()
        // Erros só aparecem depois de tentar salvar.
        rule.onAllNodesWithTag(EntryFormTags.ERROR).assertCountEquals(0)
    }

    @Test
    fun currentReadingBelowPrevious_showsErrorOnSaveAndDoesNotSave() {
        setForm()
        fillCaseA()
        type(EntryFormTags.PREVIOUS_READING, "500")
        type(EntryFormTags.CURRENT_READING, "480")
        rule.onAllNodesWithTag(EntryFormTags.ERROR).assertCountEquals(0)

        rule.onNodeWithTag(EntryFormTags.SAVE).performScrollTo().performClick()

        rule.onNodeWithText(EntryValidator.MSG_READING_ORDER).performScrollTo().assertIsDisplayed()
        rule.runOnIdle {
            assertEquals(0, saved)
            assertTrue(entries.state.value.isEmpty())
        }
    }

    @Test
    fun save_validCaseA_callsOnSavedAndStoresLastFee() {
        setForm()
        fillCaseA()
        rule.onNodeWithTag(EntryFormTags.SAVE).performScrollTo().performClick()
        rule.waitUntil(5_000) { saved == 1 }
        rule.runOnIdle {
            assertEquals(1, entries.state.value.size)
            assertEquals(20.0, settings.fees.value[UtilityType.ENERGY]!!, 0.0)
        }
    }

    @Test
    fun save_duplicateFromRepository_showsDuplicateMessage() {
        entries.failNextWithDuplicate = true
        setForm()
        fillCaseA()
        rule.onNodeWithTag(EntryFormTags.SAVE).performScrollTo().performClick()
        rule.onNodeWithText(EntryValidator.MSG_DUPLICATE).performScrollTo().assertIsDisplayed()
        rule.runOnIdle { assertEquals(0, saved) }
    }

    @Test
    fun editing_prefillsValues_deletesAndGoesBack() {
        val existing = entry("w", UtilityType.WATER, 2, 2026, previous = 300.0, current = 310.0, total = 25.0, amount = 90.0, fee = 10.0)
        entries.state.value = listOf(existing)
        setForm(type = UtilityType.WATER, initial = existing)

        rule.onNodeWithText("Editando Água").assertIsDisplayed()
        rule.onNodeWithTag(EntryFormTags.PREVIOUS_READING).assertTextContains("300")
        rule.onNodeWithTag(EntryFormTags.TOTAL_AMOUNT).assertTextContains("R$ 90,00")

        rule.onNodeWithTag(EntryFormTags.BACK).performClick()
        rule.runOnIdle { assertEquals(1, back) }

        rule.onNodeWithTag(EntryFormTags.DELETE).performScrollTo().performClick()
        rule.waitUntil(5_000) { deleted == 1 }
        rule.runOnIdle { assertTrue(entries.state.value.isEmpty()) }
    }

    /** A factory padrão acha o `AppContainer` pelo `APPLICATION_KEY` (só renderiza; não grava nada). */
    @Test
    fun defaultFactory_resolvesAppContainer() {
        rule.setContent {
            ConsumoTheme {
                EntryForm(
                    initialEntry = null,
                    type = UtilityType.WATER,
                    month = 2,
                    year = 2026,
                    onSaved = {},
                    onBack = {},
                )
            }
        }
        rule.onNodeWithText("Lançando Água").assertIsDisplayed()
        rule.onNodeWithText("Consumo total (m³)").assertIsDisplayed()
    }

    @Test
    fun newEntry_hasNoDeleteButton() {
        setForm()
        rule.onNodeWithTag(EntryFormTags.DELETE).assertDoesNotExist()
    }
}
