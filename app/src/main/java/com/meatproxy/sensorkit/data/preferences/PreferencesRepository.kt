package com.meatproxy.sensorkit.data.preferences

import android.content.Context
import com.meatproxy.sensorkit.domain.model.AppPreferences
import com.meatproxy.sensorkit.domain.model.AppThemeMode
import com.meatproxy.sensorkit.domain.model.SamplingRate
import com.meatproxy.sensorkit.domain.model.UnitSystem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface PreferencesRepository {
    val preferences: StateFlow<AppPreferences>
    fun setThemeMode(mode: AppThemeMode)
    fun setUnitSystem(unitSystem: UnitSystem)
    fun setSamplingRate(rate: SamplingRate)
}

class SharedPreferencesRepository(context: Context) : PreferencesRepository {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(loadPreferences())
    override val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    private fun loadPreferences(): AppPreferences {
        val theme = prefs.getString(KEY_THEME, AppThemeMode.BLACK.name)
            ?.let { name -> AppThemeMode.entries.firstOrNull { it.name == name } }
            ?: AppThemeMode.BLACK
        val units = prefs.getString(KEY_UNITS, UnitSystem.METRIC.name)
            ?.let { name -> UnitSystem.entries.firstOrNull { it.name == name } }
            ?: UnitSystem.METRIC
        val rate = prefs.getString(KEY_RATE, SamplingRate.UI.name)
            ?.let { name -> SamplingRate.entries.firstOrNull { it.name == name } }
            ?: SamplingRate.UI
        return AppPreferences(themeMode = theme, unitSystem = units, samplingRate = rate)
    }

    override fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _preferences.value = _preferences.value.copy(themeMode = mode)
    }

    override fun setUnitSystem(unitSystem: UnitSystem) {
        prefs.edit().putString(KEY_UNITS, unitSystem.name).apply()
        _preferences.value = _preferences.value.copy(unitSystem = unitSystem)
    }

    override fun setSamplingRate(rate: SamplingRate) {
        prefs.edit().putString(KEY_RATE, rate.name).apply()
        _preferences.value = _preferences.value.copy(samplingRate = rate)
    }

    companion object {
        private const val PREFS_NAME = "sensorkit_prefs"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_UNITS = "unit_system"
        private const val KEY_RATE = "sampling_rate"
    }
}
