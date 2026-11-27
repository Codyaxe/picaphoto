package com.picaphoto.ui.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LightColorScheme = lightColorScheme(
    primary = DesignTokens.LightColors.primary,
    onPrimary = DesignTokens.LightColors.onPrimary,
    primaryContainer = DesignTokens.LightColors.primaryContainer,
    onPrimaryContainer = DesignTokens.LightColors.onPrimaryContainer,
    secondary = DesignTokens.LightColors.secondary,
    onSecondary = DesignTokens.LightColors.onSecondary,
    secondaryContainer = DesignTokens.LightColors.secondaryContainer,
    onSecondaryContainer = DesignTokens.LightColors.onSecondaryContainer,
    tertiary = DesignTokens.LightColors.tertiary,
    onTertiary = DesignTokens.LightColors.onTertiary,
    tertiaryContainer = DesignTokens.LightColors.tertiaryContainer,
    onTertiaryContainer = DesignTokens.LightColors.onTertiaryContainer,
    background = DesignTokens.LightColors.background,
    onBackground = DesignTokens.LightColors.onBackground,
    surface = DesignTokens.LightColors.surface,
    onSurface = DesignTokens.LightColors.onSurface,
    surfaceVariant = DesignTokens.LightColors.surfaceVariant,
    onSurfaceVariant = DesignTokens.LightColors.onSurfaceVariant,
    surfaceContainerLow = DesignTokens.LightColors.surfaceContainerLow,
    surfaceContainer = DesignTokens.LightColors.surfaceContainer,
    surfaceContainerHigh = DesignTokens.LightColors.surfaceContainerHigh,
    outline = DesignTokens.LightColors.outline,
    outlineVariant = DesignTokens.LightColors.outlineVariant,
    error = DesignTokens.LightColors.error,
    onError = DesignTokens.LightColors.onError,
    errorContainer = DesignTokens.LightColors.errorContainer,
    onErrorContainer = DesignTokens.LightColors.onErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = DesignTokens.DarkColors.primary,
    onPrimary = DesignTokens.DarkColors.onPrimary,
    primaryContainer = DesignTokens.DarkColors.primaryContainer,
    onPrimaryContainer = DesignTokens.DarkColors.onPrimaryContainer,
    secondary = DesignTokens.DarkColors.secondary,
    onSecondary = DesignTokens.DarkColors.onSecondary,
    secondaryContainer = DesignTokens.DarkColors.secondaryContainer,
    onSecondaryContainer = DesignTokens.DarkColors.onSecondaryContainer,
    tertiary = DesignTokens.DarkColors.tertiary,
    onTertiary = DesignTokens.DarkColors.onTertiary,
    tertiaryContainer = DesignTokens.DarkColors.tertiaryContainer,
    onTertiaryContainer = DesignTokens.DarkColors.onTertiaryContainer,
    background = DesignTokens.DarkColors.background,
    onBackground = DesignTokens.DarkColors.onBackground,
    surface = DesignTokens.DarkColors.surface,
    onSurface = DesignTokens.DarkColors.onSurface,
    surfaceVariant = DesignTokens.DarkColors.surfaceVariant,
    onSurfaceVariant = DesignTokens.DarkColors.onSurfaceVariant,
    surfaceContainerLow = DesignTokens.DarkColors.surfaceContainerLow,
    surfaceContainer = DesignTokens.DarkColors.surfaceContainer,
    surfaceContainerHigh = DesignTokens.DarkColors.surfaceContainerHigh,
    outline = DesignTokens.DarkColors.outline,
    outlineVariant = DesignTokens.DarkColors.outlineVariant,
    error = DesignTokens.DarkColors.error,
    onError = DesignTokens.DarkColors.onError,
    errorContainer = DesignTokens.DarkColors.errorContainer,
    onErrorContainer = DesignTokens.DarkColors.onErrorContainer,
)

private val LightExtendedColors = ExtendedColors(
    warningContainer = DesignTokens.LightColors.warningContainer,
    onWarningContainer = DesignTokens.LightColors.onWarningContainer,
    successContainer = DesignTokens.LightColors.successContainer,
    onSuccessContainer = DesignTokens.LightColors.onSuccessContainer,
    surfaceAccent = DesignTokens.LightColors.secondaryContainer,
    mutedText = DesignTokens.LightColors.mutedText,
    avatarBg = DesignTokens.LightColors.avatarViolet,
    primarySoft = DesignTokens.LightColors.tertiaryContainer,
    heroTextBrush = DesignTokens.Gradients.heroText,
    buttonBrush = DesignTokens.Gradients.properButton,
    aiBrush = DesignTokens.Gradients.aiAccent,
    headerScrimBrush = DesignTokens.Gradients.headerScrim,
    cameraWordmarkBrush = DesignTokens.Gradients.cameraWordmark,
)

private val DarkExtendedColors = ExtendedColors(
    warningContainer = DesignTokens.DarkColors.warningContainer,
    onWarningContainer = DesignTokens.DarkColors.onWarningContainer,
    successContainer = DesignTokens.DarkColors.successContainer,
    onSuccessContainer = DesignTokens.DarkColors.onSuccessContainer,
    surfaceAccent = DesignTokens.DarkColors.secondaryContainer,
    mutedText = DesignTokens.DarkColors.onSurfaceVariant,
    avatarBg = DesignTokens.LightColors.avatarViolet,
    primarySoft = DesignTokens.DarkColors.tertiaryContainer,
    heroTextBrush = DesignTokens.Gradients.heroText,
    buttonBrush = DesignTokens.Gradients.properButton,
    aiBrush = DesignTokens.Gradients.aiAccent,
    headerScrimBrush = DesignTokens.Gradients.headerScrim,
    cameraWordmarkBrush = DesignTokens.Gradients.cameraWordmarkDark,
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }
val LocalIsDarkTheme = staticCompositionLocalOf { false }

object PicaphotoTheme {
    val extendedColors: ExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalExtendedColors.current

    val isDarkTheme: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalIsDarkTheme.current
}

@Composable
fun PicaphotoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalExtendedColors provides extendedColors,
        LocalIsDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DesignTokens.AppTypography,
            shapes = DesignTokens.AppShapes,
            content = content,
        )
    }
}
