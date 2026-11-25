package com.picaphoto.ui.companion

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import com.picaphoto.R
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import kotlinx.coroutines.delay

/**
 * Original procedural anime-style companion avatar rendered with Compose Canvas only.
 * Supports all 6 expressions, periodic blinking, gentle idle bobbing, and lip-flap via [mouthOpen].
 */
object MockupCompanionSkin : CompanionSkin {

    @Composable
    override fun Render(
        expression: CompanionExpression,
        mouthOpen: Float,
        modifier: Modifier,
    ) {
        val isDark = PicaphotoTheme.isDarkTheme
        val cd = stringResource(R.string.companion_avatar_cd)

        val infinite = rememberInfiniteTransition(label = "companion_idle")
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
            label = "bob",
        )
        val listenPulse by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = DesignTokens.Motion.slowMs * 2,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "listen_pulse",
        )

        var blinkAmount by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(expression) {
            while (true) {
                delay(DesignTokens.Motion.blinkCycleMs.toLong())
                if (expression != CompanionExpression.HAPPY && expression != CompanionExpression.ERROR) {
                    blinkAmount = 1f
                    delay(DesignTokens.Motion.blinkHoldMs.toLong())
                    blinkAmount = 0f
                }
            }
        }

        val clampedMouth = mouthOpen.coerceIn(0f, 1f)
        val palette = DesignTokens.CompanionPalette
        val auraColor = if (isDark) palette.auraDark else palette.auraLight

        Canvas(
            modifier = modifier.semantics { contentDescription = cd },
        ) {
            val s = minOf(size.width, size.height)
            val cx = size.width / 2f
            val cy = size.height / 2f + bobPhase * (s * 0.025f)
            val strokeW = (s * 0.024f).coerceAtLeast(1.5f)

            // Background aura circle
            drawCircle(
                color = auraColor,
                radius = s * 0.46f,
                center = Offset(cx, size.height / 2f),
            )

            // Subtle pulsing halo while listening
            if (expression == CompanionExpression.LISTENING) {
                drawCircle(
                    color = palette.ribbon.copy(alpha = (1f - listenPulse) * 0.45f),
                    radius = s * (0.43f + listenPulse * 0.06f),
                    center = Offset(cx, size.height / 2f),
                    style = Stroke(width = strokeW),
                )
            }

            // Back hair silhouette
            drawOval(
                color = palette.hairShadow,
                topLeft = Offset(cx - s * 0.34f, cy - s * 0.32f),
                size = Size(s * 0.68f, s * 0.68f),
            )
            drawOval(
                color = palette.hairBase,
                topLeft = Offset(cx - s * 0.33f, cy - s * 0.34f),
                size = Size(s * 0.66f, s * 0.60f),
            )

            // Neck & soft collar hint
            drawRoundRect(
                color = palette.skinShadow,
                topLeft = Offset(cx - s * 0.06f, cy + s * 0.21f),
                size = Size(s * 0.12f, s * 0.10f),
                cornerRadius = CornerRadius(s * 0.04f, s * 0.04f),
            )
            drawArc(
                color = palette.ribbon,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - s * 0.18f, cy + s * 0.27f),
                size = Size(s * 0.36f, s * 0.22f),
            )

            // Face base
            drawOval(
                color = palette.skinBase,
                topLeft = Offset(cx - s * 0.24f, cy - s * 0.21f),
                size = Size(s * 0.48f, s * 0.47f),
            )
            drawOval(
                color = palette.outline,
                topLeft = Offset(cx - s * 0.24f, cy - s * 0.21f),
                size = Size(s * 0.48f, s * 0.47f),
                style = Stroke(width = strokeW * 0.8f),
            )

            // Rosy cheek blush
            val blushAlpha = if (expression == CompanionExpression.HAPPY) 0.65f else 0.40f
            drawOval(
                color = palette.blush.copy(alpha = blushAlpha),
                topLeft = Offset(cx - s * 0.19f, cy + s * 0.07f),
                size = Size(s * 0.10f, s * 0.055f),
            )
            drawOval(
                color = palette.blush.copy(alpha = blushAlpha),
                topLeft = Offset(cx + s * 0.09f, cy + s * 0.07f),
                size = Size(s * 0.10f, s * 0.055f),
            )

            // Eyes & Eyebrows
            drawEyesAndBrows(
                cx = cx,
                cy = cy,
                s = s,
                strokeW = strokeW,
                expression = expression,
                blinkAmount = blinkAmount,
            )

            // Mouth (animated by mouthOpen)
            drawMouth(
                cx = cx,
                cy = cy,
                s = s,
                strokeW = strokeW,
                expression = expression,
                mouthOpen = clampedMouth,
            )

            // Front hair bangs & side locks
            drawFrontHair(cx = cx, cy = cy, s = s, strokeW = strokeW)
        }
    }

    private fun DrawScope.drawEyesAndBrows(
        cx: Float,
        cy: Float,
        s: Float,
        strokeW: Float,
        expression: CompanionExpression,
        blinkAmount: Float,
    ) {
        val palette = DesignTokens.CompanionPalette
        val leftX = cx - s * 0.105f
        val rightX = cx + s * 0.105f
        val eyeY = cy + s * 0.005f
        val eyeW = s * 0.095f
        val eyeH = s * 0.115f

        when {
            expression == CompanionExpression.HAPPY -> {
                // Joyful curved ^ ^ eyes
                for (ex in listOf(leftX, rightX)) {
                    val arcPath = Path().apply {
                        moveTo(ex - eyeW * 0.48f, eyeY + eyeH * 0.1f)
                        quadraticTo(ex, eyeY - eyeH * 0.42f, ex + eyeW * 0.48f, eyeY + eyeH * 0.1f)
                    }
                    drawPath(
                        path = arcPath,
                        color = palette.outline,
                        style = Stroke(width = strokeW * 1.15f, cap = StrokeCap.Round),
                    )
                }
            }
            expression == CompanionExpression.ERROR -> {
                // Expressive > < eyes
                val leftPath = Path().apply {
                    moveTo(leftX - eyeW * 0.35f, eyeY - eyeH * 0.25f)
                    lineTo(leftX + eyeW * 0.35f, eyeY)
                    lineTo(leftX - eyeW * 0.35f, eyeY + eyeH * 0.25f)
                }
                val rightPath = Path().apply {
                    moveTo(rightX + eyeW * 0.35f, eyeY - eyeH * 0.25f)
                    lineTo(rightX - eyeW * 0.35f, eyeY)
                    lineTo(rightX + eyeW * 0.35f, eyeY + eyeH * 0.25f)
                }
                val style = Stroke(width = strokeW * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(leftPath, palette.outline, style = style)
                drawPath(rightPath, palette.outline, style = style)
            }
            blinkAmount > 0.5f -> {
                // Closed blink lines
                for (ex in listOf(leftX, rightX)) {
                    drawLine(
                        color = palette.outline,
                        start = Offset(ex - eyeW * 0.45f, eyeY + eyeH * 0.05f),
                        end = Offset(ex + eyeW * 0.45f, eyeY + eyeH * 0.05f),
                        strokeWidth = strokeW * 1.1f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            else -> {
                val gazeOffsetX = if (expression == CompanionExpression.THINKING) s * 0.018f else 0f
                val gazeOffsetY = if (expression == CompanionExpression.THINKING) -s * 0.014f else 0f
                val irisScale = if (expression == CompanionExpression.LISTENING) 1.08f else 1.0f

                for (ex in listOf(leftX, rightX)) {
                    // Sclera
                    drawOval(
                        color = palette.eyeSclera,
                        topLeft = Offset(ex - eyeW / 2f, eyeY - eyeH / 2f),
                        size = Size(eyeW, eyeH),
                    )
                    // Iris
                    val iw = eyeW * 0.72f * irisScale
                    val ih = eyeH * 0.78f * irisScale
                    drawOval(
                        color = palette.eyeIris,
                        topLeft = Offset(ex - iw / 2f + gazeOffsetX, eyeY - ih / 2f + gazeOffsetY),
                        size = Size(iw, ih),
                    )
                    // Pupil
                    val pw = iw * 0.52f
                    val ph = ih * 0.52f
                    drawOval(
                        color = palette.eyePupil,
                        topLeft = Offset(ex - pw / 2f + gazeOffsetX, eyeY - ph / 2f + gazeOffsetY),
                        size = Size(pw, ph),
                    )
                    // Upper anime eyelash arc
                    drawArc(
                        color = palette.outline,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(ex - eyeW * 0.54f, eyeY - eyeH * 0.54f),
                        size = Size(eyeW * 1.08f, eyeH * 0.9f),
                        style = Stroke(width = strokeW * 1.25f, cap = StrokeCap.Round),
                    )
                    // Dual anime highlights
                    drawCircle(
                        color = palette.eyeSparkle,
                        radius = s * 0.017f,
                        center = Offset(ex - eyeW * 0.16f + gazeOffsetX * 0.5f, eyeY - eyeH * 0.18f),
                    )
                    drawCircle(
                        color = palette.eyeSparkle,
                        radius = s * 0.009f,
                        center = Offset(ex + eyeW * 0.16f + gazeOffsetX * 0.5f, eyeY + eyeH * 0.16f),
                    )
                }
            }
        }

        // Eyebrows per expression
        val browY = eyeY - eyeH * 0.78f
        val browW = eyeW * 0.42f
        val browStroke = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round)
        when (expression) {
            CompanionExpression.LISTENING -> {
                drawLine(palette.hairShadow, Offset(leftX - browW, browY - s * 0.015f), Offset(leftX + browW, browY - s * 0.022f), browStroke.width, StrokeCap.Round)
                drawLine(palette.hairShadow, Offset(rightX - browW, browY - s * 0.022f), Offset(rightX + browW, browY - s * 0.015f), browStroke.width, StrokeCap.Round)
            }
            CompanionExpression.THINKING -> {
                drawLine(palette.hairShadow, Offset(leftX - browW, browY), Offset(leftX + browW, browY - s * 0.016f), browStroke.width, StrokeCap.Round)
                drawLine(palette.hairShadow, Offset(rightX - browW, browY - s * 0.025f), Offset(rightX + browW, browY - s * 0.010f), browStroke.width, StrokeCap.Round)
            }
            CompanionExpression.NOT_FOUND, CompanionExpression.ERROR -> {
                drawLine(palette.hairShadow, Offset(leftX - browW, browY + s * 0.012f), Offset(leftX + browW, browY - s * 0.014f), browStroke.width, StrokeCap.Round)
                drawLine(palette.hairShadow, Offset(rightX - browW, browY - s * 0.014f), Offset(rightX + browW, browY + s * 0.012f), browStroke.width, StrokeCap.Round)
            }
            else -> {
                drawLine(palette.hairShadow, Offset(leftX - browW, browY), Offset(leftX + browW, browY - s * 0.008f), browStroke.width, StrokeCap.Round)
                drawLine(palette.hairShadow, Offset(rightX - browW, browY - s * 0.008f), Offset(rightX + browW, browY), browStroke.width, StrokeCap.Round)
            }
        }
    }

    private fun DrawScope.drawMouth(
        cx: Float,
        cy: Float,
        s: Float,
        strokeW: Float,
        expression: CompanionExpression,
        mouthOpen: Float,
    ) {
        val palette = DesignTokens.CompanionPalette
        val mouthY = cy + s * 0.145f

        if (mouthOpen > 0.08f) {
            val mw = s * (0.065f + mouthOpen * 0.045f)
            val mh = s * (0.028f + mouthOpen * 0.072f)
            drawOval(
                color = palette.mouthInterior,
                topLeft = Offset(cx - mw / 2f, mouthY - mh * 0.35f),
                size = Size(mw, mh),
            )
            drawOval(
                color = palette.mouthStroke,
                topLeft = Offset(cx - mw / 2f, mouthY - mh * 0.35f),
                size = Size(mw, mh),
                style = Stroke(width = strokeW * 0.8f),
            )
            return
        }

        val mouthStyle = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round)
        when (expression) {
            CompanionExpression.HAPPY -> {
                val p = Path().apply {
                    moveTo(cx - s * 0.062f, mouthY - s * 0.01f)
                    quadraticTo(cx, mouthY + s * 0.065f, cx + s * 0.062f, mouthY - s * 0.01f)
                }
                drawPath(p, palette.mouthInterior)
                drawPath(p, palette.mouthStroke, style = mouthStyle)
            }
            CompanionExpression.LISTENING -> {
                drawCircle(
                    color = palette.mouthInterior,
                    radius = s * 0.025f,
                    center = Offset(cx, mouthY + s * 0.006f),
                )
                drawCircle(
                    color = palette.mouthStroke,
                    radius = s * 0.025f,
                    center = Offset(cx, mouthY + s * 0.006f),
                    style = mouthStyle,
                )
            }
            CompanionExpression.THINKING -> {
                val p = Path().apply {
                    moveTo(cx - s * 0.042f, mouthY + s * 0.01f)
                    quadraticTo(cx - s * 0.015f, mouthY - s * 0.012f, cx + s * 0.012f, mouthY + s * 0.008f)
                    quadraticTo(cx + s * 0.032f, mouthY + s * 0.02f, cx + s * 0.048f, mouthY)
                }
                drawPath(p, palette.mouthStroke, style = mouthStyle)
            }
            CompanionExpression.NOT_FOUND -> {
                val p = Path().apply {
                    moveTo(cx - s * 0.042f, mouthY + s * 0.02f)
                    quadraticTo(cx, mouthY - s * 0.018f, cx + s * 0.042f, mouthY + s * 0.02f)
                }
                drawPath(p, palette.mouthStroke, style = mouthStyle)
            }
            CompanionExpression.ERROR -> {
                val p = Path().apply {
                    moveTo(cx - s * 0.048f, mouthY + s * 0.014f)
                    quadraticTo(cx - s * 0.024f, mouthY - s * 0.014f, cx, mouthY + s * 0.012f)
                    quadraticTo(cx + s * 0.024f, mouthY - s * 0.014f, cx + s * 0.048f, mouthY + s * 0.014f)
                }
                drawPath(p, palette.mouthStroke, style = mouthStyle)
            }
            CompanionExpression.IDLE -> {
                val p = Path().apply {
                    moveTo(cx - s * 0.048f, mouthY)
                    quadraticTo(cx, mouthY + s * 0.04f, cx + s * 0.048f, mouthY)
                }
                drawPath(p, palette.mouthStroke, style = mouthStyle)
            }
        }
    }

    private fun DrawScope.drawFrontHair(cx: Float, cy: Float, s: Float, strokeW: Float) {
        val palette = DesignTokens.CompanionPalette

        // Layered anime bangs
        val bangs = Path().apply {
            moveTo(cx - s * 0.27f, cy - s * 0.06f)
            quadraticTo(cx - s * 0.28f, cy - s * 0.34f, cx, cy - s * 0.35f)
            quadraticTo(cx + s * 0.28f, cy - s * 0.34f, cx + s * 0.27f, cy - s * 0.06f)
            lineTo(cx + s * 0.20f, cy - s * 0.14f)
            lineTo(cx + s * 0.14f, cy - s * 0.07f)
            lineTo(cx + s * 0.06f, cy - s * 0.15f)
            lineTo(cx - s * 0.01f, cy - s * 0.065f)
            lineTo(cx - s * 0.09f, cy - s * 0.15f)
            lineTo(cx - s * 0.17f, cy - s * 0.075f)
            lineTo(cx - s * 0.21f, cy - s * 0.14f)
            close()
        }
        drawPath(bangs, palette.hairBase)
        drawPath(bangs, palette.outline, style = Stroke(width = strokeW * 0.7f, join = StrokeJoin.Round))

        // Gloss highlight band across bangs
        drawArc(
            color = palette.hairHighlight.copy(alpha = 0.75f),
            startAngle = 215f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(cx - s * 0.20f, cy - s * 0.28f),
            size = Size(s * 0.40f, s * 0.16f),
            style = Stroke(width = strokeW * 1.4f, cap = StrokeCap.Round),
        )

        // Playful ahoge strand on top
        val ahoge = Path().apply {
            moveTo(cx, cy - s * 0.34f)
            quadraticTo(cx - s * 0.05f, cy - s * 0.45f, cx + s * 0.07f, cy - s * 0.42f)
        }
        drawPath(ahoge, palette.hairBase, style = Stroke(width = strokeW * 1.3f, cap = StrokeCap.Round))

        // Small ribbon accessory on right hair lock
        drawCircle(
            color = palette.ribbon,
            radius = s * 0.038f,
            center = Offset(cx + s * 0.22f, cy - s * 0.21f),
        )
        drawCircle(
            color = palette.eyeSparkle,
            radius = s * 0.012f,
            center = Offset(cx + s * 0.22f, cy - s * 0.21f),
        )
    }
}
