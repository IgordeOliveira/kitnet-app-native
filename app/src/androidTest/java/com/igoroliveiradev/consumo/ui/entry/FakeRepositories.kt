package com.igoroliveiradev.consumo.ui.entry

import com.igoroliveiradev.consumo.data.DuplicateEntryException
import com.igoroliveiradev.consumo.data.EntriesRepository
import com.igoroliveiradev.consumo.data.SettingsRepository
import com.igoroliveiradev.consumo.domain.model.AppSettings
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeEntriesRepository(initial: List<Entry> = emptyList()) : EntriesRepository {
    val state = MutableStateFlow(initial)
    override val entries: Flow<List<Entry>> = state

    /** Simula o índice único rejeitando a próxima inserção/atualização. */
    var failNextWithDuplicate = false

    override suspend fun getById(id: String): Entry? = state.value.firstOrNull { it.id == id }

    override suspend fun getByPeriod(type: UtilityType, month: Int, year: Int): Entry? =
        state.value.firstOrNull { it.type == type && it.month == month && it.year == year }

    override suspend fun add(entry: Entry) {
        checkDuplicate(entry)
        state.value = state.value + entry
    }

    override suspend fun update(entry: Entry) {
        checkDuplicate(entry)
        state.value = state.value.map {
            if (it.id == entry.id) entry.copy(createdAt = it.createdAt) else it
        }
    }

    override suspend fun remove(id: String) {
        state.value = state.value.filterNot { it.id == id }
    }

    override fun newId(): String = "new-id"

    private fun checkDuplicate(entry: Entry) {
        if (failNextWithDuplicate) {
            failNextWithDuplicate = false
            throw DuplicateEntryException(entry.type, entry.month, entry.year)
        }
    }
}

internal class FakeSettingsRepository(
    fees: Map<UtilityType, Double> = emptyMap(),
) : SettingsRepository {
    val fees = MutableStateFlow(fees)

    override val settings: Flow<AppSettings> = this.fees.map {
        AppSettings(it[UtilityType.ENERGY] ?: 0.0, it[UtilityType.WATER] ?: 0.0)
    }

    override suspend fun lastFee(type: UtilityType): Double = fees.value[type] ?: 0.0

    override suspend fun saveLastFee(type: UtilityType, fee: Double) {
        fees.value = fees.value + (type to fee)
    }
}

internal fun entry(
    id: String,
    type: UtilityType,
    month: Int,
    year: Int,
    previous: Double = 0.0,
    current: Double = 42.0,
    total: Double = 120.0,
    amount: Double = 200.0,
    fee: Double = 20.0,
) = Entry(
    id = id,
    type = type,
    month = month,
    year = year,
    totalConsumption = total,
    kitnetConsumption = current - previous,
    kitnetPreviousReading = previous,
    kitnetCurrentReading = current,
    totalAmount = amount,
    fixedFee = fee,
    createdAt = "2026-01-01T00:00:00.000Z",
)
