package com.meatproxy.sensorkit.domain.math

/**
 * Immutable snapshot of rolling statistics for a single numeric telemetry stream.
 */
data class RollingStatsSnapshot(
    val min: Float? = null,
    val max: Float? = null,
    val average: Float? = null,
    val sampleCount: Long = 0L,
    val history: List<Float> = emptyList()
)

/**
 * Bounded-memory rolling statistics tracker with a fixed-capacity ring buffer for live charts.
 */
class RollingStats(private val maxHistorySize: Int = 90) {
    private var minVal: Float = Float.POSITIVE_INFINITY
    private var maxVal: Float = Float.NEGATIVE_INFINITY
    private var sum: Double = 0.0
    private var count: Long = 0L
    private val buffer = ArrayDeque<Float>(maxHistorySize + 1)

    fun record(value: Float): RollingStatsSnapshot {
        if (!value.isFinite()) return snapshot()
        if (value < minVal) minVal = value
        if (value > maxVal) maxVal = value
        sum += value.toDouble()
        count += 1L
        if (buffer.size >= maxHistorySize) {
            buffer.removeFirst()
        }
        buffer.addLast(value)
        return snapshot()
    }

    fun reset(): RollingStatsSnapshot {
        minVal = Float.POSITIVE_INFINITY
        maxVal = Float.NEGATIVE_INFINITY
        sum = 0.0
        count = 0L
        buffer.clear()
        return snapshot()
    }

    fun snapshot(): RollingStatsSnapshot {
        if (count == 0L) return RollingStatsSnapshot()
        return RollingStatsSnapshot(
            min = minVal,
            max = maxVal,
            average = (sum / count.toDouble()).toFloat(),
            sampleCount = count,
            history = buffer.toList()
        )
    }
}

/**
 * Bounded 3-axis sample history for multi-channel live waveform plots.
 */
class MultiAxisHistory(private val maxHistorySize: Int = 90) {
    private val xBuf = ArrayDeque<Float>(maxHistorySize + 1)
    private val yBuf = ArrayDeque<Float>(maxHistorySize + 1)
    private val zBuf = ArrayDeque<Float>(maxHistorySize + 1)

    fun record(x: Float, y: Float, z: Float): Triple<List<Float>, List<Float>, List<Float>> {
        append(xBuf, x)
        append(yBuf, y)
        append(zBuf, z)
        return snapshot()
    }

    fun reset(): Triple<List<Float>, List<Float>, List<Float>> {
        xBuf.clear()
        yBuf.clear()
        zBuf.clear()
        return snapshot()
    }

    fun snapshot(): Triple<List<Float>, List<Float>, List<Float>> {
        return Triple(xBuf.toList(), yBuf.toList(), zBuf.toList())
    }

    private fun append(queue: ArrayDeque<Float>, value: Float) {
        if (!value.isFinite()) return
        if (queue.size >= maxHistorySize) queue.removeFirst()
        queue.addLast(value)
    }
}
