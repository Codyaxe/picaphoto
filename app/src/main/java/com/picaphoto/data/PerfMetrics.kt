package com.picaphoto.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PerfSnapshot(
    val lastSearchMs: Double = 0.0,
    val lastIndexPhotoMs: Double = 0.0,
    val indexingPhotosPerSec: Double = 0.0,
    val lastTranscriptDelayMs: Double = 0.0,
    val lastVoiceLineDelayMs: Double = 0.0,
)

/** Captures System.nanoTime() performance timings for the hidden Settings debug panel. */
class PerfMetrics {
    private val _snapshot = MutableStateFlow(PerfSnapshot())
    val snapshot: StateFlow<PerfSnapshot> = _snapshot.asStateFlow()

    fun recordSearchNanos(elapsedNanos: Long) {
        val ms = elapsedNanos / 1_000_000.0
        _snapshot.update { it.copy(lastSearchMs = ms) }
    }

    fun recordIndexPhotoNanos(elapsedNanos: Long, photosPerSec: Double) {
        val ms = elapsedNanos / 1_000_000.0
        _snapshot.update {
            it.copy(
                lastIndexPhotoMs = ms,
                indexingPhotosPerSec = photosPerSec,
            )
        }
    }

    fun recordTranscriptDelayNanos(elapsedNanos: Long) {
        val ms = elapsedNanos / 1_000_000.0
        _snapshot.update { it.copy(lastTranscriptDelayMs = ms) }
    }

    fun recordVoiceLineDelayNanos(elapsedNanos: Long) {
        val ms = elapsedNanos / 1_000_000.0
        _snapshot.update { it.copy(lastVoiceLineDelayMs = ms) }
    }

    fun reset() {
        _snapshot.value = PerfSnapshot()
    }
}
