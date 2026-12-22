package com.meatproxy.sensorkit.domain.model

data class HardwareSensorInfo(
    val id: String,
    val name: String,
    val type: Int,
    val typeName: String,
    val vendor: String,
    val version: Int,
    val maxRange: Float,
    val resolution: Float,
    val powerMa: Float,
    val minDelayUs: Int,
    val maxDelayUs: Int,
    val isWakeUp: Boolean
)

data class SensorReading(
    val values: FloatArray,
    val accuracy: Int,
    val timestampNanos: Long
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SensorReading) return false
        return values.contentEquals(other.values) &&
            accuracy == other.accuracy &&
            timestampNanos == other.timestampNanos
    }

    override fun hashCode(): Int {
        var result = values.contentHashCode()
        result = 31 * result + accuracy
        result = 31 * result + timestampNanos.hashCode()
        return result
    }
}

data class OrientationReading(
    val azimuthDegrees: Float,
    val pitchDegrees: Float,
    val rollDegrees: Float,
    val accuracy: Int,
    val sourceLabel: String
)

data class AudioLevelSample(
    val decibels: Float,
    val rmsAmplitude: Float,
    val peakAmplitude: Float,
    val timestampMs: Long
)

enum class GnssConstellation(val label: String) {
    GPS("GPS"),
    GLONASS("GLONASS"),
    GALILEO("Galileo"),
    BEIDOU("BeiDou"),
    QZSS("QZSS"),
    IRNSS("NavIC"),
    SBAS("SBAS"),
    OTHER("Other")
}

data class SatelliteSummary(
    val totalInView: Int = 0,
    val totalUsedInFix: Int = 0,
    val byConstellation: Map<GnssConstellation, Pair<Int, Int>> = emptyMap(),
    val averageCn0DbHz: Float = 0f
)

data class GnssSnapshot(
    val isProviderEnabled: Boolean = true,
    val hasFix: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val altitudeMeters: Double? = null,
    val speedMps: Float? = null,
    val bearingDegrees: Float? = null,
    val accuracyMeters: Float? = null,
    val fixTimestampMs: Long? = null,
    val satellites: SatelliteSummary = SatelliteSummary()
)
