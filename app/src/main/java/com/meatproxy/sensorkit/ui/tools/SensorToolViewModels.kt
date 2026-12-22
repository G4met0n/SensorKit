package com.meatproxy.sensorkit.ui.tools

import android.hardware.Sensor
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.meatproxy.sensorkit.data.audio.AudioLevelDataSource
import com.meatproxy.sensorkit.data.location.GnssDataSource
import com.meatproxy.sensorkit.data.sensor.SensorDataSource
import com.meatproxy.sensorkit.domain.math.MultiAxisHistory
import com.meatproxy.sensorkit.domain.math.RollingStats
import com.meatproxy.sensorkit.domain.math.RollingStatsSnapshot
import com.meatproxy.sensorkit.domain.math.SensorMath
import com.meatproxy.sensorkit.domain.model.GnssSnapshot
import com.meatproxy.sensorkit.domain.model.HardwareSensorInfo
import com.meatproxy.sensorkit.domain.model.SamplingRate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ── Compass ────────────────────────────────────────────────────────────────────────────────────────

data class CompassUiState(
    val isAvailable: Boolean = true,
    val azimuthDegrees: Float = 0f,
    val cardinal: String = "N",
    val pitchDegrees: Float = 0f,
    val rollDegrees: Float = 0f,
    val accuracy: Int = 2,
    val sourceLabel: String = "",
    val isHeld: Boolean = false
)

class CompassViewModel(
    private val sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CompassUiState(
            isAvailable = sensorDataSource.hasSensor(Sensor.TYPE_ROTATION_VECTOR) ||
                (sensorDataSource.hasSensor(Sensor.TYPE_ACCELEROMETER) &&
                    sensorDataSource.hasSensor(Sensor.TYPE_MAGNETIC_FIELD))
        )
    )
    val uiState: StateFlow<CompassUiState> = _uiState.asStateFlow()

    private var hasReceived = false
    private var smoothedAzimuth = 0f

    init {
        if (_uiState.value.isAvailable) {
            viewModelScope.launch {
                sensorDataSource.observeOrientation(samplingRate.sensorDelay).collect { reading ->
                    if (_uiState.value.isHeld) return@collect
                    smoothedAzimuth = if (hasReceived) {
                        SensorMath.smoothAzimuthDegrees(smoothedAzimuth, reading.azimuthDegrees, 0.2f)
                    } else {
                        hasReceived = true
                        reading.azimuthDegrees
                    }
                    _uiState.update {
                        it.copy(
                            azimuthDegrees = smoothedAzimuth,
                            cardinal = SensorMath.azimuthToCardinal(smoothedAzimuth),
                            pitchDegrees = reading.pitchDegrees,
                            rollDegrees = reading.rollDegrees,
                            accuracy = reading.accuracy,
                            sourceLabel = reading.sourceLabel
                        )
                    }
                }
            }
        }
    }

    fun toggleHold() {
        _uiState.update { it.copy(isHeld = !it.isHeld) }
    }
}

// ── Spirit Level ───────────────────────────────────────────────────────────────────────────────────

data class SpiritLevelUiState(
    val isAvailable: Boolean = true,
    val rawPitchDeg: Float = 0f,
    val rawRollDeg: Float = 0f,
    val tarePitchDeg: Float = 0f,
    val tareRollDeg: Float = 0f,
    val isHeld: Boolean = false,
    val showGradePercent: Boolean = false,
    val sensorInfo: HardwareSensorInfo? = null
) {
    val pitchDeg: Float get() = rawPitchDeg - tarePitchDeg
    val rollDeg: Float get() = rawRollDeg - tareRollDeg
    val isTared: Boolean get() = tarePitchDeg != 0f || tareRollDeg != 0f
    val isLevel: Boolean get() = SensorMath.isLevel(pitchDeg, rollDeg)
}

