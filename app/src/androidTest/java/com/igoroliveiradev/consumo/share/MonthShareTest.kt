package com.igoroliveiradev.consumo.share

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.igoroliveiradev.consumo.MainActivity
import com.igoroliveiradev.consumo.domain.summary.MonthSummaryBuilder
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Tarefa 9.5: FileProvider, intent de compartilhamento e abertura do chooser. */
@RunWith(AndroidJUnit4::class)
class MonthShareTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun incompleteMonthFailsWithTheUnavailableMessage() = runBlocking {
        val repository = InMemoryEntriesRepository(ShareTestData.energy)

        val outcome = MonthShare.share(
            context, ShareTestData.MONTH, ShareTestData.YEAR, repository, ShareTestData.ISSUED_ON,
        )

        assertEquals(ShareOutcome.Failed(MonthSummaryBuilder.UNAVAILABLE_MESSAGE), outcome)
        assertEquals(ShareOutcome.Failed("Não foi possível gerar o resumo deste mês."), outcome)
    }

    @Test
    fun chooserSendsThePdfThroughTheFileProvider() {
        val summary = ShareTestData.summary()
        val file = ShareLauncher.writePdf(context, summary)

        val chooser = ShareLauncher.chooserIntent(context, file, summary.shareTitle)

        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        assertEquals("Compartilhar Junho 2026", chooser.getStringExtra(Intent.EXTRA_TITLE))
        // O contexto da Application não é uma Activity: o chooser abre numa nova task.
        assertTrue(chooser.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)

        @Suppress("DEPRECATION")
        val send = requireNotNull(chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT))
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("application/pdf", send.type)
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)

        @Suppress("DEPRECATION")
        val uri = requireNotNull(send.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        assertEquals("content", uri.scheme)
        assertEquals("com.igoroliveiradev.consumo.fileprovider", uri.authority)
        assertEquals("resumo-2026-06.pdf", uri.lastPathSegment)
        assertEquals("application/pdf", context.contentResolver.getType(uri))
        val header = context.contentResolver.openInputStream(uri)!!.use { it.readBytes().copyOf(4) }
        assertEquals("%PDF", String(header))
    }

    /**
     * Abre o chooser a partir da `MainActivity`: a chamada passa por `startActivity` com
     * `ACTION_CHOOSER` e a Activity é pausada quando o chooser do sistema entra por cima.
     * O chooser fica aberto ao fim do teste, para conferência no emulador.
     */
    @Test
    fun shareWritesThePdfAndOpensTheChooser() {
        File(context.cacheDir, ShareLauncher.SHARED_DIR).deleteRecursively()
        val repository = InMemoryEntriesRepository(ShareTestData.energy, ShareTestData.water)
        val monitor = instrumentation.addMonitor(IntentFilter(Intent.ACTION_CHOOSER), null, false)
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                lateinit var activity: Activity
                scenario.onActivity { activity = it }

                val outcome = runBlocking {
                    MonthShare.share(
                        activity, ShareTestData.MONTH, ShareTestData.YEAR, repository, ShareTestData.ISSUED_ON,
                    )
                }

                assertEquals(ShareOutcome.Shared, outcome)
                val file = File(File(context.cacheDir, "shared"), "resumo-2026-06.pdf")
                assertTrue("PDF gravado em cacheDir/shared", file.isFile && file.length() > 0)
                assertEquals("startActivity(ACTION_CHOOSER) uma vez", 1, monitor.hits)
                assertTrue("a MainActivity deve pausar sob o chooser", waitUntilPaused(activity))
            }
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }

    private fun waitUntilPaused(activity: Activity, timeoutMs: Long = 10_000): Boolean {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < deadline) {
            var stage: Stage? = null
            instrumentation.runOnMainSync {
                stage = ActivityLifecycleMonitorRegistry.getInstance().getLifecycleStageOf(activity)
            }
            if (stage == Stage.PAUSED || stage == Stage.STOPPED) return true
            SystemClock.sleep(200)
        }
        return false
    }
}
