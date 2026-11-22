package com.picaphoto.ui.companion

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.picaphoto.R
import com.picaphoto.ui.design.DesignTokens

/**
 * Renders final companion art sprites dropped into res/drawable-nodpi:
 * companion_idle, companion_listening, companion_thinking, companion_happy,
 * companion_not_found, companion_error, plus optional companion_mouth_open overlay.
 */
class SpriteCompanionSkin(
    private val expressionResIds: Map<CompanionExpression, Int>,
    private val mouthOpenResId: Int,
) : CompanionSkin {

    @Composable
    override fun Render(
        expression: CompanionExpression,
        mouthOpen: Float,
        modifier: Modifier,
    ) {
        val cd = stringResource(R.string.companion_avatar_cd)
        val mouthAlpha = mouthOpen.coerceIn(0f, 1f)

        Box(
            modifier = modifier,
            contentAlignment = Alignment.BottomCenter,
        ) {
            Crossfade(
                targetState = expression,
                animationSpec = tween(
                    durationMillis = DesignTokens.Motion.normalMs,
                    easing = DesignTokens.Motion.standardEasing,
                ),
                label = "companion_sprite_crossfade",
            ) { currentExpression ->
                val resId = expressionResIds[currentExpression]
                    ?: expressionResIds.getValue(CompanionExpression.IDLE)
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = cd,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomCenter,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (mouthOpenResId != 0 && mouthAlpha > 0.05f) {
                Image(
                    painter = painterResource(id = mouthOpenResId),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = mouthAlpha },
                )
            }
        }
    }
}
