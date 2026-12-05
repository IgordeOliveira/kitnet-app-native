package com.igoroliveiradev.consumo.ui.components

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.igoroliveiradev.consumo.domain.history.MonthGroup
import com.igoroliveiradev.consumo.domain.history.toOverview
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme
import org.junit.Assert.assertEquals
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MonthCardTest {

    companion object {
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

    private fun entry(type: UtilityType, kitnet: Double, amount: Double) = Entry(
        id = type.storageKey,
        type = type,
        month = 2,
        year = 2026,
        totalConsumption = if (type == UtilityType.ENERGY) 120.0 else 100.0,
        kitnetConsumption = kitnet,
        kitnetPreviousReading = 0.0,
        kitnetCurrentReading = kitnet,
        totalAmount = amount,
        fixedFee = 20.0,
        createdAt = "2026-03-01T00:00:00Z",
    )

    /** Energia 73/127 e água 40/60 → totais 113/187 (cenário "Totais combinados"). */
    private val energy = entry(UtilityType.ENERGY, 42.0, 200.0)
    private val water = entry(UtilityType.WATER, 37.5, 100.0)

    @Test
    fun completeMonth_showsAmountsAndTotals() {
        rule.setContent {
            ConsumoTheme {
                MonthCard(MonthGroup(2, 2026, energy, water).toOverview(), { _, _ -> }, { _, _ -> })
            }
        }
        rule.onNodeWithText("MARÇO").assertIsDisplayed()
        rule.onNodeWithText("2026").assertIsDisplayed()
        rule.onNodeWithText("Completo").assertIsDisplayed()
        rule.onNodeWithText("R$ 113,00").assertIsDisplayed()
        rule.onNodeWithText("R$ 187,00").assertIsDisplayed()
        rule.onNodeWithText("R$ 73,00").assertIsDisplayed()
        rule.onNodeWithText("R$ 60,00").assertIsDisplayed()
        rule.onAllNodesWithText("Lancado", useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun incompleteMonth_showsMissingBillWithoutValue() {
        var clicked: Pair<Int, Int>? = null
        var longClicked: Pair<Int, Int>? = null
        rule.setContent {
            ConsumoTheme {
                MonthCard(
                    MonthGroup(2, 2026, energyEntry = energy).toOverview(),
                    onClick = { m, y -> clicked = m to y },
                    onLongClick = { m, y -> longClicked = m to y },
                )
            }
        }
        rule.onNodeWithText("Falta agua").assertIsDisplayed()
        rule.onNodeWithText("Sem registro").assertIsDisplayed()
        // Total só da energia; água sem valor ("-" em Kitnet e Casa).
        rule.onAllNodesWithText("R$ 73,00", useUnmergedTree = true).assertCountEquals(2)
        rule.onAllNodesWithText("-", useUnmergedTree = true).assertCountEquals(2)

        rule.onNodeWithTag(MonthCardTags.card(2, 2026)).performClick()
        assertEquals(2 to 2026, clicked)
        rule.onNodeWithTag(MonthCardTags.card(2, 2026)).performTouchInput { longClick() }
        assertEquals(2 to 2026, longClicked)
    }

    @Test
    fun actionsDialog_incompleteHidesShare() {
        rule.setContent {
            ConsumoTheme {
                MonthActionsDialog(2, 2026, canShare = false, onEdit = {}, onShare = {}, onDismiss = {})
            }
        }
        rule.onNodeWithText("Março 2026").assertIsDisplayed()
        rule.onNodeWithText(MONTH_ACTIONS_INCOMPLETE_MESSAGE).assertIsDisplayed()
        rule.onNodeWithText("Editar").assertIsDisplayed()
        rule.onNodeWithText("Cancelar").assertIsDisplayed()
        rule.onNodeWithText("Compartilhar").assertDoesNotExist()
    }
}
