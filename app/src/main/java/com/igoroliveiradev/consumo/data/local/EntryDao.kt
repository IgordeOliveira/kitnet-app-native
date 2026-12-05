package com.igoroliveiradev.consumo.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    /** Mesma ordenação de `getAllEntries` no original: ano e mês decrescentes. */
    @Query("SELECT * FROM entries ORDER BY year DESC, month DESC")
    fun observeAll(): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EntryEntity?

    @Query("SELECT * FROM entries WHERE type = :type AND month = :month AND year = :year LIMIT 1")
    suspend fun getByPeriod(type: String, month: Int, year: Int): EntryEntity?

    /** Lança `SQLiteConstraintException` se já existir o mesmo `(type, month, year)` (ou o mesmo id). */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: EntryEntity)

    /**
     * Atualiza todos os campos menos `created_at`, como `updateEntry` no original.
     * Retorna o número de linhas afetadas.
     */
    @Query(
        """
        UPDATE entries SET
            type = :type,
            month = :month,
            year = :year,
            total_consumption = :totalConsumption,
            kitnet_consumption = :kitnetConsumption,
            kitnet_previous_reading = :kitnetPreviousReading,
            kitnet_current_reading = :kitnetCurrentReading,
            total_amount = :totalAmount,
            fixed_fee = :fixedFee
        WHERE id = :id
        """
    )
    suspend fun update(
        id: String,
        type: String,
        month: Int,
        year: Int,
        totalConsumption: Double,
        kitnetConsumption: Double,
        kitnetPreviousReading: Double,
        kitnetCurrentReading: Double,
        totalAmount: Double,
        fixedFee: Double,
    ): Int

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun delete(id: String): Int
}
