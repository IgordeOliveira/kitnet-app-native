package com.igoroliveiradev.consumo

import android.content.Context
import com.igoroliveiradev.consumo.data.EntriesRepository
import com.igoroliveiradev.consumo.data.RoomEntriesRepository
import com.igoroliveiradev.consumo.data.RoomSettingsRepository
import com.igoroliveiradev.consumo.data.SettingsRepository
import com.igoroliveiradev.consumo.data.local.AppDatabase

/**
 * Container de dependências manual (design, decisão 4).
 * O banco só é aberto no primeiro acesso a um repositório.
 */
class AppContainer(private val context: Context) {

    private val database: AppDatabase by lazy { AppDatabase.build(context) }

    val entriesRepository: EntriesRepository by lazy { RoomEntriesRepository(database.entryDao()) }

    val settingsRepository: SettingsRepository by lazy { RoomSettingsRepository(database.settingsDao()) }
}
