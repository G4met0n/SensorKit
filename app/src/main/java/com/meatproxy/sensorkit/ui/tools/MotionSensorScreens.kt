package com.meatproxy.sensorkit.ui.tools

import android.Manifest
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meatproxy.sensorkit.data.sensor.SensorDataSource
import com.meatproxy.sensorkit.domain.math.UnitConverters
import com.meatproxy.sensorkit.domain.model.SamplingRate
import com.meatproxy.sensorkit.domain.model.UnitSystem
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
fun AccelerometerScreen(
    sensorDataSource: SensorDataSource,
    unitSystem: UnitSystem,
    samplingRate: SamplingRate,
    onBack: () -> Unit
) {
    val vm: AccelerometerViewModel = viewModel(
        factory = simpleViewModelFactory { AccelerometerViewModel(sensorDataSource, samplingRate) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val telemetry = LocalTelemetryColors.current
    val useG = unitSystem == UnitSystem.IMPERIAL
    val unitLabel = if (useG) "g" else "m/s²"
    fun conv(v: Float): Float = if (useG) UnitConverters.mps2ToG(v) else v

    ToolScaffold(
        title = "Accelerometer",
        onBack = onBack,
        badgeText = if (state.useLinear) "LINEAR" else "RAW + G"
    ) { padding ->
        if (!state.isAvailable) {
            SensorUnavailableView(
                sensorName = "Accelerometer",
                explanation = "No accelerometer hardware was detected on this device.",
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
            if (state.hasLinearSensor) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !state.useLinear,
                        onClick = { vm.setLinearMode(false) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("With Gravity") }
                    SegmentedButton(
                        selected = state.useLinear,
                        onClick = { vm.setLinearMode(true) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Linear (Vibration)") }
                }
            }

            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "TOTAL MAGNITUDE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${String.format("%.2f", conv(state.magnitude))} $unitLabel",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Peak: ${state.stats.max?.let { String.format("%.2f %s", conv(it), unitLabel) } ?: "—"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = telemetry.accent
                    )
                }
            }

            AxisValueRow(
                xValue = String.format("%+.2f", conv(state.x)),
                yValue = String.format("%+.2f", conv(state.y)),
                zValue = String.format("%+.2f", conv(state.z))
            )

            LiveWaveformChart(
                title = "3-Axis Acceleration",
                unit = unitLabel,
                isHeld = state.isHeld,
                series = listOf(
                    ChartSeries("X", state.xHistory.map(::conv), telemetry.axisX),
                    ChartSeries("Y", state.yHistory.map(::conv), telemetry.axisY),
                    ChartSeries("Z", state.zHistory.map(::conv), telemetry.axisZ)
                )
            )

            StatsRow(
                minText = state.stats.min?.let { String.format("%.2f", conv(it)) } ?: "—",
                avgText = state.stats.average?.let { String.format("%.2f", conv(it)) } ?: "—",
                maxText = state.stats.max?.let { String.format("%.2f", conv(it)) } ?: "—"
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
fun GyroscopeScreen(
    sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate,
    onBack: () -> Unit
) {
    val vm: GyroscopeViewModel = viewModel(
        factory = simpleViewModelFactory { GyroscopeViewModel(sensorDataSource, samplingRate) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val telemetry = LocalTelemetryColors.current
    val unitLabel = if (state.showDegreesPerSec) "°/s" else "rad/s"
    fun conv(v: Float): Float = if (state.showDegreesPerSec) UnitConverters.radToDeg(v) else v

    ToolScaffold(
        title = "Gyroscope",
        onBack = onBack,
        badgeText = unitLabel
    ) { padding ->
        if (!state.isAvailable) {
            SensorUnavailableView(
                sensorName = "Gyroscope",
                explanation = "This device does not include a hardware gyroscope sensor.",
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
                        text = "ANGULAR VELOCITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${String.format("%.1f", conv(state.magnitudeRad))} $unitLabel",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            AxisValueRow(
                xLabel = "PITCH (X)",
                yLabel = "ROLL (Y)",
                zLabel = "YAW (Z)",
                xValue = String.format("%+.1f", conv(state.xRad)),
                yValue = String.format("%+.1f", conv(state.yRad)),
                zValue = String.format("%+.1f", conv(state.zRad))
            )

            LiveWaveformChart(
                title = "3-Axis Rotation Rate",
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
                onReset = vm::resetStats
            )

            OutlinedButton(
                onClick = vm::toggleUnit,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.showDegreesPerSec) "Switch to rad/s" else "Switch to °/s")
            }

            SensorHardwareFooter(info = state.sensorInfo)
        }
    }
}

@Composable
fun StepCounterScreen(
    sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate,
    onBack: () -> Unit
) {
    val vm: StepCounterViewModel = viewModel(
        factory = simpleViewModelFactory { StepCounterViewModel(sensorDataSource, samplingRate) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()

    val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        listOf(Manifest.permission.ACTIVITY_RECOGNITION)
    } else {
        emptyList()
    }

    ToolScaffold(
        title = "Step Counter",
        onBack = onBack,
        badgeText = if (state.isStreaming) "LIVE" else null
    ) { padding ->
        if (!state.isAvailable) {
            SensorUnavailableView(
                sensorName = "Step Counter",
                explanation = "This device does not report a hardware step counter or step detector sensor.",
                modifier = Modifier.padding(padding)
            )
            return@ToolScaffold
        }

        PermissionGate(
            permissions = requiredPermissions,
            title = "Activity Recognition Needed",
            rationale = "Android requires Physical Activity permission to read the hardware step counter sensor.",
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "SESSION STEPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${state.sessionSteps}",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Walk with your phone — hardware step updates may batch every few seconds to save battery.",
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
                                text = "CADENCE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${String.format("%.0f", state.cadenceStepsPerMin)} spm",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "SINCE REBOOT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = state.totalSinceBoot?.toString() ?: "—",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                }

                Button(
                    onClick = vm::resetSession,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset Session Count")
                }

                SensorHardwareFooter(info = state.sensorInfo)
            }
        }
    }
}
