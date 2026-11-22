package com.picaphoto.ui.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Single source of truth for all visual tokens.
 * Replace values here to reskin the app without modifying business logic or screen structure.
 */
object DesignTokens {

    object LightColors {
        val primary = Color(0xFF7B5EA7)            // Soft violet accent
        val onPrimary = Color(0xFFFFFFFF)
        val primaryContainer = Color(0xFFEFE4FF)   // Pastel lavender container
        val onPrimaryContainer = Color(0xFF2F1B52)

        val secondary = Color(0xFFDF7A97)          // Pastel rose secondary
        val onSecondary = Color(0xFFFFFFFF)
        val secondaryContainer = Color(0xFFFFE5EE)
        val onSecondaryContainer = Color(0xFF4A1829)

        val tertiary = Color(0xFF5FA8A0)           // Soft mint-teal accent
        val onTertiary = Color(0xFFFFFFFF)
        val tertiaryContainer = Color(0xFFDDF5F1)
        val onTertiaryContainer = Color(0xFF123C38)

        val background = Color(0xFFFAF7FD)         // Warm pastel off-white
        val onBackground = Color(0xFF231E2B)
        val surface = Color(0xFFFAF7FD)
        val onSurface = Color(0xFF231E2B)
        val surfaceVariant = Color(0xFFF0EBF7)
        val onSurfaceVariant = Color(0xFF554D63)
        val surfaceContainerLow = Color(0xFFF6F2FB)
        val surfaceContainer = Color(0xFFF1ECF8)
        val surfaceContainerHigh = Color(0xFFEBE4F4)

        val outline = Color(0xFFCEC4DC)
        val outlineVariant = Color(0xFFE4DCEE)

        val error = Color(0xFFC84B5B)
        val onError = Color(0xFFFFFFFF)
        val errorContainer = Color(0xFFFFE3E6)
        val onErrorContainer = Color(0xFF4F131C)

        val warningContainer = Color(0xFFFFF2D6)
        val onWarningContainer = Color(0xFF5A3D00)
        val successContainer = Color(0xFFDFF5E6)
        val onSuccessContainer = Color(0xFF154728)
    }

    object DarkColors {
        val primary = Color(0xFFD5BEFF)
        val onPrimary = Color(0xFF3E2468)
        val primaryContainer = Color(0xFF573C84)
        val onPrimaryContainer = Color(0xFFEFE4FF)

        val secondary = Color(0xFFFFB2C7)
        val onSecondary = Color(0xFF5E1D33)
        val secondaryContainer = Color(0xFF7A3249)
        val onSecondaryContainer = Color(0xFFFFE5EE)

        val tertiary = Color(0xFF9CD9D2)
        val onTertiary = Color(0xFF123C38)
        val tertiaryContainer = Color(0xFF2A5752)
        val onTertiaryContainer = Color(0xFFDDF5F1)

        val background = Color(0xFF17131F)
        val onBackground = Color(0xFFECE6F5)
        val surface = Color(0xFF17131F)
        val onSurface = Color(0xFFECE6F5)
        val surfaceVariant = Color(0xFF2B2436)
        val onSurfaceVariant = Color(0xFFC7BDD6)
        val surfaceContainerLow = Color(0xFF1E1928)
        val surfaceContainer = Color(0xFF241E30)
        val surfaceContainerHigh = Color(0xFF2F283E)

        val outline = Color(0xFF5A516B)
        val outlineVariant = Color(0xFF3A3248)

        val error = Color(0xFFFFB3BC)
        val onError = Color(0xFF661A26)
        val errorContainer = Color(0xFF882938)
        val onErrorContainer = Color(0xFFFFE3E6)

        val warningContainer = Color(0xFF4F3B12)
        val onWarningContainer = Color(0xFFFFE3A3)
        val successContainer = Color(0xFF1E442C)
        val onSuccessContainer = Color(0xFFC9F2D7)
    }

    /** Palette used exclusively by the procedural MockupCompanionSkin canvas art. */
    object CompanionPalette {
        val auraLight = Color(0xFFEFE4FF)
        val auraDark = Color(0xFF3B2A59)
        val hairBase = Color(0xFF6B5399)
        val hairHighlight = Color(0xFF9C84CC)
        val hairShadow = Color(0xFF4A376E)
        val skinBase = Color(0xFFFFE6DA)
        val skinShadow = Color(0xFFF3CBB8)
        val blush = Color(0xFFFF9EB5)
        val eyeSclera = Color(0xFFFFFFFF)
        val eyeIris = Color(0xFF7B5EA7)
        val eyePupil = Color(0xFF2A1B47)
        val eyeSparkle = Color(0xFFFFFFFF)
        val mouthStroke = Color(0xFF6B3D4E)
        val mouthInterior = Color(0xFFE07A94)
        val ribbon = Color(0xFFDF7A97)
        val outline = Color(0xFF3A2A52)
    }

    object Spacing {
        val none: Dp = 0.dp
        val hairline: Dp = 1.dp
        val xxs: Dp = 2.dp
        val xs: Dp = 4.dp
        val sm: Dp = 8.dp
        val md: Dp = 12.dp
        val lg: Dp = 16.dp
        val xl: Dp = 24.dp
        val xxl: Dp = 32.dp
    }

    object Radii {
        val xs: Dp = 6.dp
        val sm: Dp = 10.dp
        val md: Dp = 16.dp
        val lg: Dp = 22.dp
        val xl: Dp = 28.dp
    }

    object Elevation {
        val none: Dp = 0.dp
        val low: Dp = 2.dp
        val medium: Dp = 4.dp
        val high: Dp = 8.dp
    }

    object IconSize {
        val sm: Dp = 16.dp
        val md: Dp = 24.dp
        val lg: Dp = 32.dp
        val xl: Dp = 48.dp
    }

    object ComponentSize {
        val companionCompact: Dp = 76.dp
        val companionLarge: Dp = 112.dp
        val micButton: Dp = 56.dp
        val gridMinCell: Dp = 112.dp
        val peopleGridMinCell: Dp = 148.dp
        val faceThumb: Dp = 72.dp
        val progressHeight: Dp = 10.dp
        val borderThin: Dp = 1.dp
        val borderMedium: Dp = 2.dp
    }

    object Motion {
        const val fastMs: Int = 150
        const val normalMs: Int = 280
        const val slowMs: Int = 450
        const val bobCycleMs: Int = 2600
        const val blinkCycleMs: Int = 3800
        const val blinkHoldMs: Int = 140
        val standardEasing: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    }

    val AppShapes = Shapes(
        extraSmall = RoundedCornerShape(Radii.xs),
        small = RoundedCornerShape(Radii.sm),
        medium = RoundedCornerShape(Radii.md),
        large = RoundedCornerShape(Radii.lg),
        extraLarge = RoundedCornerShape(Radii.xl),
    )

    val PillShape = CircleShape

    val AppTypography = Typography(
        headlineMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 32.sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 28.sp,
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 22.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
        ),
    )
}

@Immutable
data class ExtendedColors(
    val warningContainer: Color,
    val onWarningContainer: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
)
