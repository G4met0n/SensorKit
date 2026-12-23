package com.meatproxy.sensorkit.ui

import android.hardware.Sensor
import com.meatproxy.sensorkit.data.audio.AudioLevelDataSource
import com.meatproxy.sensorkit.data.location.GnssDataSource
import com.meatproxy.sensorkit.data.sensor.SensorDataSource
import com.meatproxy.sensorkit.data.sensor.resolveToolAvailability
import com.meatproxy.sensorkit.domain.model.AudioLevelSample
import com.meatproxy.sensorkit.domain.model.GnssSnapshot
import com.meatproxy.sensorkit.domain.model.HardwareSensorInfo
import com.meatproxy.sensorkit.domain.model.OrientationReading
import com.meatproxy.sensorkit.domain.model.SamplingRate
import com.meatproxy.sensorkit.domain.model.SensorReading
import com.meatproxy.sensorkit.domain.model.SensorTool
import com.meatproxy.sensorkit.domain.model.ToolAvailability
import com.meatproxy.sensorkit.ui.tools.BarometerViewModel
import com.meatproxy.sensorkit.ui.tools.MagnetometerViewModel
import com.meatproxy.sensorkit.ui.tools.OfflineGpsViewModel
import com.meatproxy.sensorkit.ui.tools.SoundMeterViewModel
import com.meatproxy.sensorkit.ui.tools.SpiritLevelViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SensorToolViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun spiritLevelViewModel_handlesTiltTareAndHold() = runTest(testDispatcher) {
        val fakeSensors = FakeSensorDataSource(availableTypes = setOf(Sensor.TYPE_GRAVITY))
        val vm = SpiritLevelViewModel(fakeSensors, SamplingRate.UI)
        advanceUntilIdle()

        fakeSensors.emit(Sensor.TYPE_GRAVITY, floatArrayOf(-9.81f, 0f, 9.81f))
        advanceUntilIdle()
        assertEquals(45f, vm.uiState.value.rollDeg, 0.2f)

        // Tare sets current tilt as 0°
        vm.toggleTare()
        assertEquals(0f, vm.uiState.value.rollDeg, 0.2f)
        assertTrue(vm.uiState.value.isTared)

        // Hold freezes updates
        vm.toggleHold()
        fakeSensors.emit(Sensor.TYPE_GRAVITY, floatArrayOf(0f, 0f, 9.81f))
        advanceUntilIdle()
        assertEquals(0f, vm.uiState.value.rollDeg, 0.2f)
        assertTrue(vm.uiState.value.isHeld)
    }

    @Test
    fun barometerViewModel_computesAltitudeAndRelativeDelta() = runTest(testDispatcher) {
        val fakeSensors = FakeSensorDataSource(availableTypes = setOf(Sensor.TYPE_PRESSURE))
        val vm = BarometerViewModel(fakeSensors, SamplingRate.UI)
        advanceUntilIdle()

        fakeSensors.emit(Sensor.TYPE_PRESSURE, floatArrayOf(1013.25f))
        advanceUntilIdle()
        assertEquals(0f, vm.uiState.value.altitudeMeters, 0.5f)

        vm.toggleRelativeTare()
        assertNotNull(vm.uiState.value.relativeAltitudeMeters)

        // Pressure drops slightly -> climbed up
        fakeSensors.emit(Sensor.TYPE_PRESSURE, floatArrayOf(1012.0f))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.relativeAltitudeMeters!! > 5f)

        vm.toggleRelativeTare()
        assertNull(vm.uiState.value.relativeAltitudeMeters)
    }

    @Test
    fun magnetometerViewModel_handlesMissingHardwareGracefully() = runTest(testDispatcher) {
        val fakeSensors = FakeSensorDataSource(availableTypes = emptySet())
        val vm = MagnetometerViewModel(fakeSensors, SamplingRate.UI)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isAvailable)
    }

    @Test
    fun soundMeterViewModel_doesNotStartUntilAuthorized() = runTest(testDispatcher) {
        val audioFlow = MutableSharedFlow<AudioLevelSample>()
        val fakeAudio = object : AudioLevelDataSource {
            var subscribed = false
            override fun observeAudioLevels(): Flow<AudioLevelSample> {
                subscribed = true
                return audioFlow
            }
        }
        val vm = SoundMeterViewModel(fakeAudio, hasMicrophone = true)
        advanceUntilIdle()
        assertFalse("Microphone must not subscribe before authorization", fakeAudio.subscribed)

        vm.startIfAuthorized()
        advanceUntilIdle()
        assertTrue(fakeAudio.subscribed)

        audioFlow.emit(AudioLevelSample(decibels = 62f, rmsAmplitude = 0.2f, peakAmplitude = 0.4f, timestampMs = 1L))
        advanceUntilIdle()
        assertEquals(62f, vm.uiState.value.decibels, 0.1f)
    }

    @Test
    fun offlineGpsViewModel_doesNotStartUntilAuthorized() = runTest(testDispatcher) {
        val gnssFlow = MutableSharedFlow<GnssSnapshot>()
        val fakeGnss = object : GnssDataSource {
            var subscribed = false
            override fun observeGnss(): Flow<GnssSnapshot> {
                subscribed = true
                return gnssFlow
            }
        }
        val vm = OfflineGpsViewModel(fakeGnss, hasGpsHardware = true)
        advanceUntilIdle()
        assertFalse("GNSS must not subscribe before authorization", fakeGnss.subscribed)

        vm.startIfAuthorized()
        advanceUntilIdle()
        assertTrue(fakeGnss.subscribed)

        gnssFlow.emit(GnssSnapshot(hasFix = true, latitude = 35.6762, longitude = 139.6503))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.snapshot.hasFix)
        assertEquals(35.6762, vm.uiState.value.snapshot.latitude, 0.0001)
    }

    @Test
    fun resolveToolAvailability_handlesPartialHardwareDevices() {
        val available = setOf(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_LIGHT)
        val compass = resolveToolAvailability(
            tool = SensorTool.COMPASS,
            hasSensor = { it in available },
            sensorName = { null },
            hasMicrophone = true,
            hasGpsHardware = false,
            totalHardwareSensors = 2
        )
        assertFalse(compass.isAvailable)

        val light = resolveToolAvailability(
            tool = SensorTool.LIGHT_METER,
            hasSensor = { it in available },
            sensorName = { "Test Lux" },
            hasMicrophone = true,
            hasGpsHardware = false,
            totalHardwareSensors = 2
        )
        assertTrue(light.isAvailable)
        assertEquals("Test Lux", light.hardwareNote)
    }
}