class SpiritLevelViewModel(
    private val sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate
) : ViewModel() {

    private val chosenType = when {
        sensorDataSource.hasSensor(Sensor.TYPE_GRAVITY) -> Sensor.TYPE_GRAVITY
        sensorDataSource.hasSensor(Sensor.TYPE_ACCELEROMETER) -> Sensor.TYPE_ACCELEROMETER
        else -> null
    }

    private val _uiState = MutableStateFlow(
        SpiritLevelUiState(
            isAvailable = chosenType != null,
            sensorInfo = chosenType?.let { sensorDataSource.getPrimarySensorInfo(it) }
        )
    )
    val uiState: StateFlow<SpiritLevelUiState> = _uiState.asStateFlow()

    private var filtered = FloatArray(3)
    private var initialized = false

    init {
        if (chosenType != null) {
            viewModelScope.launch {
                sensorDataSource.observeSensor(chosenType, samplingRate.sensorDelay).collect { reading ->
                    if (_uiState.value.isHeld || reading.values.size < 3) return@collect
                    if (!initialized) {
                        filtered = reading.values.copyOf(3)
                        initialized = true
                    } else {
                        for (i in 0..2) {
                            filtered[i] = SensorMath.lowPassFilter(filtered[i], reading.values[i], 0.18f)
                        }
                    }
                    val (pitch, roll) = SensorMath.computeTiltDegrees(filtered[0], filtered[1], filtered[2])
                    _uiState.update { it.copy(rawPitchDeg = pitch, rawRollDeg = roll) }
                }
            }
        }
    }

    fun toggleHold() = _uiState.update { it.copy(isHeld = !it.isHeld) }
    fun toggleUnit() = _uiState.update { it.copy(showGradePercent = !it.showGradePercent) }

    fun toggleTare() = _uiState.update { state ->
        if (state.isTared) {
            state.copy(tarePitchDeg = 0f, tareRollDeg = 0f)
        } else {
            state.copy(tarePitchDeg = state.rawPitchDeg, tareRollDeg = state.rawRollDeg)
        }
    }
}

// ── Accelerometer ──────────────────────────────────────────────────────────────────────────────────

data class AccelerometerUiState(
    val isAvailable: Boolean = true,
    val hasLinearSensor: Boolean = false,
    val useLinear: Boolean = false,
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val magnitude: Float = 0f,
    val stats: RollingStatsSnapshot = RollingStatsSnapshot(),
    val xHistory: List<Float> = emptyList(),
    val yHistory: List<Float> = emptyList(),
    val zHistory: List<Float> = emptyList(),
    val isHeld: Boolean = false,
    val sensorInfo: HardwareSensorInfo? = null
)

class AccelerometerViewModel(
    private val sensorDataSource: SensorDataSource,
    private val samplingRate: SamplingRate
) : ViewModel() {

    private val hasAccel = sensorDataSource.hasSensor(Sensor.TYPE_ACCELEROMETER)
    private val hasLinear = sensorDataSource.hasSensor(Sensor.TYPE_LINEAR_ACCELERATION)

    private val _uiState = MutableStateFlow(
        AccelerometerUiState(
            isAvailable = hasAccel || hasLinear,
            hasLinearSensor = hasLinear,
            useLinear = !hasAccel && hasLinear,
            sensorInfo = sensorDataSource.getPrimarySensorInfo(
                if (hasAccel) Sensor.TYPE_ACCELEROMETER else Sensor.TYPE_LINEAR_ACCELERATION
            )
        )
    )
    val uiState: StateFlow<AccelerometerUiState> = _uiState.asStateFlow()

    private val stats = RollingStats(90)
    private val axisHistory = MultiAxisHistory(90)
    private var streamJob: Job? = null

    init {
        if (_uiState.value.isAvailable) {
            startStream(_uiState.value.useLinear)
        }
    }

    private fun startStream(linear: Boolean) {
        streamJob?.cancel()
        val type = if (linear && hasLinear) Sensor.TYPE_LINEAR_ACCELERATION else Sensor.TYPE_ACCELEROMETER
        _uiState.update {
            it.copy(
                useLinear = linear && hasLinear,
                sensorInfo = sensorDataSource.getPrimarySensorInfo(type),
                stats = stats.reset(),
                xHistory = emptyList(),
                yHistory = emptyList(),
                zHistory = emptyList()
            )
        }
        axisHistory.reset()
        streamJob = viewModelScope.launch {
            sensorDataSource.observeSensor(type, samplingRate.sensorDelay).collect { reading ->
                if (_uiState.value.isHeld || reading.values.size < 3) return@collect
                val x = reading.values[0]
                val y = reading.values[1]
                val z = reading.values[2]
                val mag = SensorMath.vectorMagnitude(x, y, z)
                val snap = stats.record(mag)
                val (xh, yh, zh) = axisHistory.record(x, y, z)
                _uiState.update {
                    it.copy(
                        x = x, y = y, z = z,
                        magnitude = mag,
                        stats = snap,
                        xHistory = xh, yHistory = yh, zHistory = zh
                    )
                }
            }
        }
    }

    fun setLinearMode(linear: Boolean) {
        if (linear == _uiState.value.useLinear) return
        startStream(linear)
    }

    fun toggleHold() = _uiState.update { it.copy(isHeld = !it.isHeld) }

    fun resetStats() {
        val snap = stats.reset()
        val (xh, yh, zh) = axisHistory.reset()
        _uiState.update { it.copy(stats = snap, xHistory = xh, yHistory = yh, zHistory = zh) }
    }
}

