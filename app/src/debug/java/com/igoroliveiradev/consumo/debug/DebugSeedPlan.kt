package com.igoroliveiradev.consumo.debug

import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.period.Period
import com.igoroliveiradev.consumo.domain.period.getPreviousPeriod
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/** Um lançamento de exemplo do seed (sem id: o id vem de `EntriesRepository.newId()`). */
internal data class SeedEntry(
    val type: UtilityType,
    val month: Int,
    val year: Int,
    val totalConsumption: Double,
    val kitnetConsumption: Double,
    val kitnetPreviousReading: Double,
    val kitnetCurrentReading: Double,
    val totalAmount: Double,
    val fixedFee: Double,
    val createdAt: String,
)

/**
 * Plano de dados de exemplo, inspirado em `kitnetapp/scripts/seed-months.mjs`: valores
 * determinísticos por tipo/mês (mesmo hash `seededUnit` e mesmas faixas do original), com duas
 * diferenças:
 * - a leitura anterior da kitnet de cada mês é a leitura atual do mês anterior, para o
 *   pré-preenchimento do formulário fazer sentido (as faixas das leituras são maiores que as do
 *   original para a cadeia de até [MAX_MONTHS] meses não ficar negativa);
 * - alguns meses ficam incompletos de propósito ([MISSING_WATER_INDEX], [MISSING_ENERGY_INDEX]),
 *   para exercitar os status "falta água" e "falta energia".
 */
internal object DebugSeedPlan {

    const val DEFAULT_MONTHS = 10
    const val MAX_MONTHS = 60

    /** Índice a partir do mês mais recente (0 = mês anterior ao atual) que fica só com energia. */
    const val MISSING_WATER_INDEX = 1

    /** Índice que fica só com água. */
    const val MISSING_ENERGY_INDEX = 4

    private val ISO_UTC: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

    /**
     * Lançamentos de [months] meses, terminando no mês anterior a [today] (o mês atual fica livre
     * para testar um lançamento novo, como no original). Ordem: do mais antigo ao mais recente.
     */
    fun build(
        months: Int,
        today: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<SeedEntry> {
        val count = months.coerceIn(1, MAX_MONTHS)
        val newest = getPreviousPeriod(today.monthValue - 1, today.year)
        val periods = generateSequence(newest) { getPreviousPeriod(it.month, it.year) }
            .take(count)
            .toList() // do mais recente ao mais antigo

        val result = mutableListOf<SeedEntry>()
        for (type in UtilityType.entries) {
            // A leitura atual do mês mais recente é a âncora; os meses anteriores descontam o
            // consumo. Assim a cadeia de leituras não depende de quantos meses são gerados.
            var currentReading = seededUnit(
                "${type.storageKey}-${newest.year}-${newest.month}-current-reading",
                if (type == UtilityType.ENERGY) 8000.0 else 500.0,
                if (type == UtilityType.ENERGY) 12000.0 else 900.0,
                decimals = 0,
            )
            for ((index, period) in periods.withIndex()) {
                val entry = buildEntry(type, period, currentReading, zone)
                currentReading = entry.kitnetPreviousReading
                val skipped = (type == UtilityType.WATER && index == MISSING_WATER_INDEX) ||
                    (type == UtilityType.ENERGY && index == MISSING_ENERGY_INDEX)
                if (!skipped) result += entry
            }
        }
        return result.sortedWith(compareBy({ it.year }, { it.month }, { it.type.ordinal }))
    }

    private fun buildEntry(type: UtilityType, period: Period, currentReading: Double, zone: ZoneId): SeedEntry {
        val seed = "${type.storageKey}-${period.year}-${period.month}"
        val isEnergy = type == UtilityType.ENERGY

        val totalConsumption = seededUnit("$seed-total", if (isEnergy) 220.0 else 14.0, if (isEnergy) 380.0 else 28.0)
        val kitnetShare = seededUnit("$seed-share", 0.14, 0.26, decimals = 2)
        val kitnetConsumption = roundTo(totalConsumption * kitnetShare, 1)
        val fixedFee = seededUnit("$seed-fee", if (isEnergy) 28.0 else 14.0, if (isEnergy) 38.0 else 22.0, decimals = 2)
        val totalAmount = roundTo(
            fixedFee +
                seededUnit("$seed-amount", if (isEnergy) 140.0 else 70.0, if (isEnergy) 320.0 else 160.0, decimals = 2) +
                totalConsumption * seededUnit("$seed-rate", 0.35, 0.65, decimals = 2),
            2,
        )
        val createdAt = ISO_UTC.format(
            LocalDateTime.of(period.year, period.month + 1, 12, 10, 0).atZone(zone).toInstant(),
        )

        return SeedEntry(
            type = type,
            month = period.month,
            year = period.year,
            totalConsumption = totalConsumption,
            kitnetConsumption = kitnetConsumption,
            kitnetPreviousReading = roundTo(currentReading - kitnetConsumption, 1),
            kitnetCurrentReading = currentReading,
            totalAmount = totalAmount,
            fixedFee = fixedFee,
            createdAt = createdAt,
        )
    }

    /** Porta de `seededUnit`: hash Java-like da string (Int com overflow) → valor em [min, max]. */
    private fun seededUnit(seed: String, min: Double, max: Double, decimals: Int = 1): Double {
        var h = 0
        for (c in seed) h = 31 * h + c.code
        val t = (abs(h.toLong()) % 10_000) / 10_000.0
        return roundTo(min + t * (max - min), decimals)
    }

    /** `Math.round(x × 10^d) / 10^d`, como no original. */
    private fun roundTo(value: Double, decimals: Int): Double {
        var factor = 1.0
        repeat(decimals) { factor *= 10 }
        return Math.round(value * factor) / factor
    }
}
