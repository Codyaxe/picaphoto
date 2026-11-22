package com.picaphoto.voice

import android.content.Context
import com.picaphoto.ui.companion.CompanionExpression

data class CompanionReply(
    val expression: CompanionExpression,
    val voiceLineId: String,
    val bubbleText: String,
    val spokenText: String,
)

/**
 * Pure mapping from app events to companion expression, catalog voice line ID,
 * speech bubble copy, and optional dynamic spoken text (person/place names).
 */
class CompanionLogic(private val context: Context) {

    fun greet(): CompanionReply {
        val text = VoiceLineCatalog.resolveText(context, VoiceLineCatalog.ID_GREET)
        return CompanionReply(
            expression = CompanionExpression.IDLE,
            voiceLineId = VoiceLineCatalog.ID_GREET,
            bubbleText = text,
            spokenText = text,
        )
    }

    fun listening(): CompanionReply {
        val text = VoiceLineCatalog.resolveText(context, VoiceLineCatalog.ID_LISTENING)
        return CompanionReply(
            expression = CompanionExpression.LISTENING,
            voiceLineId = VoiceLineCatalog.ID_LISTENING,
            bubbleText = text,
            spokenText = text,
        )
    }

    fun thinking(): CompanionReply {
        val text = VoiceLineCatalog.resolveText(context, VoiceLineCatalog.ID_SEARCHING)
        return CompanionReply(
            expression = CompanionExpression.THINKING,
            voiceLineId = VoiceLineCatalog.ID_SEARCHING,
            bubbleText = text,
            spokenText = text,
        )
    }

    fun found(
        count: Int,
        personName: String? = null,
        placeName: String? = null,
    ): CompanionReply {
        val id = if (count >= 5) VoiceLineCatalog.ID_FOUND_MANY else VoiceLineCatalog.ID_FOUND_FEW
        val baseText = VoiceLineCatalog.resolveText(context, id, count)
        val suffix = buildString {
            if (!personName.isNullOrBlank()) append(" with $personName")
            if (!placeName.isNullOrBlank()) append(" in $placeName")
        }
        val spoken = if (suffix.isNotEmpty()) "$baseText$suffix." else baseText
        return CompanionReply(
            expression = CompanionExpression.HAPPY,
            voiceLineId = id,
            bubbleText = spoken,
            spokenText = spoken,
        )
    }

    fun notFound(): CompanionReply {
        val text = VoiceLineCatalog.resolveText(context, VoiceLineCatalog.ID_NOT_FOUND)
        return CompanionReply(
            expression = CompanionExpression.NOT_FOUND,
            voiceLineId = VoiceLineCatalog.ID_NOT_FOUND,
            bubbleText = text,
            spokenText = text,
        )
    }

    fun micDenied(): CompanionReply {
        val text = VoiceLineCatalog.resolveText(context, VoiceLineCatalog.ID_MIC_DENIED)
        return CompanionReply(
            expression = CompanionExpression.IDLE,
            voiceLineId = VoiceLineCatalog.ID_MIC_DENIED,
            bubbleText = text,
            spokenText = text,
        )
    }

    fun ttsMissing(): CompanionReply {
        val text = VoiceLineCatalog.resolveText(context, VoiceLineCatalog.ID_TTS_MISSING)
        return CompanionReply(
            expression = CompanionExpression.IDLE,
            voiceLineId = VoiceLineCatalog.ID_TTS_MISSING,
            bubbleText = text,
            spokenText = text,
        )
    }

    fun error(): CompanionReply {
        val text = VoiceLineCatalog.resolveText(context, VoiceLineCatalog.ID_ERROR)
        return CompanionReply(
            expression = CompanionExpression.ERROR,
            voiceLineId = VoiceLineCatalog.ID_ERROR,
            bubbleText = text,
            spokenText = text,
        )
    }
}
