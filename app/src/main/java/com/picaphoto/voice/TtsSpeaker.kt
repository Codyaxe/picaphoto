package com.picaphoto.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * Offline-only Android TextToSpeech wrapper.
 * Selects only voices with isNetworkConnectionRequired == false; never uses cloud synthesis.
 */
class TtsSpeaker(context: Context) {

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    @Volatile
    private var offlineReady = false
    private var tts: TextToSpeech? = null

    val isOfflineVoiceAvailable: Boolean
        get() = offlineReady

    init {
        val appContext = context.applicationContext
        var engine: TextToSpeech? = null
        engine = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val localEngine = engine ?: return@TextToSpeech
                val offlineVoice = localEngine.voices
                    ?.firstOrNull { voice ->
                        !voice.isNetworkConnectionRequired &&
                            voice.locale.language.equals(Locale.ENGLISH.language, ignoreCase = true)
                    }
                    ?: localEngine.voices?.firstOrNull { !it.isNetworkConnectionRequired }

                if (offlineVoice != null) {
                    localEngine.voice = offlineVoice
                    localEngine.setPitch(1.08f)
                    localEngine.setSpeechRate(1.02f)
                    localEngine.setOnUtteranceProgressListener(
                        object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _isSpeaking.value = true
                            }

                            override fun onDone(utteranceId: String?) {
                                _isSpeaking.value = false
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _isSpeaking.value = false
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                _isSpeaking.value = false
                            }
                        },
                    )
                    offlineReady = true
                } else {
                    offlineReady = false
                }
            } else {
                offlineReady = false
            }
        }
        tts = engine
    }

    fun speakOffline(text: String): Boolean {
        val engine = tts ?: return false
        if (!offlineReady || text.isBlank()) return false
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_FEATURE_NETWORK_SYNTHESIS, "false")
        }
        val utteranceId = UUID.randomUUID().toString()
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        return result == TextToSpeech.SUCCESS
    }

    fun stop() {
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        offlineReady = false
        _isSpeaking.value = false
    }
}
