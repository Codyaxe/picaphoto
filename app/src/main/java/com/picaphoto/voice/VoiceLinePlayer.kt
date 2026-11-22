package com.picaphoto.voice

import android.content.Context
import android.media.MediaPlayer
import com.picaphoto.data.PerfMetrics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

/**
 * Plays companion voice lines:
 * 1. Plays res/raw/<id>.ogg if bundled.
 * 2. Otherwise speaks via offline-only TtsSpeaker when voice is enabled.
 * 3. Falls back silently to the speech bubble if offline TTS is unavailable.
 * Drives [mouthOpen] in 0..1 while any clip or TTS line is active.
 */
class VoiceLinePlayer(
    private val context: Context,
    private val ttsSpeaker: TtsSpeaker,
    private val perfMetrics: PerfMetrics,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _mouthOpen = MutableStateFlow(0f)
    val mouthOpen: StateFlow<Float> = _mouthOpen.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var lipJob: Job? = null

    val isOfflineTtsAvailable: Boolean
        get() = ttsSpeaker.isOfflineVoiceAvailable

    fun play(
        lineId: String,
        spokenText: String,
        voiceEnabled: Boolean,
    ): Boolean {
        val startNanos = System.nanoTime()
        stopCurrent()
        if (!voiceEnabled) {
            perfMetrics.recordVoiceLineDelayNanos(System.nanoTime() - startNanos)
            return true
        }

        val rawResId = VoiceLineCatalog.findRawResId(context, lineId)
        if (rawResId != 0) {
            val started = playRawClip(rawResId)
            perfMetrics.recordVoiceLineDelayNanos(System.nanoTime() - startNanos)
            return started
        }

        val ttsStarted = ttsSpeaker.speakOffline(spokenText)
        perfMetrics.recordVoiceLineDelayNanos(System.nanoTime() - startNanos)
        if (ttsStarted) {
            startLipFlapLoop(isStillPlaying = { ttsSpeaker.isSpeaking.value })
        }
        return ttsStarted
    }

    private fun playRawClip(rawResId: Int): Boolean {
        return try {
            val player = MediaPlayer.create(context, rawResId) ?: return false
            mediaPlayer = player
            player.setOnCompletionListener {
                stopLipFlap()
                it.release()
                if (mediaPlayer === it) mediaPlayer = null
            }
            player.setOnErrorListener { mp, _, _ ->
                stopLipFlap()
                mp.release()
                if (mediaPlayer === mp) mediaPlayer = null
                true
            }
            player.start()
            startLipFlapLoop(isStillPlaying = { runCatching { player.isPlaying }.getOrDefault(false) })
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun startLipFlapLoop(isStillPlaying: () -> Boolean) {
        lipJob?.cancel()
        lipJob = scope.launch {
            // Brief ramp while audio/TTS initializes
            delay(40L)
            var tick = 0
            while (isActive && (isStillPlaying() || tick < 4)) {
                val wave = abs(sin(tick * 0.85)) * 0.75 + 0.15
                _mouthOpen.value = wave.toFloat().coerceIn(0f, 1f)
                tick++
                delay(70L)
                if (tick > 240) break
            }
            _mouthOpen.value = 0f
        }
    }

    private fun stopLipFlap() {
        lipJob?.cancel()
        lipJob = null
        _mouthOpen.value = 0f
    }

    fun stopCurrent() {
        stopLipFlap()
        ttsSpeaker.stop()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    fun release() {
        stopCurrent()
        ttsSpeaker.shutdown()
    }
}
