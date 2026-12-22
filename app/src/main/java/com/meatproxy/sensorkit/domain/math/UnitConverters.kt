package com.meatproxy.sensorkit.domain.math

object UnitConverters {

    fun luxToFootCandles(lux: Float): Float = lux * 0.09290304f

    fun hpaToInHg(hpa: Float): Float = hpa * 0.029529983f

    fun hpaToMmHg(hpa: Float): Float = hpa * 0.75006168f

    fun metersToFeet(meters: Float): Float = meters * 3.2808399f

    fun metersToFeet(meters: Double): Double = meters * 3.2808399

    fun mpsToKmh(mps: Float): Float = mps * 3.6f

    fun mpsToMph(mps: Float): Float = mps * 2.2369363f

    fun microTeslaToMilliGauss(microTesla: Float): Float = microTesla * 10f

    fun mps2ToG(mps2: Float): Float = mps2 / SensorMath.STANDARD_GRAVITY_MPS2

    fun radToDeg(radPerSec: Float): Float = Math.toDegrees(radPerSec.toDouble()).toFloat()

    fun celsiusToFahrenheit(celsius: Float): Float = celsius * 9f / 5f + 32f

    fun cmToInches(cm: Float): Float = cm / 2.54f
}
