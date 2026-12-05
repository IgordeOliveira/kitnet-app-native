package com.igoroliveiradev.consumo.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Tabela `settings` chave/valor (`lastFeeEnergy`, `lastFeeWater`), como no original. */
@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String,
)