// ── Gyroscope ──────────────────────────────────────────────────────────────────────────────────────

data class GyroscopeUiState(
    val isAvailable: Boolean = true,
    val xRad: Float = 0f,
    val yRad: Float = 0f,
    val zRad: Float = 0f,
    val magnitudeRad: Float = 0f,
    val stats: RollingStatsSnapshot = RollingStatsSnapshot(),
    val xHistory: List<Float> = emptyList(),
    val yHistory: List<Float> = emptyList(),
    val zHistory: List<Float> = emptyList(),
    val isHeld: Boolean = false,
    val showDegreesPerSec: Boolean = true,
    val sensorInfo: HardwareSensorInfo? = null
)

class GyroscopeViewModel(
    private val sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate
) : ViewModel() {

    private val available = sensorDataSource.hasSensor(Sensor.TYPE_GYROSCOPE)
    private val _uiState = MutableStateFlow(
        GyroscopeUiState(
            isAvailable = available,
            sensorInfo = sensorDataSource.getPrimarySensorInfo(Sensor.TYPE_GYROSCOPE)
        )
    )
    val uiState: StateFlow<GyroscopeUiState> = _uiState.asStateFlow()

    private val stats = RollingStats(90)
    private val axisHistory = MultiAxisHistory(90)

    init {
        if (available) {
            viewModelScope.launch {
                sensorDataSource.observeSensor(Sensor.TYPE_GYROSCOPE, samplingRate.sensorDelay).collect { reading ->
                    if (_uiState.value.isHeld || reading.values.size < 3) return@collect
                    val x = reading.values[0]
                    val y = reading.values[1]
                    val z = reading.values[2]
                    val mag = SensorMath.vectorMagnitude(x, y, z)
                    val snap = stats.record(mag)
                    val (xh, yh, zh) = axisHistory.record(x, y, z)
                    _uiState.update {
                        it.copy(
                            xRad = x, yRad = y, zRad = z,
                            magnitudeRad = mag,
                            stats = snap,
                            xHistory = xh, yHistory = yh, zHistory = zh
                        )
                    }
                }
            }
        }
    }

    fun toggleHold() = _uiState.update { it.copy(isHeld = !it.isHeld) }
    fun toggleUnit() = _uiState.update { it.copy(showDegreesPerSec = !it.showDegreesPerSec) }
    fun resetStats() {
        val snap = stats.reset()
        val (xh, yh, zh) = axisHistory.reset()
        _uiState.update { it.copy(stats = snap, xHistory = xh, yHistory = yh, zHistory = zh) }
    }
}

// ── Light Meter ────────────────────────────────────────────────────────────────────────────────────

data class LightMeterUiState(
    val isAvailable: Boolean = true,
    val lux: Float = 0f,
    val classification: String = "Waiting for sensor...",
    val stats: RollingStatsSnapshot = RollingStatsSnapshot(),
    val isHeld: Boolean = false,
    val sensorInfo: HardwareSensorInfo? = null
)

