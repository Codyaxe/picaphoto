package com.picaphoto.ui.companion

import android.content.Context

/**
 * Automatically selects [SpriteCompanionSkin] when ALL six sprite drawables are present
 * in res/drawable-nodpi; otherwise falls back to [MockupCompanionSkin].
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

    fun resolve(context: Context): CompanionSkin {
        val resources = context.resources
        val pkg = context.packageName

        val resolved = LinkedHashMap<CompanionExpression, Int>(REQUIRED_DRAWABLE_NAMES.size)
        for ((expression, name) in REQUIRED_DRAWABLE_NAMES) {
            val id = resources.getIdentifier(name, "drawable", pkg)
            if (id == 0) {
                return MockupCompanionSkin
            }
            resolved[expression] = id
        }

        val mouthOverlayId = resources.getIdentifier(OPTIONAL_MOUTH_OVERLAY_NAME, "drawable", pkg)
        return SpriteCompanionSkin(
            expressionResIds = resolved,
            mouthOpenResId = mouthOverlayId,
        )
    }
}
