package com.meatproxy.sensorkit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meatproxy.sensorkit.ui.navigation.SensorKitNavHost
import com.meatproxy.sensorkit.ui.theme.SensorKitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SensorKitApplication).container
        setContent {
            val preferences by container.preferencesRepository.preferences.collectAsStateWithLifecycle()
            SensorKitTheme(themeMode = preferences.themeMode) {
                SensorKitNavHost(
                    container = container,
                    preferences = preferences
                )
            }
        }
    }
}
