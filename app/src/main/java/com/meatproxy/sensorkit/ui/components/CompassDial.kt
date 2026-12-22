package com.meatproxy.sensorkit.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.meatproxy.sensorkit.ui.theme.LocalTelemetryColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CompassDial(
    azimuthDegrees: Float,
    pitchDegrees: Float,
    rollDegrees: Float,
    modifier: Modifier = Modifier
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainerLow
    val telemetry = LocalTelemetryColors.current

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f - 16.dp.toPx()

        // Dial background circle
        drawCircle(
            color = surfaceContainer,
            radius = radius,
            center = center
        )
        drawCircle(
            color = outline,
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )

        // Fixed top lubber triangle indicating device heading
        val lubberPath = Path().apply {
            moveTo(center.x, center.y - radius - 10.dp.toPx())
            lineTo(center.x - 7.dp.toPx(), center.y - radius + 3.dp.toPx())
            lineTo(center.x + 7.dp.toPx(), center.y - radius + 3.dp.toPx())
            close()
        }
        drawPath(lubberPath, color = telemetry.accent)

        // Rotating rose (rotates opposite to azimuth so North points to magnetic north)
        rotate(degrees = -azimuthDegrees, pivot = center) {
            for (deg in 0 until 360 step 5) {
                val rad = Math.toRadians((deg - 90).toDouble())
                val isCardinal = deg % 90 == 0
                val isMajor = deg % 30 == 0
                val tickLength = when {
                    isCardinal -> 16.dp.toPx()
                    isMajor -> 11.dp.toPx()
                    else -> 6.dp.toPx()
                }
                val outer = radius - 6.dp.toPx()
                val inner = outer - tickLength
                val start = Offset(
                    center.x + (inner * cos(rad)).toFloat(),
                    center.y + (inner * sin(rad)).toFloat()
                )
                val end = Offset(
                    center.x + (outer * cos(rad)).toFloat(),
                    center.y + (outer * sin(rad)).toFloat()
                )
                val tickColor = when {
                    deg == 0 -> telemetry.danger
                    isCardinal -> onSurface
                    isMajor -> onSurfaceVariant
                    else -> outline
                }
                drawLine(
                    color = tickColor,
                    start = start,
                    end = end,
                    strokeWidth = if (isCardinal) 2.8.dp.toPx() else if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Cardinal letters N, E, S, W
            val labelRadius = radius - 38.dp.toPx()
            val cardinals = listOf(0 to "N", 90 to "E", 180 to "S", 270 to "W")
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = 18.dp.toPx()
                isFakeBoldText = true
            }
            cardinals.forEach { (deg, label) ->
                val rad = Math.toRadians((deg - 90).toDouble())
                val x = center.x + (labelRadius * cos(rad)).toFloat()
                val y = center.y + (labelRadius * sin(rad)).toFloat() + 6.dp.toPx()
                paint.color = if (deg == 0) telemetry.danger.toArgb() else onSurface.toArgb()
                drawContext.canvas.nativeCanvas.drawText(label, x, y, paint)
            }

            // Subtle North pointer triangle inside rose
            val northNeedle = Path().apply {
                moveTo(center.x, center.y - radius * 0.42f)
                lineTo(center.x - 8.dp.toPx(), center.y)
                lineTo(center.x + 8.dp.toPx(), center.y)
                close()
            }
            val southNeedle = Path().apply {
                moveTo(center.x, center.y + radius * 0.42f)
                lineTo(center.x - 8.dp.toPx(), center.y)
                lineTo(center.x + 8.dp.toPx(), center.y)
                close()
            }
            drawPath(northNeedle, color = telemetry.danger.copy(alpha = 0.85f))
            drawPath(southNeedle, color = onSurfaceVariant.copy(alpha = 0.45f))
        }

        // Center tilt indicator bubble (helps user hold device level for accurate reading)
        val innerRing = radius * 0.22f
        drawCircle(
            color = outline.copy(alpha = 0.7f),
            radius = innerRing,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )
        val clampedRoll = (rollDegrees / 45f).coerceIn(-1f, 1f)
        val clampedPitch = (pitchDegrees / 45f).coerceIn(-1f, 1f)
        val bubbleOffset = Offset(
            center.x + clampedRoll * (innerRing * 0.8f),
            center.y - clampedPitch * (innerRing * 0.8f)
        )
        drawCircle(
            color = Color(0xFF22D3EE).copy(alpha = 0.9f),
            radius = 5.dp.toPx(),
            center = bubbleOffset
        )
    }
}
