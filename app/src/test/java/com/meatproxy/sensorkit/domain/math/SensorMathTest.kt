package com.meatproxy.sensorkit.domain.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SensorMathTest {

    @Test
    fun smoothAzimuthDegrees_wrapsAcrossNorthBoundary() {
        val smoothedUp = SensorMath.smoothAzimuthDegrees(358f, 2f, alpha = 0.5f)
        assertTrue("Expected ~0°, got $smoothedUp", smoothedUp <= 0.1f || smoothedUp >= 359.9f)

        val smoothedDown = SensorMath.smoothAzimuthDegrees(2f, 358f, alpha = 0.5f)
        assertTrue("Expected ~0°, got $smoothedDown", smoothedDown <= 0.1f || smoothedDown >= 359.9f)
    }

    @Test
    fun azimuthToCardinal_mapsPrimaryAndIntercardinalDirections() {
        assertEquals("N", SensorMath.azimuthToCardinal(0f))
        assertEquals("N", SensorMath.azimuthToCardinal(359f))
        assertEquals("NE", SensorMath.azimuthToCardinal(45f))
        assertEquals("E", SensorMath.azimuthToCardinal(90f))
        assertEquals("SE", SensorMath.azimuthToCardinal(135f))
        assertEquals("S", SensorMath.azimuthToCardinal(180f))
        assertEquals("SW", SensorMath.azimuthToCardinal(225f))
        assertEquals("W", SensorMath.azimuthToCardinal(270f))
        assertEquals("NW", SensorMath.azimuthToCardinal(315f))
    }

    @Test
    fun computeTiltDegrees_flatFaceUpIsZero() {
        val (pitch, roll) = SensorMath.computeTiltDegrees(0f, 0f, 9.81f)
        assertEquals(0f, pitch, 0.01f)
        assertEquals(0f, roll, 0.01f)
        assertTrue(SensorMath.isLevel(pitch, roll))
    }

    @Test
    fun computeTiltDegrees_detects45DegreeRollAndSlope() {
        val (pitch, roll) = SensorMath.computeTiltDegrees(-9.81f, 0f, 9.81f)
        assertEquals(0f, pitch, 0.1f)
        assertEquals(45f, roll, 0.1f)
        assertEquals(100f, SensorMath.degreesToSlopePercent(roll), 0.5f)
        assertFalse(SensorMath.isLevel(pitch, roll))
    }

    @Test
    fun vectorMagnitude_matchesPythagorean3D() {
        assertEquals(13f, SensorMath.vectorMagnitude(3f, 4f, 12f), 0.001f)
    }

    @Test
    fun pressureToAltitudeMeters_standardSeaLevelIsZero() {
        val alt = SensorMath.pressureToAltitudeMeters(1013.25f, 1013.25f)
        assertEquals(0f, alt, 0.05f)

        // Lower pressure -> higher altitude (~1000 m around ~898.7 hPa)
        val highAlt = SensorMath.pressureToAltitudeMeters(898.75f, 1013.25f)
        assertTrue("Expected ~1000m, got $highAlt", abs(highAlt - 1000f) < 15f)
    }

    @Test
    fun pcmToDecibels_silentAndFullScaleSignals() {
        val silence = ShortArray(256) { 0 }
        val (silentDb, silentRms, silentPeak) = SensorMath.pcmToDecibels(silence)
        assertTrue("Silence dB should be very low, got $silentDb", silentDb < 10f)
        assertEquals(0f, silentRms, 0.0001f)
        assertEquals(0f, silentPeak, 0.0001f)

        val loud = ShortArray(256) { if (it % 2 == 0) 20000 else -20000 }
        val (loudDb, loudRms, _) = SensorMath.pcmToDecibels(loud)
        assertTrue("Loud dB should be high, got $loudDb", loudDb > 85f)
        assertTrue(loudRms > 0.5f)
    }

    @Test
    fun computeDewPointCelsius_matchesMagnusFormula() {
        val dew = SensorMath.computeDewPointCelsius(20f, 50f)
        assertNotNull(dew)
        assertEquals(9.3f, dew!!, 0.3f)

        // Invalid humidity bounds return null
        assertNull(SensorMath.computeDewPointCelsius(20f, 0f))
        assertNull(SensorMath.computeDewPointCelsius(20f, 105f))
    }

    @Test
    fun formatCoordinateDms_formatsHemispheresAccurately() {
        assertEquals("35° 40' 34.3\" N", SensorMath.formatCoordinateDms(35.6762, isLatitude = true))
        assertEquals("139° 39' 01.1\" E", SensorMath.formatCoordinateDms(139.6503, isLatitude = false))
        assertEquals("33° 52' 07.7\" S", SensorMath.formatCoordinateDms(-33.8688, isLatitude = true))
        assertEquals("122° 25' 09.8\" W", SensorMath.formatCoordinateDms(-122.4194, isLatitude = false))
    }
}
