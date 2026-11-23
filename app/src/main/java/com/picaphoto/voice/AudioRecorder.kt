package com.picaphoto.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

/**
 * Streams 16 kHz mono 16-bit PCM directly from the microphone into RAM buffers.
 * Never writes audio to storage and never logs captured audio.
 */
class AudioRecorder {

    companion object {
        const val SAMPLE_RATE_HZ = 16_000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    @Volatile
    private var recording = false

    @SuppressLint("MissingPermission")
    suspend fun recordStream(
        onPcmChunk: (bytes: ByteArray, length: Int) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        val minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE_HZ, CHANNEL_CONFIG, AUDIO_FORMAT)
        if (minBuf <= 0) return@withContext false
        val bufferSize = maxOf(minBuf * 2, 4096)

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE_HZ,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize,
            )
        } catch (_: SecurityException) {
            return@withContext false
        } catch (_: IllegalArgumentException) {
            return@withContext false
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return@withContext false
        }

        val buffer = ByteArray(bufferSize)
        recording = true
        try {
            recorder.startRecording()
            while (recording && currentCoroutineContext().isActive) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    val evenRead = read and 0x7FFFFFFE
                    if (evenRead > 0) {
                        _amplitude.value = computeNormalizedRms(buffer, evenRead)
                        onPcmChunk(buffer, evenRead)
                    }
                }
            }
            true
        } catch (_: Throwable) {
            false
        } finally {
            recording = false
            _amplitude.value = 0f
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }
    }

    fun stop() {
        recording = false
    }

    private fun computeNormalizedRms(pcmBytes: ByteArray, length: Int): Float {
        var sumSq = 0.0
        var samples = 0
        var i = 0
        while (i + 1 < length) {
            val lo = pcmBytes[i].toInt() and 0xFF
            val hi = pcmBytes[i + 1].toInt() shl 8
            val sample = (hi or lo).toShort().toDouble() / 32768.0
            sumSq += sample * sample
            samples++
            i += 2
        }
        if (samples == 0) return 0f
        val rms = sqrt(sumSq / samples)
        return (rms * 4.5).toFloat().coerceIn(0f, 1f)
    }
}
