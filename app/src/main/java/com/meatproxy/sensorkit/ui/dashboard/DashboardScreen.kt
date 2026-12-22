package com.meatproxy.sensorkit.ui.dashboard

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.CompassCalibration
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.meatproxy.sensorkit.domain.model.PermissionRequirement
import com.meatproxy.sensorkit.domain.model.SensorTool
import com.meatproxy.sensorkit.domain.model.ToolAvailability
import com.meatproxy.sensorkit.domain.model.ToolCategory
import com.meatproxy.sensorkit.ui.components.InstrumentCard
import com.meatproxy.sensorkit.ui.theme.LocalTelemetryColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    availabilities: List<ToolAvailability>,
    totalHardwareSensors: Int,
    onSelectTool: (SensorTool) -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedCategory by rememberSaveable { mutableStateOf(ToolCategory.ALL) }
    val filtered = remember(availabilities, selectedCategory) {
        if (selectedCategory == ToolCategory.ALL) {
            availabilities
        } else {
            availabilities.filter { it.tool.category == selectedCategory }
        }
    }
    val readyCount = remember(availabilities) { availabilities.count { it.isAvailable } }
    val telemetry = LocalTelemetryColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "SensorKit",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = telemetry.positive.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, telemetry.positive.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WifiOff,
                                    contentDescription = null,
                                    tint = telemetry.positive,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "100% OFFLINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = telemetry.positive
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 24.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(2) }) {
                InstrumentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Select a sensor or tool",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "$readyCount of ${availabilities.size} toolkit modules ready • $totalHardwareSensors onboard hardware sensors detected. Powered solely by your phone's sensors.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ToolCategory.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.label) }
                        )
                    }
                }
            }

            items(filtered, key = { it.tool.name }) { item ->
                ToolGridCard(
                    availability = item,
                    onClick = { onSelectTool(item.tool) }
                )
            }
        }
    }
}

@Composable
private fun ToolGridCard(
    availability: ToolAvailability,
    onClick: () -> Unit
) {
    val telemetry = LocalTelemetryColors.current
    val tool = availability.tool
    val alpha = if (availability.isAvailable) 1f else 0.6f

    InstrumentCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alpha)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (availability.isAvailable) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Icon(
                        imageVector = toolIcon(tool),
                        contentDescription = null,
                        tint = if (availability.isAvailable) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .padding(9.dp)
                            .size(22.dp)
                    )
                }

                if (tool.permissionRequirement != PermissionRequirement.NONE) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = tool.permissionRequirement.label,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = tool.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = tool.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            Spacer(Modifier.height(10.dp))

            val statusColor = if (availability.isAvailable) telemetry.positive else telemetry.warning
            val statusLabel = if (availability.isAvailable) {
                if (tool.permissionRequirement == PermissionRequirement.NONE) {
                    "Ready"
                } else {
                    tool.permissionRequirement.label
                }
            } else {
                "Unavailable"
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = statusColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

private fun toolIcon(tool: SensorTool): ImageVector = when (tool) {
    SensorTool.COMPASS -> Icons.Outlined.Explore
    SensorTool.SPIRIT_LEVEL -> Icons.Outlined.Straighten
    SensorTool.ACCELEROMETER -> Icons.Outlined.Speed
    SensorTool.GYROSCOPE -> Icons.Outlined.ScreenRotation
    SensorTool.STEP_COUNTER -> Icons.Outlined.DirectionsWalk
    SensorTool.LIGHT_METER -> Icons.Outlined.LightMode
    SensorTool.BAROMETER -> Icons.Outlined.Air
    SensorTool.PROXIMITY -> Icons.Outlined.Sensors
    SensorTool.ENVIRONMENT -> Icons.Outlined.Thermostat
    SensorTool.SOUND_METER -> Icons.Outlined.GraphicEq
    SensorTool.MAGNETOMETER -> Icons.Outlined.CompassCalibration
    SensorTool.OFFLINE_GPS -> Icons.Outlined.SatelliteAlt
    SensorTool.RAW_INSPECTOR -> Icons.Outlined.DeveloperBoard
}
