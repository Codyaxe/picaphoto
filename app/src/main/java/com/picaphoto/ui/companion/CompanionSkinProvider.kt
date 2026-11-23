package com.picaphoto.ui.companion

import android.content.Context

/**
 * Automatically selects [SpriteCompanionSkin] when all six `companion_*` drawables exist,
 * else [PicaFigmaCompanionSkin] when Figma sprites (`pica_eyes_open`, `pica_eyes_closed`) exist,
 * otherwise falls back to [MockupCompanionSkin].
 */
object CompanionSkinProvider {

    val REQUIRED_DRAWABLE_NAMES: Map<CompanionExpression, String> = mapOf(
        CompanionExpression.IDLE to "companion_idle",
        CompanionExpression.LISTENING to "companion_listening",
        CompanionExpression.THINKING to "companion_thinking",
        CompanionExpression.HAPPY to "companion_happy",
        CompanionExpression.NOT_FOUND to "companion_not_found",
        CompanionExpression.ERROR to "companion_error",
    )

    const val OPTIONAL_MOUTH_OVERLAY_NAME = "companion_mouth_open"
    const val FIGMA_OPEN_EYES_NAME = "pica_eyes_open"
    const val FIGMA_CLOSED_EYES_NAME = "pica_eyes_closed"

    fun resolve(context: Context): CompanionSkin {
        val resources = context.resources
        val pkg = context.packageName

        val resolved = LinkedHashMap<CompanionExpression, Int>(REQUIRED_DRAWABLE_NAMES.size)
        var hasAllSix = true
        for ((expression, name) in REQUIRED_DRAWABLE_NAMES) {
            val id = resources.getIdentifier(name, "drawable", pkg)
            if (id == 0) {
                hasAllSix = false
                break
            }
            resolved[expression] = id
        }

        if (hasAllSix) {
            val mouthOverlayId = resources.getIdentifier(OPTIONAL_MOUTH_OVERLAY_NAME, "drawable", pkg)
            return SpriteCompanionSkin(
                expressionResIds = resolved,
                mouthOpenResId = mouthOverlayId,
            )
        }

        val openId = resources.getIdentifier(FIGMA_OPEN_EYES_NAME, "drawable", pkg)
        val closedId = resources.getIdentifier(FIGMA_CLOSED_EYES_NAME, "drawable", pkg)
        if (openId != 0 && closedId != 0) {
            return PicaFigmaCompanionSkin(
                openEyesResId = openId,
                closedEyesResId = closedId,
            )
        }

        return MockupCompanionSkin
    }
}
