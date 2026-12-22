package com.meatproxy.sensorkit.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meatproxy.sensorkit.data.sensor.SensorDataSource
import com.meatproxy.sensorkit.domain.math.SensorMath
import com.meatproxy.sensorkit.domain.math.UnitConverters
import com.meatproxy.sensorkit.domain.model.SamplingRate
import com.meatproxy.sensorkit.domain.model.UnitSystem
import com.meatproxy.sensorkit.ui.components.ArcGaugeMeter
import com.meatproxy.sensorkit.ui.components.ChartSeries
import com.meatproxy.sensorkit.ui.components.InstrumentCard
import com.meatproxy.sensorkit.ui.components.LiveWaveformChart
import com.meatproxy.sensorkit.ui.components.SensorHardwareFooter
import com.meatproxy.sensorkit.ui.components.SensorUnavailableView
import com.meatproxy.sensorkit.ui.components.StatsRow
import com.meatproxy.sensorkit.ui.components.ToolControlBar
import com.meatproxy.sensorkit.ui.components.ToolScaffold
import com.meatproxy.sensorkit.ui.theme.LocalTelemetryColors
import kotlin.math.log10

@Composable
fun LightMeterScreen(
    sensorDataSource: SensorDataSource,
    unitSystem: UnitSystem,
    samplingRate: SamplingRate,
    onBack: () -> Unit
) {
    val vm: LightMeterViewModel = viewModel(
        factory = simpleViewModelFactory { LightMeterViewModel(sensorDataSource, samplingRate) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val telemetry = LocalTelemetryColors.current

    val useFc = unitSystem == UnitSystem.IMPERIAL
    val unitLabel = if (useFc) "fc" else "lx"
    fun conv(lux: Float): Float = if (useFc) UnitConverters.luxToFootCandles(lux) else lux
    // Logarithmic gauge scale 0..100,000 lux (log10(1 + lux) / 5)
    val gaugeProgress = (log10(1.0 + state.lux.toDouble()) / 5.0).toFloat().coerceIn(0f, 1f)

    ToolScaffold(
        title = "Light Meter",
        onBack = onBack,
        badgeText = unitLabel
    ) { padding ->
        if (!state.isAvailable) {
            SensorUnavailableView(
                sensorName = "Light Sensor",
                explanation = "This device does not expose an ambient light sensor.",
                modifier = Modifier.padding(padding)
            )
            return@ToolScaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                ArcGaugeMeter(
                    progress = gaugeProgress,
                    valueText = if (conv(state.lux) >= 100f) {
                        String.format("%.0f", conv(state.lux))
                    } else {
                        String.format("%.1f", conv(state.lux))
                    },
                    unitText = unitLabel,
                    subtitleText = state.classification,
                    accentColor = telemetry.axisZ,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            LiveWaveformChart(
                title = "Illuminance History",
                unit = unitLabel,
                isHeld = state.isHeld,
                series = listOf(
                    ChartSeries(unitLabel, state.stats.history.map(::conv), telemetry.axisZ)
                )
            )

            StatsRow(
                minText = state.stats.min?.let { String.format("%.1f %s", conv(it), unitLabel) } ?: "—",
                avgText = state.stats.average?.let { String.format("%.1f %s", conv(it), unitLabel) } ?: "—",
                maxText = state.stats.max?.let { String.format("%.1f %s", conv(it), unitLabel) } ?: "—"
            )

            ToolControlBar(
                isHeld = state.isHeld,
                onToggleHold = vm::toggleHold,
                onReset = vm::resetStats
            )

            SensorHardwareFooter(info = state.sensorInfo)
        }
    }
}

@Composable
fun BarometerScreen(
    sensorDataSource: SensorDataSource,
    unitSystem: UnitSystem,
    samplingRate: SamplingRate,
    onBack: () -> Unit
) {
    val vm: BarometerViewModel = viewModel(
        factory = simpleViewModelFactory { BarometerViewModel(sensorDataSource, samplingRate) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val telemetry = LocalTelemetryColors.current

    val imperial = unitSystem == UnitSystem.IMPERIAL
    val pressureUnit = if (imperial) "inHg" else "hPa"
    val altUnit = if (imperial) "ft" else "m"
    fun convP(hpa: Float): Float = if (imperial) UnitConverters.hpaToInHg(hpa) else hpa
    fun convAlt(m: Float): Float = if (imperial) UnitConverters.metersToFeet(m) else m

    ToolScaffold(
        title = "Barometer & Altimeter",
        onBack = onBack,
        badgeText = pressureUnit
    ) { padding ->
        if (!state.isAvailable) {
            SensorUnavailableView(
                sensorName = "Barometer",
                explanation = "This phone does not include a hardware atmospheric pressure sensor (barometer).",
                modifier = Modifier.padding(padding)
            )
            return@ToolScaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ATMOSPHERIC PRESSURE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${String.format("%.2f", convP(state.pressureHpa))} $pressureUnit",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${String.format("%.1f", UnitConverters.hpaToMmHg(state.pressureHpa))} mmHg",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "BARO ALTITUDE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${String.format("%.1f", convAlt(state.altitudeMeters))} $altUnit",
                            style = MaterialTheme.typography.headlineSmall,
                            color = telemetry.accent
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "RELATIVE Δ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = state.relativeAltitudeMeters?.let {
                                "${String.format("%+.1f", convAlt(it))} $altUnit"
                            } ?: "Not Zeroed",
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (state.relativeAltitudeMeters != null) telemetry.positive else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Sea-level QNH reference slider
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sea-Level Ref (QNH): ${String.format("%.2f", state.seaLevelRefHpa)} hPa",
                            style = MaterialTheme.typography.labelLarge
                        )
                        TextButton(onClick = { vm.setSeaLevelReference(SensorMath.STANDARD_SEA_LEVEL_PRESSURE_HPA) }) {
                            Text("ISA 1013.25")
                        }
                    }
                    Slider(
                        value = state.seaLevelRefHpa,
                        onValueChange = vm::setSeaLevelReference,
                        valueRange = 950f..1050f
                    )
                }
            }

            LiveWaveformChart(
                title = "Pressure Trend",
                unit = pressureUnit,
                isHeld = state.isHeld,
                series = listOf(
                    ChartSeries(pressureUnit, state.stats.history.map(::convP), telemetry.accent)
                )
            )

            StatsRow(
                minText = state.stats.min?.let { String.format("%.2f", convP(it)) } ?: "—",
                avgText = state.stats.average?.let { String.format("%.2f", convP(it)) } ?: "—",
                maxText = state.stats.max?.let { String.format("%.2f", convP(it)) } ?: "—"
            )

            ToolControlBar(
                isHeld = state.isHeld,
                onToggleHold = vm::toggleHold,
                onReset = vm::resetStats,
                tareLabel = if (state.relativeAltitudeMeters != null) "Clear Δ" else "Zero Alt",
                isTared = state.relativeAltitudeMeters != null,
                onTare = vm::toggleRelativeTare
            )

            SensorHardwareFooter(info = state.sensorInfo)
        }
    }
}

