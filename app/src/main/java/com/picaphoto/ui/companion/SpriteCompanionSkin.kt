package com.picaphoto.ui.companion

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.picaphoto.R
import com.picaphoto.ui.design.DesignTokens
import kotlinx.coroutines.delay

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

/**
 * Renders the Figma Pica character sprites (`pica_eyes_open` and `pica_eyes_closed`)
 * with gentle idle bobbing, natural blink loop, expression switching, and speech motion.
 */
class PicaFigmaCompanionSkin(
    private val openEyesResId: Int,
    private val closedEyesResId: Int,
) : CompanionSkin {

    @Composable
    override fun Render(
        expression: CompanionExpression,
        mouthOpen: Float,
        modifier: Modifier,
    ) {
        val cd = stringResource(R.string.companion_avatar_cd)
        val infinite = rememberInfiniteTransition(label = "pica_idle")
        val bobPhase by infinite.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = DesignTokens.Motion.bobCycleMs,
                    easing = DesignTokens.Motion.standardEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pica_bob",
        )

        var isBlinking by remember { mutableStateOf(false) }
        LaunchedEffect(expression) {
            while (true) {
                delay(DesignTokens.Motion.blinkCycleMs.toLong())
                if (expression != CompanionExpression.HAPPY) {
                    isBlinking = true
                    delay(DesignTokens.Motion.blinkHoldMs.toLong())
                    isBlinking = false
                }
            }
        }

        val showClosedEyes = expression == CompanionExpression.HAPPY || isBlinking
        val targetResId = if (showClosedEyes) closedEyesResId else openEyesResId
        val talkBounce = 1f + mouthOpen.coerceIn(0f, 1f) * 0.025f

        Box(
            modifier = modifier.graphicsLayer {
                translationY = bobPhase * 4f
                scaleX = talkBounce
                scaleY = talkBounce
            },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Crossfade(
                targetState = targetResId,
                animationSpec = tween(
                    durationMillis = DesignTokens.Motion.fastMs,
                    easing = DesignTokens.Motion.standardEasing,
                ),
                label = "pica_eye_crossfade",
            ) { resId ->
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = cd,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomCenter,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
