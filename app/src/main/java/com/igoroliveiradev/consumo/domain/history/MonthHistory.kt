package com.igoroliveiradev.consumo.domain.history

import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.SplitInput
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.split.Money
import com.igoroliveiradev.consumo.domain.split.SplitCalculator

/**
 * Agrupamento, status e totais por mês (spec `monthly-history`).
 * Porta de `groupEntriesByMonth` (`app/(tabs)/history.tsx`) e dos helpers de `MonthGroup.tsx`.
 */

/** Lançamentos de um mês/ano: no máximo uma energia e uma água. `month` é 0..11. */
data class MonthGroup(
    val month: Int,
    val year: Int,
    val energyEntry: Entry? = null,
    val waterEntry: Entry? = null,
) {
    /** Chave estável `AAAA-MM` (mês 0..11 com dois dígitos), como no original. */
    val key: String get() = monthKey(month, year)

    fun isPeriod(month: Int, year: Int): Boolean = this.month == month && this.year == year
}

fun monthKey(month: Int, year: Int): String = "$year-${month.toString().padStart(2, '0')}"

/** Agrupa por mês/ano e ordena do mais recente para o mais antigo. */
fun groupEntriesByMonth(entries: List<Entry>): List<MonthGroup> {
    val map = LinkedHashMap<String, MonthGroup>()
    for (entry in entries) {
        val key = monthKey(entry.month, entry.year)
        val current = map[key] ?: MonthGroup(entry.month, entry.year)
        map[key] = when (entry.type) {
            UtilityType.ENERGY -> current.copy(energyEntry = entry)
            UtilityType.WATER -> current.copy(waterEntry = entry)
        }
    }
    return map.values.sortedWith(
        compareByDescending<MonthGroup> { it.year }.thenByDescending { it.month },
    )
}

/** Status de completude, com os textos do original (sem acento). */
enum class MonthStatus(val label: String, val complete: Boolean) {
    COMPLETE("Completo", true),
    MISSING_WATER("Falta agua", false),
    MISSING_ENERGY("Falta energia", false),
    EMPTY("Sem lancamentos", false),
}

fun monthStatus(energyEntry: Entry?, waterEntry: Entry?): MonthStatus = when {
    energyEntry != null && waterEntry != null -> MonthStatus.COMPLETE
    energyEntry != null -> MonthStatus.MISSING_WATER
    waterEntry != null -> MonthStatus.MISSING_ENERGY
    else -> MonthStatus.EMPTY
}

/** Valores a cobrar da kitnet e da casa. */
data class UtilityAmounts(val kitnet: Double, val house: Double)

/** Rateio de um lançamento; nulo se não há lançamento ou se o rateio é indisponível. */
fun utilityAmounts(entry: Entry?): UtilityAmounts? {
    if (entry == null) return null
    val split = SplitCalculator.calculate(
        SplitInput(
            totalConsumption = entry.totalConsumption,
            kitnetConsumption = entry.kitnetConsumption,
            totalAmount = entry.totalAmount,
            fixedFee = entry.fixedFee,
        ),
    ) ?: return null
    return UtilityAmounts(kitnet = split.kitnetAmount, house = split.mainHouseAmount)
}

/**
 * Totais do mês: soma (em centavos) só das contas com rateio disponível.
 * Nulo quando nenhuma conta tem valor.
 */
fun combinedAmounts(energyEntry: Entry?, waterEntry: Entry?): UtilityAmounts? {
    val amounts = listOfNotNull(utilityAmounts(energyEntry), utilityAmounts(waterEntry))
    if (amounts.isEmpty()) return null
    return UtilityAmounts(
        kitnet = Money.toDecimal(amounts.sumOf { Money.fromDecimal(it.kitnet) }),
        house = Money.toDecimal(amounts.sumOf { Money.fromDecimal(it.house) }),
    )
}

/**
 * O resumo pode ser compartilhado se o mês tem energia e água e as duas têm rateio válido
 * (equivale a `canShareMonth` / `buildMonthSummary != null` do original).
 */
fun canShareMonth(energyEntry: Entry?, waterEntry: Entry?): Boolean =
    energyEntry != null && waterEntry != null &&
        utilityAmounts(energyEntry) != null && utilityAmounts(waterEntry) != null

/** Dados prontos para exibir um mês num cartão. */
data class MonthOverview(
    val month: Int,
    val year: Int,
    val status: MonthStatus,
    val hasEnergy: Boolean,
    val hasWater: Boolean,
    /** Nulo se não lançada ou rateio indisponível (exibe "-"). */
    val energy: UtilityAmounts?,
    val water: UtilityAmounts?,
    /** Nulo se nenhuma conta tem valor (exibe "-"). */
    val total: UtilityAmounts?,
    val canShare: Boolean,
) {
    fun hasEntry(type: UtilityType): Boolean = when (type) {
        UtilityType.ENERGY -> hasEnergy
        UtilityType.WATER -> hasWater
    }

    fun amounts(type: UtilityType): UtilityAmounts? = when (type) {
        UtilityType.ENERGY -> energy
        UtilityType.WATER -> water
    }
}

fun MonthGroup.toOverview(): MonthOverview = MonthOverview(
    month = month,
    year = year,
    status = monthStatus(energyEntry, waterEntry),
    hasEnergy = energyEntry != null,
    hasWater = waterEntry != null,
    energy = utilityAmounts(energyEntry),
    water = utilityAmounts(waterEntry),
    total = combinedAmounts(energyEntry, waterEntry),
    canShare = canShareMonth(energyEntry, waterEntry),
)

/** Mês sem lançamentos (para o banner do mês atual). */
fun emptyMonthOverview(month: Int, year: Int): MonthOverview = MonthGroup(month, year).toOverview()