@Composable
fun ProximityScreen(
    sensorDataSource: SensorDataSource,
    unitSystem: UnitSystem,
    samplingRate: SamplingRate,
    onBack: () -> Unit
) {
    val vm: ProximityViewModel = viewModel(
        factory = simpleViewModelFactory { ProximityViewModel(sensorDataSource, samplingRate) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val telemetry = LocalTelemetryColors.current

    val imperial = unitSystem == UnitSystem.IMPERIAL
    val distText = if (imperial) {
        "${String.format("%.2f", UnitConverters.cmToInches(state.distanceCm))} in"
    } else {
        "${String.format("%.1f", state.distanceCm)} cm"
    }
    val maxText = if (imperial) {
        "${String.format("%.2f", UnitConverters.cmToInches(state.maxRangeCm))} in"
    } else {
        "${String.format("%.1f", state.maxRangeCm)} cm"
    }

    ToolScaffold(
        title = "Proximity Sensor",
        onBack = onBack,
        badgeText = if (state.hasReading) (if (state.isNear) "NEAR" else "FAR") else null,
        badgeColor = if (state.isNear) telemetry.warning else telemetry.positive
    ) { padding ->
        if (!state.isAvailable) {
            SensorUnavailableView(
                sensorName = "Proximity Sensor",
                explanation = "No proximity sensor was found on this device.",
                modifier = Modifier.padding(padding)
            )
            return@ToolScaffold
        }

        val activeColor = if (state.isNear) telemetry.warning else telemetry.positive

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = CircleShape,
                color = activeColor.copy(alpha = 0.14f),
                border = BorderStroke(3.dp, activeColor),
                modifier = Modifier.size(210.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sensors,
                        contentDescription = null,
                        tint = activeColor,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (!state.hasReading) "READY" else if (state.isNear) "NEAR" else "FAR",
                        style = MaterialTheme.typography.headlineLarge,
                        color = activeColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (state.hasReading) distText else "Move hand near top bezel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("CURRENT DISTANCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (state.hasReading) distText else "—", style = MaterialTheme.typography.titleLarge)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("MAX RANGE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(maxText, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }

            SensorHardwareFooter(info = state.sensorInfo)
        }
    }
}

@Composable
fun EnvironmentScreen(
    sensorDataSource: SensorDataSource,
    unitSystem: UnitSystem,
    samplingRate: SamplingRate,
    onBack: () -> Unit
) {
    val vm: EnvironmentViewModel = viewModel(
        factory = simpleViewModelFactory { EnvironmentViewModel(sensorDataSource, samplingRate) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val imperial = unitSystem == UnitSystem.IMPERIAL
    val tempUnit = if (imperial) "°F" else "°C"
    fun convT(c: Float): Float = if (imperial) UnitConverters.celsiusToFahrenheit(c) else c

    ToolScaffold(
        title = "Ambient Climate",
        onBack = onBack
    ) { padding ->
        if (!state.isAvailable) {
            SensorUnavailableView(
                sensorName = "Ambient Climate Sensors",
                explanation = "This device does not have dedicated hardware ambient temperature or relative humidity sensors (most modern phones omit these hardware chips).",
                modifier = Modifier.padding(padding)
            )
            return@ToolScaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.hasTemperature) {
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("AMBIENT TEMPERATURE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = state.tempCelsius?.let { "${String.format("%.1f", convT(it))} $tempUnit" } ?: "Waiting...",
                            style = MaterialTheme.typography.displayMedium
                        )
                    }
                }
            }

            if (state.hasHumidity) {
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("RELATIVE HUMIDITY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = state.humidityPercent?.let { "${String.format("%.1f", it)} %" } ?: "Waiting...",
                            style = MaterialTheme.typography.displayMedium
                        )
                    }
                }
            }

            state.dewPointCelsius?.let { dew ->
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("COMPUTED DEW POINT (OFFLINE)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${String.format("%.1f", convT(dew))} $tempUnit",
                            style = MaterialTheme.typography.headlineLarge
                        )
                    }
                }
            }

            SensorHardwareFooter(info = state.tempSensorInfo)
            SensorHardwareFooter(info = state.humiditySensorInfo)
        }
    }
}
