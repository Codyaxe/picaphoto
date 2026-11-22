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
    private var model: Model? = null
    private var recognizer: Recognizer? = null

    override suspend fun ensureReady(): Boolean = initMutex.withLock {
        if (model != null && recognizer != null) return@withLock true
        withContext(Dispatchers.IO) {
            try {
                LibVosk.setLogLevel(LogLevel.WARNINGS)
                val dir = assetLoader.extractAssetDirectory(
                    assetDir = AssetLoader.VOSK_MODEL_DIR,
                    destDirName = "vosk-model-small-en-us",
                ) ?: return@withContext false

                val loadedModel = Model(dir.absolutePath)
                model = loadedModel
                recognizer = Recognizer(loadedModel, AudioRecorder.SAMPLE_RATE_HZ.toFloat())
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    override fun resetSession() {
        runCatching { recognizer?.reset() }
    }

    override fun acceptAudio(pcm16Le: ByteArray, length: Int): String? {
        val rec = recognizer ?: return null
        return try {
            val complete = rec.acceptWaveForm(pcm16Le, length)
            val json = if (complete) rec.result else rec.partialResult
            extractJsonField(json, if (complete) "text" else "partial")
        } catch (_: Throwable) {
            null
        }
    }

    override fun finishSession(): String {
        val rec = recognizer ?: return ""
        return try {
            val json = rec.finalResult
            extractJsonField(json, "text").orEmpty().trim()
        } catch (_: Throwable) {
            ""
        } finally {
            runCatching { rec.reset() }
        }
    }

    override fun close() {
        runCatching { recognizer?.close() }
        runCatching { model?.close() }
        recognizer = null
        model = null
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
