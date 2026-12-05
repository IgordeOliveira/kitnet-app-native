package com.igoroliveiradev.consumo.debug

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.igoroliveiradev.consumo.ConsumoApplication
import com.igoroliveiradev.consumo.data.DuplicateEntryException
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Seed de dados de exemplo, **só no build debug** (tarefa 9.1; inspirado em
 * `kitnetapp/scripts/seed-months.mjs`). Este arquivo e o receiver no manifest ficam em
 * `app/src/debug`, então não entram no APK release.
 *
 * Insere lançamentos de energia e água para os últimos meses (padrão: 10), terminando no mês
 * anterior ao atual. O 2º mês mais recente fica sem água e o 5º fica sem energia, para testar
 * os status de mês incompleto. Meses que já têm o lançamento do tipo são ignorados (não duplica),
 * então o comando pode ser repetido. Também salva a última taxa de cada tipo inserido, para o
 * pré-preenchimento do formulário.
 *
 * Comando (com o app debug instalado):
 * ```
 * adb shell am broadcast -f 32 -a com.igoroliveiradev.consumo.debug.SEED \
 *     -n com.igoroliveiradev.consumo/.debug.DebugSeedReceiver [--ei months 10]
 * ```
 * - `-f 32` (`FLAG_INCLUDE_STOPPED_PACKAGES`) entrega o broadcast mesmo se o app nunca foi aberto.
 * - `--ei months N` (1..60) muda a quantidade de meses.
 *
 * O resultado aparece na saída do `am broadcast` (`result=-1, data="..."`) e no logcat com a
 * tag `DebugSeed`. O receiver exige a permissão `DUMP`, que só o shell e o sistema têm.
 */
class DebugSeedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val months = intent.getIntExtra(EXTRA_MONTHS, DebugSeedPlan.DEFAULT_MONTHS)
        val container = (context.applicationContext as ConsumoApplication).container
        val pending = goAsync()

        scope.launch {
            try {
                val entries = container.entriesRepository
                val settings = container.settingsRepository
                val plan = DebugSeedPlan.build(months)
                var inserted = 0
                var skipped = 0
                val insertedTypes = mutableSetOf<UtilityType>()

                for (seed in plan) {
                    if (entries.getByPeriod(seed.type, seed.month, seed.year) != null) {
                        skipped++
                        continue
                    }
                    try {
                        entries.add(seed.toEntry(entries.newId()))
                        inserted++
                        insertedTypes += seed.type
                        Log.d(TAG, "inserido ${seed.type.storageKey} ${seed.month + 1}/${seed.year}")
                    } catch (_: DuplicateEntryException) {
                        skipped++
                    }
                }
                // Como o original: última taxa = a do mês mais recente do plano (ordenado do
                // mais antigo ao mais recente), só para os tipos que tiveram inserção.
                for (type in insertedTypes) {
                    plan.lastOrNull { it.type == type }?.let { settings.saveLastFee(type, it.fixedFee) }
                }

                val oldest = plan.first()
                val newest = plan.last()
                val message = "seed: $inserted inserido(s), $skipped já existente(s), período " +
                    "${oldest.month + 1}/${oldest.year} → ${newest.month + 1}/${newest.year}"
                Log.i(TAG, message)
                pending.setResult(Activity.RESULT_OK, message, null)
            } catch (e: Exception) {
                Log.e(TAG, "falha no seed", e)
                pending.setResult(Activity.RESULT_CANCELED, "falha no seed: $e", null)
            } finally {
                pending.finish()
            }
        }
    }

    private fun SeedEntry.toEntry(id: String) = Entry(
        id = id,
        type = type,
        month = month,
        year = year,
        totalConsumption = totalConsumption,
        kitnetConsumption = kitnetConsumption,
        kitnetPreviousReading = kitnetPreviousReading,
        kitnetCurrentReading = kitnetCurrentReading,
        totalAmount = totalAmount,
        fixedFee = fixedFee,
        createdAt = createdAt,
    )

    companion object {
        const val ACTION_SEED = "com.igoroliveiradev.consumo.debug.SEED"
        const val EXTRA_MONTHS = "months"
        private const val TAG = "DebugSeed"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
