package com.meatproxy.sensorkit

import android.app.Application
import com.meatproxy.sensorkit.di.AppContainer

class SensorKitApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
