package com.igoroliveiradev.consumo.share

import com.igoroliveiradev.consumo.data.EntriesRepository
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.summary.MonthSummary
import com.igoroliveiradev.consumo.domain.summary.MonthSummaryBuilder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

/** Dados de `kitnetapp/examples/resumo-exemplo.pdf`: Junho 2026, emitido em 06/06/2026. */
internal object ShareTestData {
    const val MONTH = 5
    const val YEAR = 2026
    val ISSUED_ON: LocalDate = LocalDate.of(2026, 6, 6)

    val energy = Entry(
        id = "energy-2026-5",
        type = UtilityType.ENERGY,
        month = MONTH,
        year = YEAR,
        totalConsumption = 420.0,
        kitnetConsumption = 84.0,
        kitnetPreviousReading = 12450.0,
        kitnetCurrentReading = 12534.0,
        totalAmount = 385.40,
        fixedFee = 28.50,
        createdAt = "2026-06-06T12:00:00.000Z",
    )

    val water = Entry(
        id = "water-2026-5",
        type = UtilityType.WATER,
        month = MONTH,
        year = YEAR,
        totalConsumption = 32.0,
        kitnetConsumption = 9.0,
        kitnetPreviousReading = 1180.0,
        kitnetCurrentReading = 1189.0,
        totalAmount = 156.80,
        fixedFee = 18.20,
        createdAt = "2026-06-06T12:00:00.000Z",
    )

    fun summary(issuedOn: LocalDate = ISSUED_ON): MonthSummary =
        requireNotNull(MonthSummaryBuilder.build(MONTH, YEAR, energy, water, issuedOn))
}

/** Repositório em memória só com o que o compartilhamento usa. */
internal class InMemoryEntriesRepository(vararg initial: Entry) : EntriesRepository {
    private val state = MutableStateFlow(initial.toList())

    override val entries: Flow<List<Entry>> = state

    override suspend fun getById(id: String): Entry? = state.value.firstOrNull { it.id == id }

    override suspend fun getByPeriod(type: UtilityType, month: Int, year: Int): Entry? =
        state.value.firstOrNull { it.type == type && it.month == month && it.year == year }

    override suspend fun add(entry: Entry) {
        state.value = state.value + entry
    }

    override suspend fun update(entry: Entry) {
        state.value = state.value.map { if (it.id == entry.id) entry else it }
    }

    override suspend fun remove(id: String) {
        state.value = state.value.filterNot { it.id == id }
    }
}
