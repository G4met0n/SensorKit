package com.meatproxy.sensorkit.domain.math

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tan

object SensorMath {

    const val STANDARD_SEA_LEVEL_PRESSURE_HPA = 1013.25f
    const val STANDARD_GRAVITY_MPS2 = 9.80665f
    const val EARTH_MAGNETIC_TYPICAL_MIN_UT = 25f
    const val EARTH_MAGNETIC_TYPICAL_MAX_UT = 65f

    private val CARDINAL_16 = arrayOf(
        "N", "NNE", "NE", "ENE",
        "E", "ESE", "SE", "SSE",
        "S", "SSW", "SW", "WSW",
        "W", "WNW", "NW", "NNW"
    )

    fun lowPassFilter(previous: Float, current: Float, alpha: Float = 0.2f): Float {
        val clampedAlpha = alpha.coerceIn(0f, 1f)
        return previous + clampedAlpha * (current - previous)
    }

    fun normalizeDegrees(degrees: Float): Float {
        val mod = degrees % 360f
        return if (mod < 0f) mod + 360f else mod
    }

    /**
     * Circular low-pass smoothing across the 0° / 360° boundary so the compass needle
     * always takes the shortest angular path without snapping backwards.
     */
    fun smoothAzimuthDegrees(previous: Float, current: Float, alpha: Float = 0.18f): Float {
        val prevNorm = normalizeDegrees(previous)
        val currNorm = normalizeDegrees(current)
        var delta = currNorm - prevNorm
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return normalizeDegrees(prevNorm + alpha.coerceIn(0f, 1f) * delta)
    }

    fun azimuthToCardinal(degrees: Float): String {
        val norm = normalizeDegrees(degrees)
        val index = (((norm + 11.25f) % 360f) / 22.5f).toInt().coerceIn(0, 15)
        return CARDINAL_16[index]
    }

    fun vectorMagnitude(x: Float, y: Float, z: Float): Float {
        return sqrt((x * x + y * y + z * z).toDouble()).toFloat()
    }

    /**
     * Computes roll (left/right tilt) and pitch (front/back tilt) in degrees from gravity
     * or accelerometer components (m/s²). Flat face-up produces (0°, 0°).
     */
    fun computeTiltDegrees(gx: Float, gy: Float, gz: Float): Pair<Float, Float> {
        val pitchRad = atan2(gy.toDouble(), sqrt((gx * gx + gz * gz).toDouble()))
        val rollRad = atan2((-gx).toDouble(), sqrt((gy * gy + gz * gz).toDouble()))
        val pitchDeg = Math.toDegrees(pitchRad).toFloat()
        val rollDeg = Math.toDegrees(rollRad).toFloat()
        return pitchDeg to rollDeg
    }

    fun degreesToSlopePercent(degrees: Float): Float {
        val clamped = degrees.coerceIn(-89f, 89f)
        return (tan(Math.toRadians(clamped.toDouble())) * 100.0).toFloat()
    }

    fun isLevel(pitchDeg: Float, rollDeg: Float, toleranceDeg: Float = 0.5f): Boolean {
        return abs(pitchDeg) <= toleranceDeg && abs(rollDeg) <= toleranceDeg
    }

    /**
     * International barometric formula (same physical model as SensorManager.getAltitude):
     * h = 44330 * (1 - (P / P0)^(1 / 5.255))
     */
    fun pressureToAltitudeMeters(
        pressureHpa: Float,
        seaLevelPressureHpa: Float = STANDARD_SEA_LEVEL_PRESSURE_HPA
    ): Float {
        if (pressureHpa <= 0f || seaLevelPressureHpa <= 0f) return 0f
        val ratio = (pressureHpa / seaLevelPressureHpa).toDouble()
        return (44330.0 * (1.0 - ratio.pow(1.0 / 5.255))).toFloat()
    }

