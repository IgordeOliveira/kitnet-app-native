package com.igoroliveiradev.consumo.ui.navigation

import com.igoroliveiradev.consumo.share.ShareOutcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppRoutesAndShareTest {

    @Test
    fun `rota de editar mes usa ano e mes 0 a 11`() {
        assertEquals("editMonth/2026/2", AppRoutes.editMonth(month = 2, year = 2026))
        assertEquals("editMonth/{year}/{month}", AppRoutes.EDIT_MONTH)
    }

    @Test
    fun `falha vira mensagem do dialogo`() = runTest(UnconfinedTestDispatcher()) {
        val calls = mutableListOf<Pair<Int, Int>>()
        val controller = MonthShareController(this) { m, y -> calls += m to y; ShareOutcome.Failed("Sem PDF") }
        controller.share(2, 2026)
        assertEquals(listOf(2 to 2026), calls)
        assertEquals("Sem PDF", controller.errorMessage)
        controller.dismissError()
        assertNull(controller.errorMessage)
    }

    @Test
    fun `sucesso nao abre dialogo`() = runTest(UnconfinedTestDispatcher()) {
        val controller = MonthShareController(this) { _, _ -> ShareOutcome.Shared }
        controller.share(2, 2026)
        assertNull(controller.errorMessage)
        assertFalse(controller.isSharing)
    }

    @Test
    fun `excecao sem mensagem usa o texto generico`() = runTest(UnconfinedTestDispatcher()) {
        val controller = MonthShareController(this) { _, _ -> throw IllegalStateException() }
        controller.share(2, 2026)
        assertEquals(SHARE_GENERIC_ERROR, controller.errorMessage)
    }

    @Test
    fun `toque repetido durante o compartilhamento e ignorado`() = runTest(UnconfinedTestDispatcher()) {
        val gate = CompletableDeferred<ShareOutcome>()
        var calls = 0
        val controller = MonthShareController(this) { _, _ -> calls++; gate.await() }
        controller.share(2, 2026)
        controller.share(2, 2026)
        assertTrue(controller.isSharing)
        gate.complete(ShareOutcome.Shared)
        assertEquals(1, calls)
        assertFalse(controller.isSharing)
    }
}