class LightMeterViewModel(
    private val sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate
) : ViewModel() {

    private val available = sensorDataSource.hasSensor(Sensor.TYPE_LIGHT)
    private val _uiState = MutableStateFlow(
        LightMeterUiState(
            isAvailable = available,
            sensorInfo = sensorDataSource.getPrimarySensorInfo(Sensor.TYPE_LIGHT)
        )
    )
    val uiState: StateFlow<LightMeterUiState> = _uiState.asStateFlow()

    private val stats = RollingStats(90)

    init {
        if (available) {
            viewModelScope.launch {
                sensorDataSource.observeSensor(Sensor.TYPE_LIGHT, samplingRate.sensorDelay).collect { reading ->
                    if (_uiState.value.isHeld || reading.values.isEmpty()) return@collect
                    val lux = reading.values[0].coerceAtLeast(0f)
                    val snap = stats.record(lux)
                    _uiState.update {
                        it.copy(
                            lux = lux,
                            classification = SensorMath.classifyLightLevel(lux),
                            stats = snap
                        )
                    }
                }
            }
        }
    }

    fun toggleHold() = _uiState.update { it.copy(isHeld = !it.isHeld) }
    fun resetStats() = _uiState.update { it.copy(stats = stats.reset()) }
}

// ── Barometer & Altimeter ──────────────────────────────────────────────────────────────────────────

data class BarometerUiState(
    val isAvailable: Boolean = true,
    val pressureHpa: Float = 0f,
    val seaLevelRefHpa: Float = SensorMath.STANDARD_SEA_LEVEL_PRESSURE_HPA,
    val altitudeMeters: Float = 0f,
    val tareAltitudeMeters: Float? = null,
    val stats: RollingStatsSnapshot = RollingStatsSnapshot(),
    val isHeld: Boolean = false,
    val sensorInfo: HardwareSensorInfo? = null
) {
    val relativeAltitudeMeters: Float?
        get() = tareAltitudeMeters?.let { altitudeMeters - it }
}

class BarometerViewModel(
    private val sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate
) : ViewModel() {

    private val available = sensorDataSource.hasSensor(Sensor.TYPE_PRESSURE)
    private val _uiState = MutableStateFlow(
        BarometerUiState(
            isAvailable = available,
            sensorInfo = sensorDataSource.getPrimarySensorInfo(Sensor.TYPE_PRESSURE)
        )
    )
    val uiState: StateFlow<BarometerUiState> = _uiState.asStateFlow()

    private val stats = RollingStats(90)

    init {
        if (available) {
            viewModelScope.launch {
                sensorDataSource.observeSensor(Sensor.TYPE_PRESSURE, samplingRate.sensorDelay).collect { reading ->
                    if (_uiState.value.isHeld || reading.values.isEmpty()) return@collect
                    val pressure = reading.values[0]
                    val snap = stats.record(pressure)
                    _uiState.update { state ->
                        val alt = SensorMath.pressureToAltitudeMeters(pressure, state.seaLevelRefHpa)
                        state.copy(
                            pressureHpa = pressure,
                            altitudeMeters = alt,
                            stats = snap
                        )
                    }
                }
            }
        }
    }

    fun toggleHold() = _uiState.update { it.copy(isHeld = !it.isHeld) }
    fun resetStats() = _uiState.update { it.copy(stats = stats.reset()) }

    fun toggleRelativeTare() = _uiState.update { state ->
        if (state.tareAltitudeMeters != null) {
            state.copy(tareAltitudeMeters = null)
        } else {
            state.copy(tareAltitudeMeters = state.altitudeMeters)
        }
    }

    fun setSeaLevelReference(hpa: Float) {
        val clamped = hpa.coerceIn(850f, 1100f)
        _uiState.update { state ->
            val alt = if (state.pressureHpa > 0f) {
                SensorMath.pressureToAltitudeMeters(state.pressureHpa, clamped)
            } else {
                0f
            }
            state.copy(seaLevelRefHpa = clamped, altitudeMeters = alt)
        }
    }
}

// ── Magnetometer & Metal Detector ──────────────────────────────────────────────────────────────────

