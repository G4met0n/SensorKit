package com.meatproxy.sensorkit.data.sensor

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.meatproxy.sensorkit.domain.math.SensorMath
import com.meatproxy.sensorkit.domain.model.HardwareSensorInfo
import com.meatproxy.sensorkit.domain.model.OrientationReading
import com.meatproxy.sensorkit.domain.model.SensorReading
import com.meatproxy.sensorkit.domain.model.SensorTool
import com.meatproxy.sensorkit.domain.model.ToolAvailability
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AndroidSensorDataSource(
    private val context: Context
) : SensorDataSource {

    private val sensorManager: SensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val allSensors: List<Sensor>
        get() = sensorManager.getSensorList(Sensor.TYPE_ALL).orEmpty()

    override fun getAllHardwareSensors(): List<HardwareSensorInfo> {
        return allSensors.mapIndexed { index, sensor -> sensor.toHardwareInfo(index) }
    }

    override fun getPrimarySensorInfo(sensorType: Int): HardwareSensorInfo? {
        val sensor = sensorManager.getDefaultSensor(sensorType) ?: return null
        return sensor.toHardwareInfo(0)
    }

    override fun hasSensor(sensorType: Int): Boolean {
        return sensorManager.getDefaultSensor(sensorType) != null
    }

    override fun hasMicrophone(): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
    }

    override fun hasGpsHardware(): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)
    }

    override fun getToolAvailabilities(): List<ToolAvailability> {
        val total = allSensors.size
        val hasMic = hasMicrophone()
        val hasGps = hasGpsHardware()
        return SensorTool.entries.map { tool ->
            resolveToolAvailability(
                tool = tool,
                hasSensor = ::hasSensor,
                sensorName = { type -> sensorManager.getDefaultSensor(type)?.name },
                hasMicrophone = hasMic,
                hasGpsHardware = hasGps,
                totalHardwareSensors = total
            )
        }
    }

    override fun observeSensor(sensorType: Int, samplingDelay: Int): Flow<SensorReading> {
        val sensor = sensorManager.getDefaultSensor(sensorType)
        return observeConcreteSensor(sensor, samplingDelay)
    }

    override fun observeHardwareSensor(sensorId: String, samplingDelay: Int): Flow<SensorReading> {
        val sensor = allSensors.withIndex().firstOrNull { (index, s) ->
            buildSensorId(s, index) == sensorId
        }?.value
        return observeConcreteSensor(sensor, samplingDelay)
    }

    private fun observeConcreteSensor(sensor: Sensor?, samplingDelay: Int): Flow<SensorReading> =
        callbackFlow {
            if (sensor == null) {
                close()
                return@callbackFlow
            }
            var latestAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    latestAccuracy = event.accuracy
                    trySend(
                        SensorReading(
                            values = event.values.copyOf(),
                            accuracy = event.accuracy,
                            timestampNanos = event.timestamp
                        )
                    )
                }

                override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {
                    latestAccuracy = accuracy
                }
            }
            sensorManager.registerListener(listener, sensor, samplingDelay)
            awaitClose {
                sensorManager.unregisterListener(listener)
            }
        }

    override fun observeOrientation(samplingDelay: Int): Flow<OrientationReading> = callbackFlow {
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotationVector != null) {
            val rotationMatrix = FloatArray(9)
            val orientationAngles = FloatArray(3)
            var currentAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientationAngles)
                    val azimuth = SensorMath.normalizeDegrees(
                        Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                    )
                    val pitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
                    val roll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
                    currentAccuracy = event.accuracy
                    trySend(
                        OrientationReading(
                            azimuthDegrees = azimuth,
                            pitchDegrees = pitch,
                            rollDegrees = roll,
                            accuracy = currentAccuracy,
                            sourceLabel = rotationVector.name
                        )
                    )
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    currentAccuracy = accuracy
                }
            }
            sensorManager.registerListener(listener, rotationVector, samplingDelay)
            awaitClose { sensorManager.unregisterListener(listener) }
            return@callbackFlow
        }

        // Fallback: fuse Accelerometer + Magnetometer when Rotation Vector is absent
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mag = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (accel == null || mag == null) {
            close()
            return@callbackFlow
        }

        val lastAccel = FloatArray(3)
        val lastMag = FloatArray(3)
        var hasAccel = false
        var hasMag = false
        var magAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
        val rMatrix = FloatArray(9)
        val iMatrix = FloatArray(9)
        val angles = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        for (i in 0..2) {
                            lastAccel[i] = if (hasAccel) {
                                SensorMath.lowPassFilter(lastAccel[i], event.values[i], 0.2f)
                            } else {
                                event.values[i]
                            }
                        }
                        hasAccel = true
                    }

                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        for (i in 0..2) {
                            lastMag[i] = if (hasMag) {
                                SensorMath.lowPassFilter(lastMag[i], event.values[i], 0.2f)
                            } else {
                                event.values[i]
                            }
                        }
                        hasMag = true
                        magAccuracy = event.accuracy
                    }
                }
                if (hasAccel && hasMag && SensorManager.getRotationMatrix(rMatrix, iMatrix, lastAccel, lastMag)) {
                    SensorManager.getOrientation(rMatrix, angles)
                    trySend(
                        OrientationReading(
                            azimuthDegrees = SensorMath.normalizeDegrees(
                                Math.toDegrees(angles[0].toDouble()).toFloat()
                            ),
                            pitchDegrees = Math.toDegrees(angles[1].toDouble()).toFloat(),
                            rollDegrees = Math.toDegrees(angles[2].toDouble()).toFloat(),
                            accuracy = magAccuracy,
                            sourceLabel = "Accel + Magnetometer Fusion"
                        )
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    magAccuracy = accuracy
                }
            }
        }
        sensorManager.registerListener(listener, accel, samplingDelay)
        sensorManager.registerListener(listener, mag, samplingDelay)
        awaitClose { sensorManager.unregisterListener(listener) }
    }

    private fun buildSensorId(sensor: Sensor, index: Int): String {
        return "${sensor.type}:${sensor.name}:${sensor.vendor}:$index"
    }

    private fun Sensor.toHardwareInfo(index: Int): HardwareSensorInfo {
        return HardwareSensorInfo(
            id = buildSensorId(this, index),
            name = name,
            type = type,
            typeName = friendlyTypeName(type, stringType),
            vendor = vendor,
            version = version,
            maxRange = maximumRange,
            resolution = resolution,
            powerMa = power,
            minDelayUs = minDelay,
            maxDelayUs = maxDelay,
            isWakeUp = isWakeUpSensor
        )
    }

    private fun friendlyTypeName(type: Int, stringType: String?): String = when (type) {
        Sensor.TYPE_ACCELEROMETER -> "Accelerometer"
        Sensor.TYPE_MAGNETIC_FIELD -> "Magnetometer"
        Sensor.TYPE_GYROSCOPE -> "Gyroscope"
        Sensor.TYPE_LIGHT -> "Ambient Light"
        Sensor.TYPE_PRESSURE -> "Barometer"
        Sensor.TYPE_PROXIMITY -> "Proximity"
        Sensor.TYPE_GRAVITY -> "Gravity"
        Sensor.TYPE_LINEAR_ACCELERATION -> "Linear Acceleration"
        Sensor.TYPE_ROTATION_VECTOR -> "Rotation Vector"
        Sensor.TYPE_RELATIVE_HUMIDITY -> "Relative Humidity"
        Sensor.TYPE_AMBIENT_TEMPERATURE -> "Ambient Temperature"
        Sensor.TYPE_GAME_ROTATION_VECTOR -> "Game Rotation Vector"
        Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> "Geomagnetic Rotation Vector"
        Sensor.TYPE_STEP_DETECTOR -> "Step Detector"
        Sensor.TYPE_STEP_COUNTER -> "Step Counter"
        Sensor.TYPE_SIGNIFICANT_MOTION -> "Significant Motion"
        Sensor.TYPE_HEART_RATE -> "Heart Rate"
        else -> stringType?.substringAfterLast('.')?.replace('_', ' ')
            ?.replaceFirstChar { it.uppercase() } ?: "Sensor Type $type"
    }
}
