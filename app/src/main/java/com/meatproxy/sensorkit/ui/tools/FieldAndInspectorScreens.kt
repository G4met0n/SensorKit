package com.meatproxy.sensorkit.ui.tools

import android.Manifest
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meatproxy.sensorkit.data.audio.AudioLevelDataSource
import com.meatproxy.sensorkit.data.location.GnssDataSource
import com.meatproxy.sensorkit.data.sensor.SensorDataSource
import com.meatproxy.sensorkit.domain.math.SensorMath
import com.meatproxy.sensorkit.domain.math.UnitConverters
import com.meatproxy.sensorkit.domain.model.HardwareSensorInfo
import com.meatproxy.sensorkit.domain.model.SamplingRate
import com.meatproxy.sensorkit.domain.model.SensorReading
import com.meatproxy.sensorkit.domain.model.UnitSystem
import com.meatproxy.sensorkit.ui.components.ArcGaugeMeter
import com.meatproxy.sensorkit.ui.components.AxisValueRow
import com.meatproxy.sensorkit.ui.components.ChartSeries
import com.meatproxy.sensorkit.ui.components.InstrumentCard
import com.meatproxy.sensorkit.ui.components.LiveWaveformChart
import com.meatproxy.sensorkit.ui.components.PermissionGate
import com.meatproxy.sensorkit.ui.components.SensorHardwareFooter
import com.meatproxy.sensorkit.ui.components.SensorUnavailableView
import com.meatproxy.sensorkit.ui.components.StatsRow
import com.meatproxy.sensorkit.ui.components.ToolControlBar
import com.meatproxy.sensorkit.ui.components.ToolScaffold
import com.meatproxy.sensorkit.ui.theme.LocalTelemetryColors