data class MagnetometerUiState(
    val isAvailable: Boolean = true,
    val xUt: Float = 0f,
    val yUt: Float = 0f,
    val zUt: Float = 0f,
    val totalUt: Float = 0f,
    val baselineUt: Float = 0f,
    val accuracy: Int = 2,
    val classification: String = "Waiting for sensor...",
    val stats: RollingStatsSnapshot = RollingStatsSnapshot(),
    val xHistory: List<Float> = emptyList(),
    val yHistory: List<Float> = emptyList(),
    val zHistory: List<Float> = emptyList(),
    val isHeld: Boolean = false,
    val sensorInfo: HardwareSensorInfo? = null
) {
    val displayedUt: Float get() = (totalUt - baselineUt).coerceAtLeast(0f)
    val isTared: Boolean get() = baselineUt > 0f
}

class MagnetometerViewModel(
    private val sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate
) : ViewModel() {

    private val available = sensorDataSource.hasSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val _uiState = MutableStateFlow(
        MagnetometerUiState(
            isAvailable = available,
            sensorInfo = sensorDataSource.getPrimarySensorInfo(Sensor.TYPE_MAGNETIC_FIELD)
        )
    )
    val uiState: StateFlow<MagnetometerUiState> = _uiState.asStateFlow()

    private val stats = RollingStats(90)
    private val axisHistory = MultiAxisHistory(90)

    init {
        if (available) {
            viewModelScope.launch {
                sensorDataSource.observeSensor(Sensor.TYPE_MAGNETIC_FIELD, samplingRate.sensorDelay).collect { reading ->
                    if (_uiState.value.isHeld || reading.values.size < 3) return@collect
                    val x = reading.values[0]
                    val y = reading.values[1]
                    val z = reading.values[2]
                    val mag = SensorMath.vectorMagnitude(x, y, z)
                    val snap = stats.record(mag)
                    val (xh, yh, zh) = axisHistory.record(x, y, z)
                    _uiState.update {
                        it.copy(
                            xUt = x, yUt = y, zUt = z,
                            totalUt = mag,
                            accuracy = reading.accuracy,
                            classification = SensorMath.classifyMagneticField(mag),
                            stats = snap,
                            xHistory = xh, yHistory = yh, zHistory = zh
                        )
                    }
                }
            }
        }
    }

    fun toggleHold() = _uiState.update { it.copy(isHeld = !it.isHeld) }

    fun toggleTare() = _uiState.update { state ->
        if (state.isTared) state.copy(baselineUt = 0f) else state.copy(baselineUt = state.totalUt)
    }

    fun resetStats() {
        val snap = stats.reset()
        val (xh, yh, zh) = axisHistory.reset()
        _uiState.update { it.copy(stats = snap, xHistory = xh, yHistory = yh, zHistory = zh) }
    }
}

// ── Proximity ──────────────────────────────────────────────────────────────────────────────────────

data class ProximityUiState(
    val isAvailable: Boolean = true,
    val distanceCm: Float = 0f,
    val maxRangeCm: Float = 5f,
    val isNear: Boolean = false,
    val hasReading: Boolean = false,
    val sensorInfo: HardwareSensorInfo? = null
)

class ProximityViewModel(
    private val sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate
) : ViewModel() {

    private val info = sensorDataSource.getPrimarySensorInfo(Sensor.TYPE_PROXIMITY)
    private val _uiState = MutableStateFlow(
        ProximityUiState(
            isAvailable = info != null,
            maxRangeCm = info?.maxRange ?: 5f,
            sensorInfo = info
        )
    )
    val uiState: StateFlow<ProximityUiState> = _uiState.asStateFlow()

    init {
        if (info != null) {
            viewModelScope.launch {
                sensorDataSource.observeSensor(Sensor.TYPE_PROXIMITY, samplingRate.sensorDelay).collect { reading ->
                    if (reading.values.isEmpty()) return@collect
                    val dist = reading.values[0]
                    val near = dist < info.maxRange && dist < 5f
                    _uiState.update {
                        it.copy(distanceCm = dist, isNear = near, hasReading = true)
                    }
                }
            }
        }
    }
}

// ── Ambient Environment (Temperature & Humidity) ───────────────────────────────────────────────────

data class EnvironmentUiState(
    val hasTemperature: Boolean = false,
    val hasHumidity: Boolean = false,
    val tempCelsius: Float? = null,
    val humidityPercent: Float? = null,
    val dewPointCelsius: Float? = null,
    val tempSensorInfo: HardwareSensorInfo? = null,
    val humiditySensorInfo: HardwareSensorInfo? = null
) {
    val isAvailable: Boolean get() = hasTemperature || hasHumidity
}

