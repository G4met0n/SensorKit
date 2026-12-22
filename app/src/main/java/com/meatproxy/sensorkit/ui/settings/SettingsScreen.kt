package com.meatproxy.sensorkit.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.meatproxy.sensorkit.BuildConfig
import com.meatproxy.sensorkit.domain.model.AppPreferences
import com.meatproxy.sensorkit.domain.model.AppThemeMode
import com.meatproxy.sensorkit.domain.model.SamplingRate
import com.meatproxy.sensorkit.domain.model.UnitSystem
import com.meatproxy.sensorkit.ui.components.InstrumentCard
import com.meatproxy.sensorkit.ui.components.ToolScaffold
import com.meatproxy.sensorkit.ui.theme.LocalTelemetryColors

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectUnitSystem: (UnitSystem) -> Unit,
    onSelectSamplingRate: (SamplingRate) -> Unit,
    onBack: () -> Unit
) {
    val telemetry = LocalTelemetryColors.current

    ToolScaffold(
        title = "Settings",
        onBack = onBack
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Theme Mode Section (White / Black / AMOLED)
            item {
                SectionHeader("Appearance")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        ThemeSwatchCard(
                            mode = mode,
                            selected = preferences.themeMode == mode,
                            onClick = { onSelectTheme(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Unit System Section
            item {
                SectionHeader("Measurement Units")
                Spacer(Modifier.height(8.dp))
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            UnitSystem.entries.forEachIndexed { index, system ->
                                SegmentedButton(
                                    selected = preferences.unitSystem == system,
                                    onClick = { onSelectUnitSystem(system) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = UnitSystem.entries.size
                                    )
                                ) {
                                    Text(system.label)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (preferences.unitSystem == UnitSystem.METRIC) {
                                "Metric: m, km/h, hPa, lx, °C, cm, µT, m/s²"
                            } else {
                                "Imperial: ft, mph, inHg, fc, °F, in, mG, g"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Sampling Rate Section
            item {
                SectionHeader("Sensor Sampling Rate")
                Spacer(Modifier.height(8.dp))
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        SamplingRate.entries.forEach { rate ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectSamplingRate(rate) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = preferences.samplingRate == rate,
                                    onClick = { onSelectSamplingRate(rate) }
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = rate.label,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = rate.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // About & Version Info Section
            item {
                SectionHeader("About SensorKit")
                Spacer(Modifier.height(8.dp))
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AboutRow(
                            label = "Version",
                            value = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                        )
                        AboutRow(
                            label = "Package",
                            value = BuildConfig.APPLICATION_ID
                        )
                        AboutRow(
                            label = "Network Access",
                            value = "None (Zero Internet Permission)",
                            valueColor = telemetry.positive
                        )
                        Spacer(Modifier.height(2.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = telemetry.positive.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, telemetry.positive.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = telemetry.positive,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "100% Offline Privacy: All measurements are computed directly from your phone's hardware sensors. Optional permissions (Microphone, GPS, Activity) are only requested when you open their respective tool.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun ThemeSwatchCard(
    mode: AppThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bgColor, fgColor, accentColor) = when (mode) {
        AppThemeMode.WHITE -> Triple(Color(0xFFFFFFFF), Color(0xFF0F172A), Color(0xFF0284C7))
        AppThemeMode.BLACK -> Triple(Color(0xFF141920), Color(0xFFF1F5F9), Color(0xFF22D3EE))
        AppThemeMode.AMOLED -> Triple(Color(0xFF000000), Color(0xFFFFFFFF), Color(0xFF22D3EE))
    }

    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        LocalTelemetryColors.current.cardBorder
    }

    InstrumentCard(
        borderColor = borderColor,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(bgColor)
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) accentColor else Color(0xFF64748B),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(fgColor.copy(alpha = 0.7f))
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = mode.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
            Text(
                text = when (mode) {
                    AppThemeMode.WHITE -> "Light"
                    AppThemeMode.BLACK -> "Dark"
                    AppThemeMode.AMOLED -> "Pure #000"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AboutRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = valueColor
        )
    }
}
