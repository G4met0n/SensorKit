package com.meatproxy.sensorkit.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.meatproxy.sensorkit.ui.theme.LocalTelemetryColors
import kotlin.math.hypot

@Composable
fun BullseyeLevelCanvas(
    pitchDegrees: Float,
    rollDegrees: Float,
    isLevel: Boolean,
    modifier: Modifier = Modifier
) {
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val outline = MaterialTheme.colorScheme.outline
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val telemetry = LocalTelemetryColors.current
    val activeColor = if (isLevel) telemetry.positive else telemetry.accent

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f - 12.dp.toPx()

        // Outer glass housing
        drawCircle(color = surface, radius = radius, center = center)
        drawCircle(
            color = if (isLevel) telemetry.positive else outline,
            radius = radius,
            center = center,
            style = Stroke(width = if (isLevel) 3.dp.toPx() else 2.dp.toPx())
        )

        // Concentric target rings
        drawCircle(
            color = outline.copy(alpha = 0.55f),
            radius = radius * 0.66f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = outline.copy(alpha = 0.7f),
            radius = radius * 0.33f,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )
        // Crosshairs
        drawLine(
            color = outline.copy(alpha = 0.5f),
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = outline.copy(alpha = 0.5f),
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 1.dp.toPx()
        )

        // Bubble position (clamped smoothly inside outer circle)
        val maxTilt = 35f
        var nx = (rollDegrees / maxTilt)
        var ny = (-pitchDegrees / maxTilt)
        val dist = hypot(nx, ny)
        if (dist > 1f) {
            nx /= dist
            ny /= dist
        }
        val bubbleRadius = radius * 0.16f
        val maxOffset = radius - bubbleRadius - 6.dp.toPx()
        val bubbleCenter = Offset(
            x = center.x + nx * maxOffset,
            y = center.y + ny * maxOffset
        )

        // Outer glow + bubble core
        drawCircle(
            color = activeColor.copy(alpha = 0.25f),
            radius = bubbleRadius * 1.25f,
            center = bubbleCenter
        )
        drawCircle(
            color = activeColor,
            radius = bubbleRadius,
            center = bubbleCenter
        )
        // Specular highlight
        drawCircle(
            color = onPrimary.copy(alpha = 0.45f),
            radius = bubbleRadius * 0.3f,
            center = Offset(bubbleCenter.x - bubbleRadius * 0.3f, bubbleCenter.y - bubbleRadius * 0.3f)
        )

        // Center target bullseye ring drawn over bubble
        drawCircle(
            color = if (isLevel) telemetry.positive else outline,
            radius = bubbleRadius * 1.12f,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

@Composable
fun LinearLevelTube(
    angleDegrees: Float,
    isLevel: Boolean,
    modifier: Modifier = Modifier
) {
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val outline = MaterialTheme.colorScheme.outline
    val telemetry = LocalTelemetryColors.current
    val activeColor = if (isLevel) telemetry.positive else telemetry.accent

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        val corner = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = surface,
            size = size,
            cornerRadius = corner
        )
        drawRoundRect(
            color = if (isLevel) telemetry.positive else outline,
            size = size,
            cornerRadius = corner,
            style = Stroke(width = 1.8.dp.toPx())
        )

        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val bubbleWidth = 44.dp.toPx()
        val bubbleHeight = size.height - 12.dp.toPx()
        val maxTravel = (size.width - bubbleWidth - 16.dp.toPx()) / 2f
        val norm = (angleDegrees / 45f).coerceIn(-1f, 1f)
        val bubbleX = centerX + norm * maxTravel - bubbleWidth / 2f

        drawRoundRect(
            color = activeColor,
            topLeft = Offset(bubbleX, 6.dp.toPx()),
            size = Size(bubbleWidth, bubbleHeight),
            cornerRadius = CornerRadius(bubbleHeight / 2f, bubbleHeight / 2f)
        )

        // Center calibration tick marks
        val markHalf = bubbleWidth / 2f + 4.dp.toPx()
        drawLine(
            color = outline,
            start = Offset(centerX - markHalf, 4.dp.toPx()),
            end = Offset(centerX - markHalf, size.height - 4.dp.toPx()),
            strokeWidth = 2.dp.toPx()
        )
        drawLine(
            color = outline,
            start = Offset(centerX + markHalf, 4.dp.toPx()),
            end = Offset(centerX + markHalf, size.height - 4.dp.toPx()),
            strokeWidth = 2.dp.toPx()
        )
    }
}