class EnvironmentViewModel(
    private val sensorDataSource: SensorDataSource,
    samplingRate: SamplingRate
) : ViewModel() {

    private val hasTemp = sensorDataSource.hasSensor(Sensor.TYPE_AMBIENT_TEMPERATURE)
    private val hasHum = sensorDataSource.hasSensor(Sensor.TYPE_RELATIVE_HUMIDITY)

    private val _uiState = MutableStateFlow(
        EnvironmentUiState(
            hasTemperature = hasTemp,
            hasHumidity = hasHum,
            tempSensorInfo = sensorDataSource.getPrimarySensorInfo(Sensor.TYPE_AMBIENT_TEMPERATURE),
            humiditySensorInfo = sensorDataSource.getPrimarySensorInfo(Sensor.TYPE_RELATIVE_HUMIDITY)
        )
    )
    val uiState: StateFlow<EnvironmentUiState> = _uiState.asStateFlow()

    init {
        if (hasTemp) {
            viewModelScope.launch {
                sensorDataSource.observeSensor(Sensor.TYPE_AMBIENT_TEMPERATURE, samplingRate.sensorDelay)
                    .collect { reading ->
                        val t = reading.values.firstOrNull() ?: return@collect
                        _uiState.update { state ->
                            val dew = state.humidityPercent?.let { SensorMath.computeDewPointCelsius(t, it) }
                            state.copy(tempCelsius = t, dewPointCelsius = dew)
                        }
                    }
            }
        }
        if (hasHum) {
            viewModelScope.launch {
                sensorDataSource.observeSensor(Sensor.TYPE_RELATIVE_HUMIDITY, samplingRate.sensorDelay)
                    .collect { reading ->
                        val h = reading.values.firstOrNull() ?: return@collect
                        _uiState.update { state ->
                            val dew = state.tempCelsius?.let { SensorMath.computeDewPointCelsius(it, h) }
                            state.copy(humidityPercent = h, dewPointCelsius = dew)
                        }
                    }
            }
        }
    }
}

// ── Step Counter (Permission-gated on API 29+) ─────────────────────────────────────────────────────

data class StepCounterUiState(
    val isAvailable: Boolean = true,
    val isStreaming: Boolean = false,
    val sessionSteps: Long = 0L,
    val totalSinceBoot: Long? = null,
    val cadenceStepsPerMin: Float = 0f,
    val sensorInfo: HardwareSensorInfo? = null
)

class StepCounterViewModel(
    private val sensorDataSource: SensorDataSource,
    private val samplingRate: SamplingRate
) : ViewModel() {

    private val hasCounter = sensorDataSource.hasSensor(Sensor.TYPE_STEP_COUNTER)
    private val hasDetector = sensorDataSource.hasSensor(Sensor.TYPE_STEP_DETECTOR)
    private val sensorType = when {
        hasCounter -> Sensor.TYPE_STEP_COUNTER
        hasDetector -> Sensor.TYPE_STEP_DETECTOR
        else -> null
    }

    private val _uiState = MutableStateFlow(
        StepCounterUiState(
            isAvailable = sensorType != null,
            sensorInfo = sensorType?.let { sensorDataSource.getPrimarySensorInfo(it) }
        )
    )
    val uiState: StateFlow<StepCounterUiState> = _uiState.asStateFlow()

    private var streamJob: Job? = null
    private var initialBootSteps: Long? = null
    private var sessionStartMs: Long = 0L

    fun startIfAuthorized() {
        if (streamJob != null || sensorType == null) return
        sessionStartMs = System.currentTimeMillis()
        _uiState.update { it.copy(isStreaming = true) }
        streamJob = viewModelScope.launch {
            sensorDataSource.observeSensor(sensorType, samplingRate.sensorDelay).collect { reading ->
                if (reading.values.isEmpty()) return@collect
                val now = System.currentTimeMillis()
                val elapsedMin = ((now - sessionStartMs) / 60_000.0).coerceAtLeast(1.0 / 60.0)
                if (sensorType == Sensor.TYPE_STEP_COUNTER) {
                    val bootSteps = reading.values[0].toLong()
                    if (initialBootSteps == null) initialBootSteps = bootSteps
                    val session = (bootSteps - (initialBootSteps ?: bootSteps)).coerceAtLeast(0L)
                    _uiState.update {
                        it.copy(
                            sessionSteps = session,
                            totalSinceBoot = bootSteps,
                            cadenceStepsPerMin = (session / elapsedMin).toFloat()
                        )
                    }
                } else {
                    _uiState.update { state ->
                        val nextSteps = state.sessionSteps + 1L
                        state.copy(
                            sessionSteps = nextSteps,
                            cadenceStepsPerMin = (nextSteps / elapsedMin).toFloat()
                        )
                    }
                }
            }
        }
    }

    fun resetSession() {
        initialBootSteps = _uiState.value.totalSinceBoot
        sessionStartMs = System.currentTimeMillis()
        _uiState.update { it.copy(sessionSteps = 0L, cadenceStepsPerMin = 0f) }
    }
}

