package com.igoroliveiradev.consumo.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabela `entries`, igual à migração Drizzle consolidada do original (0000 + 0001),
 * mais o índice único `(type, month, year)` (design, decisão 2).
 * `type` guarda `UtilityType.storageKey` ("energy"/"water"); `month` é 0..11.
 */
@Entity(
    tableName = "entries",
    indices = [Index(value = ["type", "month", "year"], unique = true)],
)
data class EntryEntity(
    @PrimaryKey val id: String,
    val type: String,
    val month: Int,
    val year: Int,
    @ColumnInfo(name = "total_consumption") val totalConsumption: Double,
    @ColumnInfo(name = "kitnet_consumption") val kitnetConsumption: Double,
    @ColumnInfo(name = "kitnet_previous_reading", defaultValue = "0") val kitnetPreviousReading: Double,
    @ColumnInfo(name = "kitnet_current_reading", defaultValue = "0") val kitnetCurrentReading: Double,
    @ColumnInfo(name = "total_amount") val totalAmount: Double,
    @ColumnInfo(name = "fixed_fee") val fixedFee: Double,
    /** ISO-8601. */
    @ColumnInfo(name = "created_at") val createdAt: String,
)
