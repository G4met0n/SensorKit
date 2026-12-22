package com.meatproxy.sensorkit.domain.model

import android.hardware.SensorManager

enum class AppThemeMode(val label: String, val description: String) {
    WHITE("White", "Crisp bright daylight surface"),
    BLACK("Black", "Rich dark slate instrument palette"),
    AMOLED("AMOLED", "True #000000 pure black for OLED")
}

enum class UnitSystem(val label: String) {
    METRIC("Metric"),
    IMPERIAL("Imperial")
}

enum class SamplingRate(
    val label: String,
    val description: String,
    val sensorDelay: Int
) {
    NORMAL("Normal", "Battery saver (~5 Hz)", SensorManager.SENSOR_DELAY_NORMAL),
    UI("Balanced", "Smooth UI (~16 Hz)", SensorManager.SENSOR_DELAY_UI),
    GAME("Fast", "High responsiveness (~50 Hz)", SensorManager.SENSOR_DELAY_GAME)
}

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.BLACK,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val samplingRate: SamplingRate = SamplingRate.UI
)
