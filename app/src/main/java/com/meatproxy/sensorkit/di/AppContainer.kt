package com.meatproxy.sensorkit.di

import android.content.Context
import com.meatproxy.sensorkit.data.audio.AndroidAudioLevelDataSource
import com.meatproxy.sensorkit.data.audio.AudioLevelDataSource
import com.meatproxy.sensorkit.data.location.AndroidGnssDataSource
import com.meatproxy.sensorkit.data.location.GnssDataSource
import com.meatproxy.sensorkit.data.preferences.PreferencesRepository
import com.meatproxy.sensorkit.data.preferences.SharedPreferencesRepository
import com.meatproxy.sensorkit.data.sensor.AndroidSensorDataSource
import com.meatproxy.sensorkit.data.sensor.SensorDataSource

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val sensorDataSource: SensorDataSource by lazy { AndroidSensorDataSource(appContext) }
    val audioLevelDataSource: AudioLevelDataSource by lazy { AndroidAudioLevelDataSource() }
    val gnssDataSource: GnssDataSource by lazy { AndroidGnssDataSource(appContext) }
    val preferencesRepository: PreferencesRepository by lazy { SharedPreferencesRepository(appContext) }
}
