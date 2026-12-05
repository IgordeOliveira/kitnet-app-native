package com.igoroliveiradev.consumo

import android.app.Application

class ConsumoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
