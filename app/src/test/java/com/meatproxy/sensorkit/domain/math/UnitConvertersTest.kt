package com.meatproxy.sensorkit.domain.math

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitConvertersTest {

    @Test
    fun conversions_matchPhysicalConstants() {
        assertEquals(9.2903f, UnitConverters.luxToFootCandles(100f), 0.001f)
        assertEquals(29.921f, UnitConverters.hpaToInHg(1013.25f), 0.01f)
        assertEquals(760.0f, UnitConverters.hpaToMmHg(1013.25f), 0.1f)
        assertEquals(328.084f, UnitConverters.metersToFeet(100f), 0.05f)
        assertEquals(36f, UnitConverters.mpsToKmh(10f), 0.01f)
        assertEquals(22.369f, UnitConverters.mpsToMph(10f), 0.01f)
        assertEquals(500f, UnitConverters.microTeslaToMilliGauss(50f), 0.01f)
        assertEquals(1f, UnitConverters.mps2ToG(SensorMath.STANDARD_GRAVITY_MPS2), 0.001f)
        assertEquals(180f, UnitConverters.radToDeg(Math.PI.toFloat()), 0.05f)
        assertEquals(32f, UnitConverters.celsiusToFahrenheit(0f), 0.01f)
        assertEquals(212f, UnitConverters.celsiusToFahrenheit(100f), 0.01f)
        assertEquals(1f, UnitConverters.cmToInches(2.54f), 0.001f)
    }
}