@Composable
fun MagnetometerScreen(
    sensorDataSource: SensorDataSource,
    unitSystem: UnitSystem,
    samplingRate: SamplingRate,
    onBack: () -> Unit
) {
    val vm: MagnetometerViewModel = viewModel(
        factory = simpleViewModelFactory { MagnetometerViewModel(sensorDataSource, samplingRate) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val telemetry = LocalTelemetryColors.current

    val imperial = unitSystem == UnitSystem.IMPERIAL
    val unitLabel = if (imperial) "mG" else "µT"
    fun conv(ut: Float): Float = if (imperial) UnitConverters.microTeslaToMilliGauss(ut) else ut

    val gaugeColor = when {
        state.totalUt > 180f -> telemetry.danger
        state.totalUt > 80f -> telemetry.warning
        else -> telemetry.accent
    }
    val progress = (state.displayedUt / 250f).coerceIn(0f, 1f)

    ToolScaffold(
        title = "Magnetometer",
        onBack = onBack,
        badgeText = if (state.isAvailable) "Acc: ${SensorMath.sensorAccuracyLabel(state.accuracy)}" else null,
        badgeColor = gaugeColor
    ) { padding ->
        if (!state.isAvailable) {
            SensorUnavailableView(
                sensorName = "Magnetometer",
                explanation = "No magnetic field sensor was found on this device.",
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
                    progress = progress,
                    valueText = String.format("%.1f", conv(state.displayedUt)),
                    unitText = if (state.isTared) "$unitLabel (Δ)" else unitLabel,
                    subtitleText = state.classification,
                    accentColor = gaugeColor,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            AxisValueRow(
                xValue = String.format("%+.1f", conv(state.xUt)),
                yValue = String.format("%+.1f", conv(state.yUt)),
                zValue = String.format("%+.1f", conv(state.zUt))
            )

            LiveWaveformChart(
                title = "3-Axis Magnetic Flux",
                unit = unitLabel,
                isHeld = state.isHeld,
                series = listOf(
                    ChartSeries("X", state.xHistory.map(::conv), telemetry.axisX),
                    ChartSeries("Y", state.yHistory.map(::conv), telemetry.axisY),
                    ChartSeries("Z", state.zHistory.map(::conv), telemetry.axisZ)
                )
            )

            StatsRow(
                minText = state.stats.min?.let { String.format("%.1f", conv(it)) } ?: "—",
                avgText = state.stats.average?.let { String.format("%.1f", conv(it)) } ?: "—",
                maxText = state.stats.max?.let { String.format("%.1f", conv(it)) } ?: "—"
            )

            ToolControlBar(
                isHeld = state.isHeld,
                onToggleHold = vm::toggleHold,
                onReset = vm::resetStats,
                tareLabel = if (state.isTared) "Clear Base" else "Zero Base",
                isTared = state.isTared,
                onTare = vm::toggleTare
            )

            SensorHardwareFooter(info = state.sensorInfo)
        }
    }
}

@Composable
fun SoundMeterScreen(
    audioLevelDataSource: AudioLevelDataSource,
    hasMicrophone: Boolean,
    onBack: () -> Unit
) {
    val vm: SoundMeterViewModel = viewModel(
        factory = simpleViewModelFactory { SoundMeterViewModel(audioLevelDataSource, hasMicrophone) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val telemetry = LocalTelemetryColors.current

    ToolScaffold(
        title = "Sound Level Meter",
        onBack = onBack,
        badgeText = "OFFLINE MIC"
    ) { padding ->
        if (!state.isAvailable) {
            SensorUnavailableView(
                sensorName = "Microphone",
                explanation = "This device does not report a hardware microphone.",
                modifier = Modifier.padding(padding)
            )
            return@ToolScaffold
        }

        PermissionGate(
            permissions = listOf(Manifest.permission.RECORD_AUDIO),
            title = "Microphone Permission Needed",
            rationale = "SensorKit reads raw PCM audio amplitude solely to calculate live decibel (dB) levels. No audio is ever recorded, saved, or transmitted.",
            modifier = Modifier.padding(padding)
        ) {
            LaunchedEffect(Unit) {
                vm.startIfAuthorized()
            }

            val gaugeColor = when {
                state.decibels >= 85f -> telemetry.danger
                state.decibels >= 65f -> telemetry.warning
                else -> telemetry.positive
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                state.errorMessage?.let { err ->
                    InstrumentCard(borderColor = telemetry.danger, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = err,
                            color = telemetry.danger,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    ArcGaugeMeter(
                        progress = (state.decibels / 120f).coerceIn(0f, 1f),
                        valueText = String.format("%.1f", state.decibels),
                        unitText = "dB (approx)",
                        subtitleText = state.classification,
                        accentColor = gaugeColor,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                LiveWaveformChart(
                    title = "Sound Level History",
                    unit = "dB",
                    isHeld = state.isHeld,
                    series = listOf(
                        ChartSeries("dB", state.stats.history, gaugeColor)
                    )
                )

                StatsRow(
                    minText = state.stats.min?.let { String.format("%.1f dB", it) } ?: "—",
                    avgText = state.stats.average?.let { String.format("%.1f dB", it) } ?: "—",
                    maxText = state.stats.max?.let { String.format("%.1f dB", it) } ?: "—"
                )

                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Mic Calibration Offset: ${String.format("%+.1f", state.calibrationOffsetDb)} dB",
                                style = MaterialTheme.typography.labelLarge
                            )
                            TextButton(onClick = { vm.setCalibrationOffset(0f) }) {
                                Text("Reset")
                            }
                        }
                        Slider(
                            value = state.calibrationOffsetDb,
                            onValueChange = vm::setCalibrationOffset,
                            valueRange = -15f..15f
                        )
                    }
                }

                ToolControlBar(
                    isHeld = state.isHeld,
                    onToggleHold = vm::toggleHold,
                    onReset = vm::resetStats
                )

                SensorHardwareFooter(
                    info = null,
                    fallbackLabel = "44.1 kHz Mono PCM RMS • Never saved to storage"
                )
            }
        }
    }
}

@Composable
fun OfflineGpsScreen(
    gnssDataSource: GnssDataSource,
    hasGpsHardware: Boolean,
    unitSystem: UnitSystem,
    onBack: () -> Unit
) {
    val vm: OfflineGpsViewModel = viewModel(
        factory = simpleViewModelFactory { OfflineGpsViewModel(gnssDataSource, hasGpsHardware) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val telemetry = LocalTelemetryColors.current
    val imperial = unitSystem == UnitSystem.IMPERIAL

    val snap = state.snapshot
    val badgeText = when {
        !snap.isProviderEnabled -> "GPS OFF"
        snap.hasFix -> "LOCKED (${snap.satellites.totalUsedInFix}/${snap.satellites.totalInView})"
        else -> "SEARCHING"
    }
    val badgeColor = when {
        !snap.isProviderEnabled -> telemetry.danger
        snap.hasFix -> telemetry.positive
        else -> telemetry.warning
    }

    ToolScaffold(
        title = "Offline GPS / GNSS",
        onBack = onBack,
        badgeText = badgeText,
        badgeColor = badgeColor
    ) { padding ->
        if (!state.isAvailable) {
            SensorUnavailableView(
                sensorName = "GPS / GNSS Hardware",
                explanation = "This device does not report a hardware GPS/GNSS receiver.",
                modifier = Modifier.padding(padding)
            )
            return@ToolScaffold
        }

        PermissionGate(
            permissions = listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            title = "Precise Location Permission Needed",
            rationale = "SensorKit connects directly to your phone's satellite GNSS receiver (GPS, GLONASS, Galileo, BeiDou) with zero internet or network location usage.",
            modifier = Modifier.padding(padding)
        ) {
            LaunchedEffect(Unit) {
                vm.startIfAuthorized()
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!snap.isProviderEnabled) {
                    InstrumentCard(borderColor = telemetry.warning, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Device Location / GPS is currently turned off. Enable Location in Android quick settings to receive offline satellite signals.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = telemetry.warning,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Coordinates Card
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "COORDINATES (WGS84)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (snap.hasFix) {
                            Text(
                                text = "${String.format("%.6f", snap.latitude)}, ${String.format("%.6f", snap.longitude)}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${SensorMath.formatCoordinateDms(snap.latitude, true)}   ${SensorMath.formatCoordinateDms(snap.longitude, false)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = telemetry.accent
                            )
                        } else {
                            Text(
                                text = "Acquiring satellite fix...",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Move near a window or outdoors for a clear view of the sky. Pure offline GPS cold-start can take 15–60 seconds.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Speed, Altitude, Bearing, Accuracy
                val speedStr = snap.speedMps?.let { mps ->
                    if (imperial) "${String.format("%.1f", UnitConverters.mpsToMph(mps))} mph"
                    else "${String.format("%.1f", UnitConverters.mpsToKmh(mps))} km/h"
                } ?: "—"

                val altStr = snap.altitudeMeters?.let { m ->
                    if (imperial) "${String.format("%.0f", UnitConverters.metersToFeet(m))} ft"
                    else "${String.format("%.1f", m)} m"
                } ?: "—"

                val accStr = snap.accuracyMeters?.let { m ->
                    if (imperial) "±${String.format("%.0f", UnitConverters.metersToFeet(m))} ft"
                    else "±${String.format("%.1f", m)} m"
                } ?: "—"

                val bearingStr = snap.bearingDegrees?.let { deg ->
                    "${String.format("%.0f", deg)}° ${SensorMath.azimuthToCardinal(deg)}"
                } ?: "—"

                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            GpsMetric("SPEED", speedStr, Modifier.weight(1f))
                            GpsMetric("ALTITUDE", altStr, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            GpsMetric("BEARING", bearingStr, Modifier.weight(1f))
                            GpsMetric("ACCURACY", accStr, Modifier.weight(1f))
                        }
                    }
                }

                // Satellite Constellations Card
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "SATELLITES (${snap.satellites.totalUsedInFix} used / ${snap.satellites.totalInView} in view)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Avg ${String.format("%.1f", snap.satellites.averageCn0DbHz)} dB-Hz",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (snap.satellites.byConstellation.isEmpty()) {
                            Text(
                                text = "Waiting for GNSS constellation telemetry...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            snap.satellites.byConstellation.entries
                                .sortedByDescending { it.value.first }
                                .forEach { (constellation, counts) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(constellation.label, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "${counts.second} used / ${counts.first} visible",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (counts.second > 0) telemetry.positive else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                        }
                    }
                }

                ToolControlBar(
                    isHeld = state.isHeld,
                    onToggleHold = vm::toggleHold
                )

                SensorHardwareFooter(
                    info = null,
                    fallbackLabel = "Direct GPS_PROVIDER + GnssStatus • Zero mobile/Wi-Fi network assist"
                )
            }
        }
    }
}

@Composable
private fun GpsMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SensorInspectorScreen(
    sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate,
    onBack: () -> Unit
) {
    val allSensors = remember(sensorDataSource) { sensorDataSource.getAllHardwareSensors() }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }

    val filtered = remember(allSensors, searchQuery) {
        if (searchQuery.isBlank()) allSensors
        else {
            val q = searchQuery.trim().lowercase()
            allSensors.filter {
                it.name.lowercase().contains(q) ||
                    it.typeName.lowercase().contains(q) ||
                    it.vendor.lowercase().contains(q)
            }
        }
    }

    ToolScaffold(
        title = "Raw Sensor Inspector",
        onBack = onBack,
        badgeText = "${allSensors.size} TOTAL"
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter sensors by name, type, or vendor...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(filtered, key = { it.id }) { info ->
                val isExpanded = expandedId == info.id
                InspectorSensorCard(
                    info = info,
                    isExpanded = isExpanded,
                    sensorDataSource = sensorDataSource,
                    samplingRate = samplingRate,
                    onToggle = { expandedId = if (isExpanded) null else info.id }
                )
            }
        }
    }
}

@Composable
private fun InspectorSensorCard(
    info: HardwareSensorInfo,
    isExpanded: Boolean,
    sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate,
    onToggle: () -> Unit
) {
    val telemetry = LocalTelemetryColors.current
    var liveReading by remember(info.id) { mutableStateOf<SensorReading?>(null) }

    if (isExpanded) {
        LaunchedEffect(info.id, samplingRate) {
            sensorDataSource.observeHardwareSensor(info.id, samplingRate.sensorDelay).collect {
                liveReading = it
            }
        }
    }

    InstrumentCard(
        borderColor = if (isExpanded) MaterialTheme.colorScheme.primary else telemetry.cardBorder,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = info.typeName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${info.name} • ${info.vendor}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand"
                )
            }

            if (isExpanded) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))

                Text(
                    text = "LIVE RAW CHANNELS",
                    style = MaterialTheme.typography.labelSmall,
                    color = telemetry.accent
                )
                Spacer(Modifier.height(4.dp))
                val reading = liveReading
                if (reading == null) {
                    Text(
                        text = "Waiting for sensor event (on-change / wake-up sensors emit only when triggered)...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    reading.values.forEachIndexed { idx, v ->
                        Text(
                            text = "values[$idx] = ${String.format("%.5f", v)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "HARDWARE SPECIFICATIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                SpecLine("Type ID", "${info.type} (v${info.version})")
                SpecLine("Max Range", "${info.maxRange}")
                SpecLine("Resolution", "${info.resolution}")
                SpecLine("Power Draw", "${String.format("%.2f", info.powerMa)} mA")
                SpecLine("Min / Max Delay", "${info.minDelayUs} µs / ${info.maxDelayUs} µs")
                SpecLine("Wake-up Sensor", if (info.isWakeUp) "Yes" else "No")
            }
        }
    }
}

@Composable
private fun SpecLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
}
