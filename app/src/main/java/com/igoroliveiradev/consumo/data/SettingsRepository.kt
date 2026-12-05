package com.igoroliveiradev.consumo.data

import com.igoroliveiradev.consumo.data.local.SettingEntity
import com.igoroliveiradev.consumo.data.local.SettingsDao
import com.igoroliveiradev.consumo.domain.model.AppSettings
import com.igoroliveiradev.consumo.domain.model.UtilityType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Configurações (porta de `src/db/settings.ts` + `useSettingsStore`). */
interface SettingsRepository {
    /** Configurações atuais; ausentes ou inválidas viram 0.0, como `Number(v) || 0` no original. */
    val settings: Flow<AppSettings>

    /** Última taxa salva para o tipo, ou 0.0 se não houver. */
    suspend fun lastFee(type: UtilityType): Double

    suspend fun saveLastFee(type: UtilityType, fee: Double)
}

class RoomSettingsRepository(private val dao: SettingsDao) : SettingsRepository {

    override val settings: Flow<AppSettings> = dao.observeAll().map { rows ->
        val byKey = rows.associate { it.key to it.value }
        AppSettings(
            lastFeeEnergy = parseFee(byKey[KEY_LAST_FEE_ENERGY]),
            lastFeeWater = parseFee(byKey[KEY_LAST_FEE_WATER]),
        )
    }

    override suspend fun lastFee(type: UtilityType): Double = parseFee(dao.getSetting(keyFor(type)))

    override suspend fun saveLastFee(type: UtilityType, fee: Double) {
        dao.upsert(SettingEntity(keyFor(type), fee.toString()))
    }

    companion object {
        const val KEY_LAST_FEE_ENERGY = "lastFeeEnergy"
        const val KEY_LAST_FEE_WATER = "lastFeeWater"

        fun keyFor(type: UtilityType): String = when (type) {
            UtilityType.ENERGY -> KEY_LAST_FEE_ENERGY
            UtilityType.WATER -> KEY_LAST_FEE_WATER
        }

        internal fun parseFee(value: String?): Double =
            value?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
    }
}
