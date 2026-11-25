package com.picaphoto.voice

import com.picaphoto.data.AssetLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer

interface SpeechRecognizerEngine {
    val isFallback: Boolean
    suspend fun ensureReady(): Boolean
    fun resetSession()
    fun acceptAudio(pcm16Le: ByteArray, length: Int): String?
    fun finishSession(): String
    fun close()
}

/**
 * Offline Vosk small-English speech recognizer reading from extracted APK assets.
 * Never logs transcripts.
 */
class VoskSpeechRecognizerEngine(
    private val assetLoader: AssetLoader,
) : SpeechRecognizerEngine {

    override val isFallback: Boolean = false

    private val initMutex = Mutex()
    private val recognizerLock = Any()
    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private val finalizedSegments = mutableListOf<String>()
    private var lastPartial: String = ""

    @Volatile
    private var closed = false

    override suspend fun ensureReady(): Boolean = initMutex.withLock {
        if (closed) return@withLock false
        if (model != null && recognizer != null) return@withLock true
        withContext(Dispatchers.IO) {
            try {
                LibVosk.setLogLevel(LogLevel.WARNINGS)
                val dir = assetLoader.extractAssetDirectory(
                    assetDir = AssetLoader.VOSK_MODEL_DIR,
                    destDirName = "vosk-model-small-en-us",
                ) ?: return@withContext false

                val loadedModel = Model(dir.absolutePath)
                val loadedRecognizer = Recognizer(loadedModel, AudioRecorder.SAMPLE_RATE_HZ.toFloat())
                synchronized(recognizerLock) {
                    if (closed) {
                        loadedRecognizer.close()
                        loadedModel.close()
                        return@withContext false
                    }
                    model = loadedModel
                    recognizer = loadedRecognizer
                }
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    override fun resetSession() {
        synchronized(recognizerLock) {
            if (closed) return
            finalizedSegments.clear()
            lastPartial = ""
            runCatching { recognizer?.reset() }
        }
    }

    override fun acceptAudio(pcm16Le: ByteArray, length: Int): String? {
        val evenLength = length and 0x7FFFFFFE
        if (evenLength <= 0) return null
        return synchronized(recognizerLock) {
            if (closed) return@synchronized null
            val rec = recognizer ?: return@synchronized null
            try {
                val complete = rec.acceptWaveForm(pcm16Le, evenLength)
                if (complete) {
                    val segment = extractJsonField(rec.result, "text")?.trim().orEmpty()
                    if (segment.isNotEmpty()) {
                        finalizedSegments += segment
                    }
                    lastPartial = ""
                } else {
                    val partial = extractJsonField(rec.partialResult, "partial")?.trim().orEmpty()
                    if (partial.isNotEmpty()) {
                        lastPartial = partial
                    }
                }
                buildCombinedTranscript().takeIf { it.isNotBlank() }
            } catch (_: Throwable) {
                null
            }
        }
    }

    override fun finishSession(): String {
        return synchronized(recognizerLock) {
            if (closed) return@synchronized ""
            val rec = recognizer ?: return@synchronized ""
            try {
                val tail = extractJsonField(rec.finalResult, "text")?.trim().orEmpty()
                if (tail.isNotEmpty() && finalizedSegments.lastOrNull() != tail) {
                    finalizedSegments += tail
                } else if (finalizedSegments.isEmpty() && lastPartial.isNotEmpty()) {
                    finalizedSegments += lastPartial
                }
                buildCombinedTranscript()
            } catch (_: Throwable) {
                buildCombinedTranscript()
            } finally {
                finalizedSegments.clear()
                lastPartial = ""
                runCatching { rec.reset() }
            }
        }
    }

    private fun buildCombinedTranscript(): String {
        val parts = if (lastPartial.isNotBlank()) {
            finalizedSegments + lastPartial
        } else {
            finalizedSegments
        }
        return parts.joinToString(" ").trim()
    }

    override fun close() {
        synchronized(recognizerLock) {
            closed = true
            runCatching { recognizer?.close() }
            runCatching { model?.close() }
            recognizer = null
            model = null
        }
    }

    companion object {
        internal fun extractJsonField(json: String?, key: String): String? {
            if (json.isNullOrBlank()) return null
            val needle = "\"$key\""
            val keyIdx = json.indexOf(needle)
            if (keyIdx < 0) return null
            val colonIdx = json.indexOf(':', keyIdx + needle.length)
            if (colonIdx < 0) return null
            val firstQuote = json.indexOf('"', colonIdx + 1)
            if (firstQuote < 0) return null
            val sb = StringBuilder()
            var i = firstQuote + 1
            while (i < json.length) {
                val c = json[i++]
                if (c == '"') return sb.toString()
                if (c == '\\' && i < json.length) {
                    sb.append(json[i++])
                } else {
                    sb.append(c)
                }
            }
            return null
        }
    }
}

/**
 * Fallback speech engine used in demo mode when the Vosk model is absent.
 * Allows typing search to continue seamlessly without crashing.
 */
class StubSpeechRecognizerEngine : SpeechRecognizerEngine {
    override val isFallback: Boolean = true
    override suspend fun ensureReady(): Boolean = false
    override fun resetSession() = Unit
    override fun acceptAudio(pcm16Le: ByteArray, length: Int): String? = null
    override fun finishSession(): String = ""
    override fun close() = Unit
}
