package com.igoroliveiradev.consumo.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/**
 * Tarefa 9.4: o PDF do resumo é um A4 de uma página e o arquivo se chama `resumo-AAAA-MM.pdf`.
 * Também grava a página renderizada em PNG (`files/pdf-preview/` do armazenamento externo do app)
 * para a comparação visual com `kitnetapp/examples/resumo-exemplo.pdf`.
 */
@RunWith(AndroidJUnit4::class)
class MonthSummaryPdfRendererTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun clearSharedDir() {
        File(context.cacheDir, ShareLauncher.SHARED_DIR).deleteRecursively()
    }

    @Test
    fun writesOneA4PageNamedAfterThePeriod() {
        val file = ShareLauncher.writePdf(context, ShareTestData.summary())

        assertEquals("resumo-2026-06.pdf", file.name)
        assertEquals(File(File(context.cacheDir, "shared"), "resumo-2026-06.pdf"), file)
        assertArrayEquals("%PDF".toByteArray(), file.readBytes().copyOf(4))

        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                assertEquals(1, renderer.pageCount)
                renderer.openPage(0).use { page ->
                    assertEquals(MonthSummaryPdfRenderer.PAGE_WIDTH, page.width)
                    assertEquals(MonthSummaryPdfRenderer.PAGE_HEIGHT, page.height)
                    assertEquals(595, page.width)
                    assertEquals(842, page.height)

                    val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    // Cabeçalho escuro (#1A2B3D) no topo e fundo claro (#F6F9FC) no rodapé.
                    assertEquals(Color.parseColor("#1A2B3D"), bitmap.getPixel(4, 4) or 0xFF000000.toInt())
                    assertEquals(
                        Color.parseColor("#F6F9FC"),
                        bitmap.getPixel(4, bitmap.height - 4) or 0xFF000000.toInt(),
                    )

                    val previewDir = File(context.getExternalFilesDir(null), "pdf-preview").apply { mkdirs() }
                    File(previewDir, "resumo-2026-06.png").outputStream().use {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                }
            }
        }
    }

    @Test
    fun overwritesThePreviousFileOfTheSameMonth() {
        val first = ShareLauncher.writePdf(context, ShareTestData.summary(LocalDate.of(2026, 6, 6)))
        val firstBytes = first.readBytes()
        val second = ShareLauncher.writePdf(context, ShareTestData.summary(LocalDate.of(2026, 12, 25)))

        assertEquals(first, second)
        assertNotEquals("o conteúdo muda com a data de emissão", firstBytes.toList(), second.readBytes().toList())
        val names = second.parentFile!!.list()!!.toList()
        assertEquals(listOf("resumo-2026-06.pdf"), names)
        assertFalse(File(second.parentFile, "resumo-2026-06.pdf.tmp").exists())
        assertTrue(second.length() > 0)
    }
}