    /**
     * Converts a 16-bit PCM buffer into an approximate SPL decibel reading (0..120 dB)
     * plus normalized RMS and peak amplitude (0..1).
     */
    fun pcmToDecibels(
        samples: ShortArray,
        sampleCount: Int = samples.size,
        calibrationOffsetDb: Float = 0f
    ): Triple<Float, Float, Float> {
        if (sampleCount <= 0 || samples.isEmpty()) return Triple(0f, 0f, 0f)
        val count = sampleCount.coerceAtMost(samples.size)
        var sumSquares = 0.0
        var peak = 0
        for (i in 0 until count) {
            val s = samples[i].toInt()
            val absVal = abs(s)
            if (absVal > peak) peak = absVal
            sumSquares += s.toDouble() * s.toDouble()
        }
        val rmsRaw = sqrt(sumSquares / count)
        val rmsNorm = (rmsRaw / Short.MAX_VALUE.toDouble()).toFloat().coerceIn(0f, 1f)
        val peakNorm = (peak / Short.MAX_VALUE.toDouble()).toFloat().coerceIn(0f, 1f)
        // Map full-scale 16-bit RMS (~0 dBFS) near ~96 dB SPL baseline before user offset
        val dbfs = if (rmsRaw <= 1.0) -90.0 else 20.0 * log10(rmsRaw / Short.MAX_VALUE.toDouble())
        val splApprox = (dbfs + 96.0 + calibrationOffsetDb.toDouble()).toFloat().coerceIn(0f, 130f)
        return Triple(splApprox, rmsNorm, peakNorm)
    }

    fun classifyNoiseLevel(db: Float): String = when {
        db < 30f -> "Quiet / Whisper"
        db < 50f -> "Quiet Room"
        db < 65f -> "Conversation"
        db < 80f -> "Busy Street"
        db < 95f -> "Loud Machinery"
        else -> "Very Loud / Caution"
    }

    fun classifyLightLevel(lux: Float): String = when {
        lux < 1f -> "Pitch Dark"
        lux < 20f -> "Dim / Nightlight"
        lux < 150f -> "Cozy Indoor"
        lux < 500f -> "Office / Workspace"
        lux < 2_500f -> "Overcast / Bright Shade"
        lux < 25_000f -> "Daylight Outdoors"
        else -> "Direct Sunlight"
    }

    fun classifyMagneticField(microTesla: Float): String = when {
        microTesla < EARTH_MAGNETIC_TYPICAL_MIN_UT -> "Low / Shielded Field"
        microTesla <= EARTH_MAGNETIC_TYPICAL_MAX_UT -> "Normal Earth Field"
        microTesla <= 110f -> "Elevated — Metal Nearby"
        microTesla <= 200f -> "Strong Anomaly Detected"
        else -> "Very Strong Magnetic Source"
    }

    /**
     * Magnus-Tetens approximation for dew point (°C) given ambient temperature (°C)
     * and relative humidity (%).
     */
    fun computeDewPointCelsius(tempCelsius: Float, relativeHumidityPercent: Float): Float? {
        if (relativeHumidityPercent <= 0f || relativeHumidityPercent > 100f) return null
        val a = 17.625
        val b = 243.04
        val rh = relativeHumidityPercent.toDouble()
        val t = tempCelsius.toDouble()
        val gamma = ln(rh / 100.0) + (a * t) / (b + t)
        val dewPoint = (b * gamma) / (a - gamma)
        return dewPoint.toFloat()
    }

    fun formatCoordinateDms(value: Double, isLatitude: Boolean): String {
        val hemisphere = when {
            isLatitude && value >= 0 -> "N"
            isLatitude -> "S"
            value >= 0 -> "E"
            else -> "W"
        }
        val absVal = abs(value)
        val degrees = floor(absVal).toInt()
        val minutesFull = (absVal - degrees) * 60.0
        val minutes = floor(minutesFull).toInt()
        val seconds = (minutesFull - minutes) * 60.0
        return String.format("%d° %02d' %04.1f\" %s", degrees, minutes, seconds, hemisphere)
    }

    fun sensorAccuracyLabel(accuracy: Int): String = when (accuracy) {
        3 -> "High"
        2 -> "Medium"
        1 -> "Low (Calibrate)"
        0 -> "Unreliable"
        else -> "Unknown"
    }
}
