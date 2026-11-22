package com.picaphoto.voice

import android.content.Context
import androidx.annotation.StringRes
import com.picaphoto.R

data class VoiceLineEntry(
    val id: String,
    @StringRes val stringRes: Int,
    val defaultScript: String,
    val rawResourceName: String = id,
)

/**
 * Stable catalog of companion voice lines.
 * Drop optional .ogg clips into res/raw/<id>.ogg to override TTS with recorded voice acting.
 */
object VoiceLineCatalog {
    const val ID_GREET = "greet"
    const val ID_LISTENING = "listening"
    const val ID_SEARCHING = "searching"
    const val ID_FOUND_MANY = "found_many"
    const val ID_FOUND_FEW = "found_few"
    const val ID_NOT_FOUND = "not_found"
    const val ID_MIC_DENIED = "mic_denied"
    const val ID_TTS_MISSING = "tts_missing"
    const val ID_ERROR = "error"

    val entries: Map<String, VoiceLineEntry> = listOf(
        VoiceLineEntry(ID_GREET, R.string.voice_greet, "Hi! Tell me what photo you want to find."),
        VoiceLineEntry(ID_LISTENING, R.string.voice_listening, "I am listening! Go ahead."),
        VoiceLineEntry(ID_SEARCHING, R.string.voice_searching, "Looking through your memories…"),
        VoiceLineEntry(ID_FOUND_MANY, R.string.voice_found_many, "Found %1\$d matching photos!"),
        VoiceLineEntry(ID_FOUND_FEW, R.string.voice_found_few, "Here are %1\$d photos I found."),
        VoiceLineEntry(ID_NOT_FOUND, R.string.voice_not_found, "Hmm, I could not find any matching photos."),
        VoiceLineEntry(ID_MIC_DENIED, R.string.voice_mic_denied, "Microphone is off, so feel free to type your search."),
        VoiceLineEntry(ID_TTS_MISSING, R.string.voice_tts_missing, "Offline voice is unavailable, so I will reply here in text."),
        VoiceLineEntry(ID_ERROR, R.string.voice_error, "Oops, something went wrong. Want to try again?"),
    ).associateBy { it.id }

    fun resolveText(context: Context, id: String, vararg formatArgs: Any): String {
        val entry = entries[id] ?: return ""
        return try {
            if (formatArgs.isEmpty()) {
                context.getString(entry.stringRes)
            } else {
                context.getString(entry.stringRes, *formatArgs)
            }
        } catch (_: Throwable) {
            if (formatArgs.isEmpty()) entry.defaultScript else entry.defaultScript.format(*formatArgs)
        }
    }

    /** Looks up an optional res/raw/<id>.ogg resource ID, returning 0 if not bundled. */
    fun findRawResId(context: Context, id: String): Int {
        val entry = entries[id] ?: return 0
        return context.resources.getIdentifier(entry.rawResourceName, "raw", context.packageName)
    }
}
