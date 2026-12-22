package com.meatproxy.sensorkit.domain.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RollingStatsTest {

    @Test
    fun record_tracksMinAvgMaxAndRingBufferCap() {
        val stats = RollingStats(maxHistorySize = 3)
        stats.record(10f)
        stats.record(20f)
        stats.record(30f)
        val snap = stats.record(40f)

        assertEquals(10f, snap.min!!, 0.001f)
        assertEquals(40f, snap.max!!, 0.001f)
        assertEquals(25f, snap.average!!, 0.001f)
        assertEquals(4L, snap.sampleCount)
        assertEquals(listOf(20f, 30f, 40f), snap.history)
    }

    @Test
    fun reset_clearsAllStatsAndHistory() {
        val stats = RollingStats(maxHistorySize = 5)
        stats.record(5f)
        stats.record(15f)
        val cleared = stats.reset()

        assertNull(cleared.min)
        assertNull(cleared.max)
        assertNull(cleared.average)
        assertEquals(0L, cleared.sampleCount)
        assertEquals(emptyList<Float>(), cleared.history)
    }

    @Test
    fun multiAxisHistory_respectsCapacity() {
        val history = MultiAxisHistory(maxHistorySize = 2)
        history.record(1f, 2f, 3f)
        history.record(4f, 5f, 6f)
        val (xs, ys, zs) = history.record(7f, 8f, 9f)
        assertEquals(listOf(4f, 7f), xs)
        assertEquals(listOf(5f, 8f), ys)
        assertEquals(listOf(6f, 9f), zs)
    }
}
