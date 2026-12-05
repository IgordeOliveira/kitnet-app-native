package com.igoroliveiradev.consumo.data

import android.database.sqlite.SQLiteConstraintException
import com.igoroliveiradev.consumo.data.local.EntryDao
import com.igoroliveiradev.consumo.data.local.EntryEntity
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Lançamentos (porta de `src/db/entries.ts` + `useEntriesStore`). Interface para permitir fakes nos testes. */
interface EntriesRepository {
    /** Todos os lançamentos, ordenados por ano e mês decrescentes; emite a cada mudança. */
    val entries: Flow<List<Entry>>

    suspend fun getById(id: String): Entry?

    suspend fun getByPeriod(type: UtilityType, month: Int, year: Int): Entry?

    /** @throws DuplicateEntryException se já existir o mesmo tipo no mesmo mês/ano. */
    suspend fun add(entry: Entry)

    /**
     * Atualiza tudo menos `createdAt`.
     * @throws DuplicateEntryException se o novo período colidir com outro lançamento.
     */
    suspend fun update(entry: Entry)

    suspend fun remove(id: String)

    /** Novo id no formato `timestamp-random8`. */
    fun newId(): String = EntryIds.create()
}

class RoomEntriesRepository(private val dao: EntryDao) : EntriesRepository {

    override val entries: Flow<List<Entry>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getById(id: String): Entry? = dao.getById(id)?.toDomain()

    override suspend fun getByPeriod(type: UtilityType, month: Int, year: Int): Entry? =
        dao.getByPeriod(type.storageKey, month, year)?.toDomain()

    override suspend fun add(entry: Entry) {
        translateDuplicate(entry) { dao.insert(entry.toEntity()) }
    }

    override suspend fun update(entry: Entry) {
        translateDuplicate(entry) {
            dao.update(
                id = entry.id,
                type = entry.type.storageKey,
                month = entry.month,
                year = entry.year,
                totalConsumption = entry.totalConsumption,
                kitnetConsumption = entry.kitnetConsumption,
                kitnetPreviousReading = entry.kitnetPreviousReading,
                kitnetCurrentReading = entry.kitnetCurrentReading,
                totalAmount = entry.totalAmount,
                fixedFee = entry.fixedFee,
            )
        }
    }

    override suspend fun remove(id: String) {
        dao.delete(id)
    }

    private inline fun translateDuplicate(entry: Entry, block: () -> Unit) {
        try {
            block()
        } catch (e: SQLiteConstraintException) {
            if (e.message?.contains("UNIQUE", ignoreCase = true) == true &&
                e.message?.contains("entries.type") == true
            ) {
                throw DuplicateEntryException(entry.type, entry.month, entry.year, e)
            }
            throw e
        }
    }
}

internal fun EntryEntity.toDomain(): Entry = Entry(
    id = id,
    type = UtilityType.fromStorageKey(type),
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

internal fun Entry.toEntity(): EntryEntity = EntryEntity(
    id = id,
    type = type.storageKey,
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
