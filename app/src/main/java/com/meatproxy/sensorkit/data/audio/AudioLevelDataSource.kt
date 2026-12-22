package com.meatproxy.sensorkit.data.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.meatproxy.sensorkit.domain.math.SensorMath
import com.meatproxy.sensorkit.domain.model.AudioLevelSample
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

interface AudioLevelDataSource {
    fun observeAudioLevels(): Flow<AudioLevelSample>
}

/**
 * Streams offline decibel levels directly from the device microphone using AudioRecord.
 * Must ONLY be collected after RECORD_AUDIO permission has been granted in the Sound Meter module.
 */
class AndroidAudioLevelDataSource : AudioLevelDataSource {

    @SuppressLint("MissingPermission")
    override fun observeAudioLevels(): Flow<AudioLevelSample> = callbackFlow {
        val sampleRate = 44_100
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        val bufferSize = (if (minBuf > 0) minBuf else 4096).coerceAtLeast(4096)

        val audioRecord = createAudioRecord(sampleRate, channelConfig, audioFormat, bufferSize)
        if (audioRecord == null) {
            close(IllegalStateException("Unable to initialize microphone hardware"))
            return@callbackFlow
        }

        val readJob = launch(Dispatchers.IO) {
            val buffer = ShortArray(2048)
            try {
                audioRecord.startRecording()
                while (isActive) {
                    val read = audioRecord.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        val (db, rms, peak) = SensorMath.pcmToDecibels(buffer, read)
                        trySend(
                            AudioLevelSample(
                                decibels = db,
                                rmsAmplitude = rms,
                                peakAmplitude = peak,
                                timestampMs = System.currentTimeMillis()
                            )
                        )
                    }
                }
            } catch (e: SecurityException) {
                close(e)
            } catch (e: IllegalStateException) {
                close(e)
            } finally {
                runCatching {
                    if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        audioRecord.stop()
                    }
                }
                runCatching { audioRecord.release() }
            }
        }

        awaitClose {
            readJob.cancel()
        }
    }.flowOn(Dispatchers.IO)

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(
        sampleRate: Int,
        channelConfig: Int,
        audioFormat: Int,
        bufferSize: Int
    ): AudioRecord? {
        val sources = listOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC
        )
        for (source in sources) {
            val record = runCatching {
                AudioRecord(source, sampleRate, channelConfig, audioFormat, bufferSize)
            }.getOrNull()
            if (record != null && record.state == AudioRecord.STATE_INITIALIZED) {
                return record
            }
            record?.release()
        }
        return null
    }
}
