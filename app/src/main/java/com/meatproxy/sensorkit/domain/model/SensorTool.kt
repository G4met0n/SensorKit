package com.meatproxy.sensorkit.domain.model

enum class ToolCategory(val label: String) {
    ALL("All"),
    MOTION("Motion"),
    ENVIRONMENT("Environment"),
    FIELD("Acoustic & Field"),
    DIAGNOSTICS("Diagnostics")
}

enum class PermissionRequirement(val label: String) {
    NONE("No Permission"),
    MICROPHONE("Mic on open"),
    LOCATION("GPS on open"),
    ACTIVITY_RECOGNITION("Activity on open")
}

enum class SensorTool(
    val route: String,
    val title: String,
    val subtitle: String,
    val category: ToolCategory,
    val permissionRequirement: PermissionRequirement = PermissionRequirement.NONE
) {
    COMPASS(
        route = "tool/compass",
        title = "Compass",
        subtitle = "Magnetic azimuth & heading",
        category = ToolCategory.MOTION
    ),
    SPIRIT_LEVEL(
        route = "tool/level",
        title = "Spirit Level",
        subtitle = "2D bullseye & inclinometer",
        category = ToolCategory.MOTION
    ),
    ACCELEROMETER(
        route = "tool/accelerometer",
        title = "Accelerometer",
        subtitle = "3-axis G-force & vibration",
        category = ToolCategory.MOTION
    ),
    GYROSCOPE(
        route = "tool/gyroscope",
        title = "Gyroscope",
        subtitle = "Angular rotation velocity",
        category = ToolCategory.MOTION
    ),
    STEP_COUNTER(
        route = "tool/steps",
        title = "Step Counter",
        subtitle = "Hardware pedometer & cadence",
        category = ToolCategory.MOTION,
        permissionRequirement = PermissionRequirement.ACTIVITY_RECOGNITION
    ),
    LIGHT_METER(
        route = "tool/light",
        title = "Light Meter",
        subtitle = "Illuminance in lux & fc",
        category = ToolCategory.ENVIRONMENT
    ),
    BAROMETER(
        route = "tool/barometer",
        title = "Barometer",
        subtitle = "Pressure & baro altimeter",
        category = ToolCategory.ENVIRONMENT
    ),
    PROXIMITY(
        route = "tool/proximity",
        title = "Proximity",
        subtitle = "Near/far object distance",
        category = ToolCategory.ENVIRONMENT
    ),
    ENVIRONMENT(
        route = "tool/environment",
        title = "Climate",
        subtitle = "Ambient temp, humidity & dew",
        category = ToolCategory.ENVIRONMENT
    ),
    SOUND_METER(
        route = "tool/sound",
        title = "Sound Meter",
        subtitle = "Offline decibel (dB) meter",
        category = ToolCategory.FIELD,
        permissionRequirement = PermissionRequirement.MICROPHONE
    ),
    MAGNETOMETER(
        route = "tool/magnetometer",
        title = "Magnetometer",
        subtitle = "Flux density & metal detector",
        category = ToolCategory.FIELD
    ),
    OFFLINE_GPS(
        route = "tool/gps",
        title = "Offline GPS",
        subtitle = "GNSS coordinates & satellites",
        category = ToolCategory.FIELD,
        permissionRequirement = PermissionRequirement.LOCATION
    ),
    RAW_INSPECTOR(
        route = "tool/inspector",
        title = "Raw Inspector",
        subtitle = "Every onboard hardware sensor",
        category = ToolCategory.DIAGNOSTICS
    )
}

data class ToolAvailability(
    val tool: SensorTool,
    val isAvailable: Boolean,
    val hardwareNote: String
)
