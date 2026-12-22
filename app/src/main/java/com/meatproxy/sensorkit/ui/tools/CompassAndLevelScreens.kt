package com.meatproxy.sensorkit.ui.tools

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meatproxy.sensorkit.data.sensor.SensorDataSource
import com.meatproxy.sensorkit.domain.math.SensorMath
import com.meatproxy.sensorkit.domain.model.SamplingRate
import com.meatproxy.sensorkit.ui.components.BullseyeLevelCanvas
import com.meatproxy.sensorkit.ui.components.CompassDial
import com.meatproxy.sensorkit.ui.components.InstrumentCard
import com.meatproxy.sensorkit.ui.components.LinearLevelTube
import com.meatproxy.sensorkit.ui.components.SensorHardwareFooter
import com.meatproxy.sensorkit.ui.components.SensorUnavailableView
import com.meatproxy.sensorkit.ui.components.ToolControlBar
import com.meatproxy.sensorkit.ui.components.ToolScaffold
import com.meatproxy.sensorkit.ui.theme.LocalTelemetryColors

@Composable
fun CompassScreen(
    sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate,
    onBack: () -> Unit
) {
    val vm: CompassViewModel = viewModel(
        factory = simpleViewModelFactory { CompassViewModel(sensorDataSource, samplingRate) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val telemetry = LocalTelemetryColors.current

    val accuracyColor = when (state.accuracy) {
        3 -> telemetry.positive
        2 -> telemetry.accent
        else -> telemetry.warning
    }

    ToolScaffold(
        title = "Compass",
        onBack = onBack,
        badgeText = if (state.isAvailable) "Acc: ${SensorMath.sensorAccuracyLabel(state.accuracy)}" else null,
        badgeColor = accuracyColor
    ) { padding ->
        if (!state.isAvailable) {
            SensorUnavailableView(
                sensorName = "Compass",
                explanation = "This device does not have a magnetometer or rotation vector sensor required to determine magnetic north.",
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Large heading display
            InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "MAGNETIC HEADING",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${String.format("%.0f", state.azimuthDegrees)}° ${state.cardinal}",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Pitch ${String.format("%+.1f°", state.pitchDegrees)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Roll ${String.format("%+.1f°", state.rollDegrees)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            CompassDial(
                azimuthDegrees = state.azimuthDegrees,
                pitchDegrees = state.pitchDegrees,
                rollDegrees = state.rollDegrees,
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .padding(vertical = 4.dp)
            )

            ToolControlBar(
                isHeld = state.isHeld,
                onToggleHold = vm::toggleHold
            )

            if (state.accuracy <= 1) {
                InstrumentCard(
                    borderColor = telemetry.warning.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Low magnetic accuracy detected. Move your phone in a smooth figure-8 motion away from metal objects or speakers to recalibrate.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = telemetry.warning,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            SensorHardwareFooter(
                info = null,
                fallbackLabel = "Source: ${state.sourceLabel.ifBlank { "Hardware Orientation Sensor" }}"
            )
        }
    }
}

@Composable
fun SpiritLevelScreen(
    sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate,
    onBack: () -> Unit
) {
    val vm: SpiritLevelViewModel = viewModel(
        factory = simpleViewModelFactory { SpiritLevelViewModel(sensorDataSource, samplingRate) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val telemetry = LocalTelemetryColors.current
    val haptic = LocalHapticFeedback.current
    var wasLevel by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLevel) {
        if (state.isLevel && !wasLevel && !state.isHeld) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        wasLevel = state.isLevel
    }

    ToolScaffold(
        title = "Spirit Level",
        onBack = onBack,
        badgeText = if (state.isLevel) "LEVEL" else if (state.isTared) "TARED" else null,
        badgeColor = if (state.isLevel) telemetry.positive else telemetry.accent
    ) { padding ->
        if (!state.isAvailable) {
            SensorUnavailableView(
                sensorName = "Spirit Level",
                explanation = "This device lacks a gravity or accelerometer sensor required to measure inclination.",
                modifier = Modifier.padding(padding)
            )
            return@ToolScaffold
        }

        val pitchStr = if (state.showGradePercent) {
            "${String.format("%+.1f", SensorMath.degreesToSlopePercent(state.pitchDeg))}%"
        } else {
            "${String.format("%+.1f", state.pitchDeg)}°"
        }
        val rollStr = if (state.showGradePercent) {
            "${String.format("%+.1f", SensorMath.degreesToSlopePercent(state.rollDeg))}%"
        } else {
            "${String.format("%+.1f", state.rollDeg)}°"
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            InstrumentCard(
                borderColor = if (state.isLevel) telemetry.positive else telemetry.cardBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "ROLL (LEFT/RIGHT)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = rollStr,
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (state.isLevel) telemetry.positive else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "PITCH (FRONT/BACK)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = pitchStr,
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (state.isLevel) telemetry.positive else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            BullseyeLevelCanvas(
                pitchDegrees = state.pitchDeg,
                rollDegrees = state.rollDeg,
                isLevel = state.isLevel,
                modifier = Modifier.fillMaxWidth(0.76f)
            )

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "HORIZONTAL AXIS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearLevelTube(
                    angleDegrees = state.rollDeg,
                    isLevel = kotlin.math.abs(state.rollDeg) <= 0.5f
                )
            }

            ToolControlBar(
                isHeld = state.isHeld,
                onToggleHold = vm::toggleHold,
                tareLabel = if (state.isTared) "Clear Zero" else "Zero Here",
                isTared = state.isTared,
                onTare = vm::toggleTare
            )

            OutlinedButton(
                onClick = vm::toggleUnit,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (state.showGradePercent) "Switch to Degrees (°)" else "Switch to Slope Grade (%)"
                )
            }

            Spacer(Modifier.height(2.dp))
            SensorHardwareFooter(info = state.sensorInfo)
        }
    }
}
