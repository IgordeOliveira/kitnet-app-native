package com.igoroliveiradev.consumo.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaseComponentsTest {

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

    @Test
    fun monthPicker_choosingMar2025_callsBackWith2And2025() {
        var picked: Pair<Int, Int>? = null
        rule.setContent {
            ConsumoTheme {
                MonthPicker(month = 0, year = 2026, onChange = { m, y -> picked = m to y }, maxYear = 2026)
            }
        }
        rule.onNodeWithText("Janeiro 2026").assertIsDisplayed()
        rule.onNodeWithTag(MonthPickerTags.CHIP).performClick()
        rule.onNodeWithTag(MonthPickerTags.YEAR).assertTextEquals("2026")
        rule.onNodeWithTag(MonthPickerTags.PREV_YEAR).performClick()
        rule.onNodeWithTag(MonthPickerTags.YEAR).assertTextEquals("2025")
        rule.onNodeWithText("Mar").performClick()

        assertEquals(2 to 2025, picked)
        rule.onNodeWithTag(MonthPickerTags.YEAR).assertDoesNotExist()
    }

    @Test
    fun monthPicker_nextYearIsCappedAtMaxYear() {
        rule.setContent {
            ConsumoTheme { MonthPicker(month = 4, year = 2026, onChange = { _, _ -> }, maxYear = 2026) }
        }
        rule.onNodeWithTag(MonthPickerTags.CHIP).performClick()
        rule.onNodeWithTag(MonthPickerTags.NEXT_YEAR).performClick()
        rule.onNodeWithTag(MonthPickerTags.YEAR).assertTextEquals("2026")
    }

    @Test
    fun ratioBarAndSplitCard_caseA() {
        rule.setContent {
            ConsumoTheme {
                androidx.compose.foundation.layout.Column {
                    RatioBar(ratio = 0.35)
                    SplitPreviewCard(kitnetAmount = 73.0, mainHouseAmount = 127.0)
                }
            }
        }
        rule.onNodeWithText("Kitnet: 35% do consumo total").assertIsDisplayed()
        rule.onNodeWithText("KITNET").assertIsDisplayed()
        rule.onNodeWithText("CASA").assertIsDisplayed()
        rule.onNodeWithText("R$ 73,00").assertIsDisplayed()
        rule.onNodeWithText("R$ 127,00").assertIsDisplayed()
    }
}
