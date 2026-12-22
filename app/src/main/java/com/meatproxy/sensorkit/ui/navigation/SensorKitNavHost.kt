package com.meatproxy.sensorkit.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.meatproxy.sensorkit.di.AppContainer
import com.meatproxy.sensorkit.domain.model.AppPreferences
import com.meatproxy.sensorkit.domain.model.SensorTool
import com.meatproxy.sensorkit.ui.dashboard.DashboardScreen
import com.meatproxy.sensorkit.ui.settings.SettingsScreen
import com.meatproxy.sensorkit.ui.tools.AccelerometerScreen
import com.meatproxy.sensorkit.ui.tools.BarometerScreen
import com.meatproxy.sensorkit.ui.tools.CompassScreen
import com.meatproxy.sensorkit.ui.tools.EnvironmentScreen
import com.meatproxy.sensorkit.ui.tools.GyroscopeScreen
import com.meatproxy.sensorkit.ui.tools.LightMeterScreen
import com.meatproxy.sensorkit.ui.tools.MagnetometerScreen
import com.meatproxy.sensorkit.ui.tools.OfflineGpsScreen
import com.meatproxy.sensorkit.ui.tools.ProximityScreen
import com.meatproxy.sensorkit.ui.tools.SensorInspectorScreen
import com.meatproxy.sensorkit.ui.tools.SoundMeterScreen
import com.meatproxy.sensorkit.ui.tools.SpiritLevelScreen
import com.meatproxy.sensorkit.ui.tools.StepCounterScreen

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_SETTINGS = "settings"

@Composable
fun SensorKitNavHost(
    container: AppContainer,
    preferences: AppPreferences
) {
    val navController = rememberNavController()
    val availabilities = remember(container) { container.sensorDataSource.getToolAvailabilities() }
    val totalSensors = remember(container) { container.sensorDataSource.getAllHardwareSensors().size }

    NavHost(
        navController = navController,
        startDestination = ROUTE_DASHBOARD
    ) {
        composable(ROUTE_DASHBOARD) {
            DashboardScreen(
                availabilities = availabilities,
                totalHardwareSensors = totalSensors,
                onSelectTool = { tool -> navController.navigate(tool.route) },
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
            )
        }

        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                preferences = preferences,
                onSelectTheme = container.preferencesRepository::setThemeMode,
                onSelectUnitSystem = container.preferencesRepository::setUnitSystem,
                onSelectSamplingRate = container.preferencesRepository::setSamplingRate,
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.COMPASS.route) {
            CompassScreen(
                sensorDataSource = container.sensorDataSource,
                samplingRate = preferences.samplingRate,
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.SPIRIT_LEVEL.route) {
            SpiritLevelScreen(
                sensorDataSource = container.sensorDataSource,
                samplingRate = preferences.samplingRate,
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.ACCELEROMETER.route) {
            AccelerometerScreen(
                sensorDataSource = container.sensorDataSource,
                unitSystem = preferences.unitSystem,
                samplingRate = preferences.samplingRate,
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.GYROSCOPE.route) {
            GyroscopeScreen(
                sensorDataSource = container.sensorDataSource,
                samplingRate = preferences.samplingRate,
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.STEP_COUNTER.route) {
            StepCounterScreen(
                sensorDataSource = container.sensorDataSource,
                samplingRate = preferences.samplingRate,
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.LIGHT_METER.route) {
            LightMeterScreen(
                sensorDataSource = container.sensorDataSource,
                unitSystem = preferences.unitSystem,
                samplingRate = preferences.samplingRate,
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.BAROMETER.route) {
            BarometerScreen(
                sensorDataSource = container.sensorDataSource,
                unitSystem = preferences.unitSystem,
                samplingRate = preferences.samplingRate,
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.PROXIMITY.route) {
            ProximityScreen(
                sensorDataSource = container.sensorDataSource,
                unitSystem = preferences.unitSystem,
                samplingRate = preferences.samplingRate,
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.ENVIRONMENT.route) {
            EnvironmentScreen(
                sensorDataSource = container.sensorDataSource,
                unitSystem = preferences.unitSystem,
                samplingRate = preferences.samplingRate,
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.SOUND_METER.route) {
            SoundMeterScreen(
                audioLevelDataSource = container.audioLevelDataSource,
                hasMicrophone = container.sensorDataSource.hasMicrophone(),
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.MAGNETOMETER.route) {
            MagnetometerScreen(
                sensorDataSource = container.sensorDataSource,
                unitSystem = preferences.unitSystem,
                samplingRate = preferences.samplingRate,
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.OFFLINE_GPS.route) {
            OfflineGpsScreen(
                gnssDataSource = container.gnssDataSource,
                hasGpsHardware = container.sensorDataSource.hasGpsHardware(),
                unitSystem = preferences.unitSystem,
                onBack = { navController.popBackStack() }
            )
        }

        composable(SensorTool.RAW_INSPECTOR.route) {
            SensorInspectorScreen(
                sensorDataSource = container.sensorDataSource,
                samplingRate = preferences.samplingRate,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