// ── Sound Level Meter (Permission-gated RECORD_AUDIO) ──────────────────────────────────────────────

data class SoundMeterUiState(
    val isAvailable: Boolean = true,
    val decibels: Float = 0f,
    val calibrationOffsetDb: Float = 0f,
    val classification: String = "Listening...",
    val stats: RollingStatsSnapshot = RollingStatsSnapshot(),
    val isHeld: Boolean = false,
    val errorMessage: String? = null
)

class SoundMeterViewModel(
    private val audioLevelDataSource: AudioLevelDataSource,
    hasMicrophone: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(SoundMeterUiState(isAvailable = hasMicrophone))
    val uiState: StateFlow<SoundMeterUiState> = _uiState.asStateFlow()

    private val stats = RollingStats(90)
    private var streamJob: Job? = null

    fun startIfAuthorized() {
        if (streamJob != null || !_uiState.value.isAvailable) return
        streamJob = viewModelScope.launch {
            audioLevelDataSource.observeAudioLevels()
                .catch { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: "Microphone stream error") }
                }
                .collect { sample ->
                    if (_uiState.value.isHeld) return@collect
                    val offset = _uiState.value.calibrationOffsetDb
                    val adjusted = (sample.decibels + offset).coerceIn(0f, 130f)
                    val snap = stats.record(adjusted)
                    _uiState.update {
                        it.copy(
                            decibels = adjusted,
                            classification = SensorMath.classifyNoiseLevel(adjusted),
                            stats = snap,
                            errorMessage = null
                        )
                    }
                }
        }
    }

    fun toggleHold() = _uiState.update { it.copy(isHeld = !it.isHeld) }
    fun resetStats() = _uiState.update { it.copy(stats = stats.reset()) }
    fun setCalibrationOffset(offsetDb: Float) {
        _uiState.update { it.copy(calibrationOffsetDb = offsetDb.coerceIn(-15f, 15f)) }
    }
}

// ── Offline GPS / GNSS (Permission-gated ACCESS_FINE_LOCATION) ─────────────────────────────────────

data class OfflineGpsUiState(
    val isAvailable: Boolean = true,
    val snapshot: GnssSnapshot = GnssSnapshot(),
    val isHeld: Boolean = false,
    val errorMessage: String? = null
)

class OfflineGpsViewModel(
    private val gnssDataSource: GnssDataSource,
    hasGpsHardware: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(OfflineGpsUiState(isAvailable = hasGpsHardware))
    val uiState: StateFlow<OfflineGpsUiState> = _uiState.asStateFlow()

    private var streamJob: Job? = null

    fun startIfAuthorized() {
        if (streamJob != null || !_uiState.value.isAvailable) return
        streamJob = viewModelScope.launch {
            gnssDataSource.observeGnss()
                .catch { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: "GNSS error") }
                }
                .collect { snap ->
                    if (_uiState.value.isHeld) return@collect
                    _uiState.update { it.copy(snapshot = snap, errorMessage = null) }
                }
        }
    }

    fun toggleHold() = _uiState.update { it.copy(isHeld = !it.isHeld) }
}

// ── Generic Factory Helper ─────────────────────────────────────────────────────────────────────────

inline fun <reified VM : ViewModel> simpleViewModelFactory(
    crossinline creator: () -> VM
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
}
