package com.meatproxy.sensorkit.data.sensor

import com.meatproxy.sensorkit.domain.model.HardwareSensorInfo
import com.meatproxy.sensorkit.domain.model.OrientationReading
import com.meatproxy.sensorkit.domain.model.SensorReading
import com.meatproxy.sensorkit.domain.model.SensorTool
import com.meatproxy.sensorkit.domain.model.ToolAvailability
import kotlinx.coroutines.flow.Flow

interface SensorDataSource {
    fun getAllHardwareSensors(): List<HardwareSensorInfo>
    fun getPrimarySensorInfo(sensorType: Int): HardwareSensorInfo?
    fun hasSensor(sensorType: Int): Boolean
    fun hasMicrophone(): Boolean
    fun hasGpsHardware(): Boolean
    fun getToolAvailabilities(): List<ToolAvailability>
    fun observeSensor(sensorType: Int, samplingDelay: Int): Flow<SensorReading>
    fun observeHardwareSensor(sensorId: String, samplingDelay: Int): Flow<SensorReading>
    fun observeOrientation(samplingDelay: Int): Flow<OrientationReading>
}

fun resolveToolAvailability(
    tool: SensorTool,
    hasSensor: (Int) -> Boolean,
    sensorName: (Int) -> String?,
    hasMicrophone: Boolean,
    hasGpsHardware: Boolean,
    totalHardwareSensors: Int
): ToolAvailability {
    return when (tool) {
        SensorTool.COMPASS -> {
            val hasRot = hasSensor(android.hardware.Sensor.TYPE_ROTATION_VECTOR)
            val hasAccMag = hasSensor(android.hardware.Sensor.TYPE_ACCELEROMETER) &&
                hasSensor(android.hardware.Sensor.TYPE_MAGNETIC_FIELD)
            val available = hasRot || hasAccMag
            val note = when {
                hasRot -> sensorName(android.hardware.Sensor.TYPE_ROTATION_VECTOR) ?: "Rotation Vector"
                hasAccMag -> "Accel + Magnetometer fusion"
                else -> "Requires magnetometer"
            }
            ToolAvailability(tool, available, note)
        }

        SensorTool.SPIRIT_LEVEL -> {
            val hasGravity = hasSensor(android.hardware.Sensor.TYPE_GRAVITY)
            val hasAccel = hasSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
            val available = hasGravity || hasAccel
            val note = when {
                hasGravity -> sensorName(android.hardware.Sensor.TYPE_GRAVITY) ?: "Gravity sensor"
                hasAccel -> sensorName(android.hardware.Sensor.TYPE_ACCELEROMETER) ?: "Accelerometer"
                else -> "Requires accelerometer"
            }
            ToolAvailability(tool, available, note)
        }

        SensorTool.ACCELEROMETER -> {
            val available = hasSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
            ToolAvailability(
                tool,
                available,
                if (available) sensorName(android.hardware.Sensor.TYPE_ACCELEROMETER) ?: "Accelerometer" else "Not on this device"
            )
        }

        SensorTool.GYROSCOPE -> {
            val available = hasSensor(android.hardware.Sensor.TYPE_GYROSCOPE)
            ToolAvailability(
                tool,
                available,
                if (available) sensorName(android.hardware.Sensor.TYPE_GYROSCOPE) ?: "Gyroscope" else "Not on this device"
            )
        }

        SensorTool.STEP_COUNTER -> {
            val hasCounter = hasSensor(android.hardware.Sensor.TYPE_STEP_COUNTER)
            val hasDetector = hasSensor(android.hardware.Sensor.TYPE_STEP_DETECTOR)
            val available = hasCounter || hasDetector
            val note = when {
                hasCounter -> sensorName(android.hardware.Sensor.TYPE_STEP_COUNTER) ?: "Step Counter"
                hasDetector -> sensorName(android.hardware.Sensor.TYPE_STEP_DETECTOR) ?: "Step Detector"
                else -> "Not on this device"
            }
            ToolAvailability(tool, available, note)
        }

        SensorTool.LIGHT_METER -> {
            val available = hasSensor(android.hardware.Sensor.TYPE_LIGHT)
            ToolAvailability(
                tool,
                available,
                if (available) sensorName(android.hardware.Sensor.TYPE_LIGHT) ?: "Ambient Light" else "Not on this device"
            )
        }

        SensorTool.BAROMETER -> {
            val available = hasSensor(android.hardware.Sensor.TYPE_PRESSURE)
            ToolAvailability(
                tool,
                available,
                if (available) sensorName(android.hardware.Sensor.TYPE_PRESSURE) ?: "Barometer" else "No barometer hardware"
            )
        }

        SensorTool.PROXIMITY -> {
            val available = hasSensor(android.hardware.Sensor.TYPE_PROXIMITY)
            ToolAvailability(
                tool,
                available,
                if (available) sensorName(android.hardware.Sensor.TYPE_PROXIMITY) ?: "Proximity" else "Not on this device"
            )
        }

        SensorTool.ENVIRONMENT -> {
            val hasTemp = hasSensor(android.hardware.Sensor.TYPE_AMBIENT_TEMPERATURE)
            val hasHum = hasSensor(android.hardware.Sensor.TYPE_RELATIVE_HUMIDITY)
            val available = hasTemp || hasHum
            val note = when {
                hasTemp && hasHum -> "Temp & Humidity sensors"
                hasTemp -> "Ambient Temperature only"
                hasHum -> "Relative Humidity only"
                else -> "No climate sensors"
            }
            ToolAvailability(tool, available, note)
        }

        SensorTool.SOUND_METER -> ToolAvailability(
            tool,
            hasMicrophone,
            if (hasMicrophone) "Onboard Microphone" else "No microphone hardware"
        )

        SensorTool.MAGNETOMETER -> {
            val available = hasSensor(android.hardware.Sensor.TYPE_MAGNETIC_FIELD)
            ToolAvailability(
                tool,
                available,
                if (available) sensorName(android.hardware.Sensor.TYPE_MAGNETIC_FIELD) ?: "Magnetometer" else "Not on this device"
            )
        }

        SensorTool.OFFLINE_GPS -> ToolAvailability(
            tool,
            hasGpsHardware,
            if (hasGpsHardware) "Hardware GNSS Receiver" else "No GPS hardware"
        )

        SensorTool.RAW_INSPECTOR -> ToolAvailability(
            tool,
            totalHardwareSensors > 0,
            "$totalHardwareSensors sensors detected"
        )
    }
}
