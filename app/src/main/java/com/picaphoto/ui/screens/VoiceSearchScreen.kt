package com.picaphoto.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.picaphoto.R
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme

/**
 * Implements Figma "Voice Search Screen" (node 39:2).
 */
@Composable
fun VoiceSearchScreen(
    partialTranscript: String?,
    micAmplitude: Float,
    onStopAndSearch: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "voice_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = DesignTokens.Motion.slowMs * 2),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mic_halo",
    )
    val dynamicScale = pulse + micAmplitude.coerceIn(0f, 1f) * 0.16f

    val bubbleText = if (partialTranscript.isNullOrBlank()) {
        stringResource(R.string.voice_screen_prompt)
    } else {
        partialTranscript
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignTokens.LightColors.onBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = DesignTokens.Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(27.dp),
        ) {
            // Speech bubble with downward tail pointing toward Pica
            val bubbleBg = if (PicaphotoTheme.isDarkTheme) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                DesignTokens.picaWhite
            }
            val bubbleTextColor = if (PicaphotoTheme.isDarkTheme) {
                MaterialTheme.colorScheme.onSurface
            } else {
                DesignTokens.LightColors.onBackground
            }
            Box(
                modifier = Modifier.width(234.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Image(
                    painter = painterResource(id = AppIcons.Drawables.VoiceBubbleTail),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(bubbleBg),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = 58.dp, y = 16.dp)
                        .size(width = 21.dp, height = 19.dp),
                )
                Surface(
                    shape = RoundedCornerShape(DesignTokens.Radii.speech),
                    color = bubbleBg,
                    shadowElevation = DesignTokens.Elevation.bubble,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = DesignTokens.Spacing.s15),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = bubbleText,
                            style = MaterialTheme.typography.titleSmall,
                            color = bubbleTextColor,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // 200dp circular Pica avatar
            Box(
                modifier = Modifier
                    .size(DesignTokens.ComponentSize.voiceAvatarSize)
                    .clip(CircleShape)
                    .background(PicaphotoTheme.extendedColors.avatarBg),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Image(
                    painter = painterResource(id = AppIcons.Drawables.PicaEyesClosed),
                    contentDescription = stringResource(R.string.companion_avatar_cd),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Pulsing glowing mic & "I'm Listening..."
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(DesignTokens.ComponentSize.voiceMicOuter)
                        .clip(CircleShape)
                        .clickable(onClick = onStopAndSearch),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(DesignTokens.ComponentSize.voiceMicOuter)
                            .graphicsLayer {
                                scaleX = dynamicScale
                                scaleY = dynamicScale
                            }
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        DesignTokens.LightColors.primary.copy(alpha = 0.92f),
                                        DesignTokens.LightColors.primary.copy(alpha = 0.45f),
                                        Color.Transparent,
                                    ),
                                ),
                                shape = CircleShape,
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .size(DesignTokens.ComponentSize.voiceMicInner)
                            .clip(CircleShape)
                            .background(DesignTokens.LightColors.onBackground.copy(alpha = 0.5f)),
                    )
                    Image(
                        painter = painterResource(id = AppIcons.Drawables.VoiceMicLarge),
                        contentDescription = stringResource(R.string.voice_screen_listening),
                        modifier = Modifier.size(width = 44.dp, height = 70.dp),
                    )
                }

                val voiceFg = if (PicaphotoTheme.isDarkTheme) DesignTokens.picaLavender else DesignTokens.picaWhite
                Text(
                    text = stringResource(R.string.voice_screen_listening),
                    style = MaterialTheme.typography.headlineSmall,
                    color = voiceFg,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Bottom action pills: "Send" (when speech detected) + "× Cancel"
        val voiceFg = if (PicaphotoTheme.isDarkTheme) DesignTokens.picaLavender else DesignTokens.picaWhite
        val voiceTint = if (PicaphotoTheme.isDarkTheme) ColorFilter.tint(DesignTokens.picaLavender) else null
        Row(
            modifier = Modifier
                .padding(bottom = 52.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .width(if (!partialTranscript.isNullOrBlank()) 148.dp else 204.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(DesignTokens.Radii.cta))
                    .background(DesignTokens.DarkColors.surfaceVariant)
                    .border(
                        width = DesignTokens.ComponentSize.borderThin,
                        color = DesignTokens.LightColors.strokeLight,
                        shape = RoundedCornerShape(DesignTokens.Radii.cta),
                    )
                    .clickable(onClick = onCancel),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                ) {
                    Image(
                        painter = painterResource(id = AppIcons.Drawables.CancelX),
                        contentDescription = null,
                        colorFilter = voiceTint,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.titleMedium,
                        color = voiceFg,
                    )
                }
            }

            if (!partialTranscript.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .width(148.dp)
                        .height(56.dp)
                        .clip(RoundedCornerShape(DesignTokens.Radii.cta))
                        .background(DesignTokens.LightColors.primary)
                        .border(
                            width = DesignTokens.ComponentSize.borderThin,
                            color = DesignTokens.LightColors.strokeLight,
                            shape = RoundedCornerShape(DesignTokens.Radii.cta),
                        )
                        .clickable(onClick = onStopAndSearch),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = voiceFg,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.action_send),
                            style = MaterialTheme.typography.titleMedium,
                            color = voiceFg,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Voice Search (39:2)")
@Composable
private fun VoiceSearchPreview() {
    PicaphotoTheme(darkTheme = false) {
        VoiceSearchScreen(
            partialTranscript = null,
            micAmplitude = 0.3f,
            onStopAndSearch = {},
            onCancel = {},
        )
    }
}