private class FakeSensorDataSource(
    private val availableTypes: Set<Int>
) : SensorDataSource {
    private val streams = mutableMapOf<Int, MutableSharedFlow<SensorReading>>()

    suspend fun emit(sensorType: Int, values: FloatArray, accuracy: Int = 3) {
        streams.getOrPut(sensorType) { MutableSharedFlow() }
            .emit(SensorReading(values = values, accuracy = accuracy, timestampNanos = 1L))
    }

    override fun getAllHardwareSensors(): List<HardwareSensorInfo> = emptyList()
    override fun getPrimarySensorInfo(sensorType: Int): HardwareSensorInfo? = null
    override fun hasSensor(sensorType: Int): Boolean = sensorType in availableTypes
    override fun hasMicrophone(): Boolean = true
    override fun hasGpsHardware(): Boolean = true
    override fun getToolAvailabilities(): List<ToolAvailability> = emptyList()
    override fun observeSensor(sensorType: Int, samplingDelay: Int): Flow<SensorReading> {
        return streams.getOrPut(sensorType) { MutableSharedFlow() }
    }
    override fun observeHardwareSensor(sensorId: String, samplingDelay: Int): Flow<SensorReading> = emptyFlow()
    override fun observeOrientation(samplingDelay: Int): Flow<OrientationReading> = emptyFlow()
}
