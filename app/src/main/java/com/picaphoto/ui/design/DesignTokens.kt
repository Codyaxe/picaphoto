package com.picaphoto.ui.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picaphoto.R

/**
 * Single source of truth for all visual tokens derived from the PicaPhoto Figma design system.
 */
object DesignTokens {

    val picaWhite = Color(0xFFFBF9FE)
    val picaLavender = DarkColors.primary

    val GothamRounded = FontFamily(
        Font(R.font.gotham_rounded_light, FontWeight.Light),
        Font(R.font.gotham_rounded_book, FontWeight.Normal),
        Font(R.font.gotham_rounded_medium, FontWeight.Medium),
        Font(R.font.gotham_rounded_bold, FontWeight.Bold),
    )

    object LightColors {
        val primary = Color(0xFF3F0090)            // Primary/0
        val onPrimary = Color(0xFFFFFFFF)
        val primaryContainer = Color(0xFFF3E9FF)   // Surface
        val onPrimaryContainer = Color(0xFF1A0F30) // Text/Primary

        val secondary = Color(0xFFCC4CA8)          // Accent
        val onSecondary = Color(0xFFFFFFFF)
        val secondaryContainer = Color(0xFFFFE5F8) // Surface/Accent
        val onSecondaryContainer = Color(0xFF1A0F30)

        val tertiary = Color(0xFF7960AA)           // Text/3
        val onTertiary = Color(0xFFFFFFFF)
        val tertiaryContainer = Color(0xFFD2AFFF)  // Primary/1
        val onTertiaryContainer = Color(0xFF1A0F30)

        val background = Color(0xFFFBF9FE)         // Background
        val onBackground = Color(0xFF1A0F30)       // Text/Primary
        val surface = Color(0xFFFBF9FE)
        val onSurface = Color(0xFF1A0F30)
        val surfaceVariant = Color(0xFFF3E9FF)     // Surface
        val onSurfaceVariant = Color(0xFF574678)   // Text/1
        val surfaceContainerLow = Color(0xFFFBF9FE)
        val surfaceContainer = Color(0xFFF3E9FF)
        val surfaceContainerHigh = Color(0xFFE7DAFA)

        val outline = Color(0xFFE7E7E7)
        val outlineVariant = Color(0xFFE7E7E7)

        val mutedText = Color(0xFFADADAD)          // Text/2
        val pureBlack = Color(0xFF000000)
        val pureWhite = Color(0xFFFFFFFF)
        val avatarViolet = Color(0xFFB382F1)
        val strokeLight = Color(0x61F8F4FF)        // #F8F4FF @ 38%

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
        val primary = Color(0xFFD2AFFF)
        val onPrimary = Color(0xFF2B0062)
        val primaryContainer = Color(0xFF39237A)
        val onPrimaryContainer = Color(0xFFFBF9FE)

        val secondary = Color(0xFFED3BAC)
        val onSecondary = Color(0xFF3E0028)
        val secondaryContainer = Color(0xFF5B1B49)
        val onSecondaryContainer = Color(0xFFFFE5F8)

        val tertiary = Color(0xFFB382F1)
        val onTertiary = Color(0xFF22004A)
        val tertiaryContainer = Color(0xFF4A2E7A)
        val onTertiaryContainer = Color(0xFFF3E9FF)

        val background = Color(0xFF161024)
        val onBackground = Color(0xFFFBF9FE)
        val surface = Color(0xFF161024)
        val onSurface = Color(0xFFFBF9FE)
        val surfaceVariant = Color(0xFF281F3D)
        val onSurfaceVariant = Color(0xFFCBBEE6)
        val surfaceContainerLow = Color(0xFF1D162E)
        val surfaceContainer = Color(0xFF251D39)
        val surfaceContainerHigh = Color(0xFF31274A)

        val outline = Color(0xFF493C66)
        val outlineVariant = Color(0xFF362C4D)

        val error = Color(0xFFFFB3BC)
        val onError = Color(0xFF661A26)
        val errorContainer = Color(0xFF882938)
        val onErrorContainer = Color(0xFFFFE3E6)

        val warningContainer = Color(0xFF4F3B12)
        val onWarningContainer = Color(0xFFFFE3A3)
        val successContainer = Color(0xFF1E442C)
        val onSuccessContainer = Color(0xFFC9F2D7)
    }

    object Gradients {
        val heroText = Brush.verticalGradient(
            colors = listOf(Color(0xFF9F71FF), Color(0xFF38004E)),
        )
        val properButton = Brush.verticalGradient(
            colors = listOf(Color(0xFF9665FF), Color(0xFF2B0062)),
        )
        val aiAccent = Brush.horizontalGradient(
            0.0f to Color(0xFFED3BAC),
            0.58f to Color(0xFF7127CF),
            1.0f to Color(0xFF7127CF),
        )
        val headerScrim = Brush.verticalGradient(
            colors = listOf(Color(0xFF39237A), Color(0x00D9D9D9)),
        )
        val cameraWordmark = Brush.verticalGradient(
            0.0f to Color(0xFFE8D8FC),
            0.43f to Color(0xFFFBF9FE),
            1.0f to Color(0xFFFBF9FE),
        )
        val cameraWordmarkDark = Brush.verticalGradient(
            0.0f to Color(0xFFF3E9FF),
            0.45f to Color(0xFFD2AFFF),
            1.0f to Color(0xFFD2AFFF),
        )
    }

    /** Fallback palette used only by procedural MockupCompanionSkin when sprite drawables are absent. */
    object CompanionPalette {
        val auraLight = Color(0xFFF3E9FF)
        val auraDark = Color(0xFF39237A)
        val hairBase = Color(0xFF6B5399)
        val hairHighlight = Color(0xFF9F71FF)
        val hairShadow = Color(0xFF38004E)
        val skinBase = Color(0xFFFFE6DA)
        val skinShadow = Color(0xFFF3CBB8)
        val blush = Color(0xFFFF9EB5)
        val eyeSclera = Color(0xFFFFFFFF)
        val eyeIris = Color(0xFF7127CF)
        val eyePupil = Color(0xFF2B0062)
        val eyeSparkle = Color(0xFFFFFFFF)
        val mouthStroke = Color(0xFF6B3D4E)
        val mouthInterior = Color(0xFFCC4CA8)
        val ribbon = Color(0xFFED3BAC)
        val outline = Color(0xFF1A0F30)
    }

    object Spacing {
        val none: Dp = 0.dp
        val hairline: Dp = 1.dp
        val xxs: Dp = 2.dp
        val xs: Dp = 4.dp
        val sm: Dp = 8.dp
        val s10: Dp = 10.dp
        val md: Dp = 12.dp
        val s15: Dp = 15.dp
        val lg: Dp = 16.dp
        val s20: Dp = 20.dp
        val xl: Dp = 24.dp
        val s30: Dp = 30.dp
        val xxl: Dp = 32.dp
    }

    object Radii {
        val xs: Dp = 6.dp
        val sm: Dp = 10.dp
        val bubble: Dp = 13.dp
        val md: Dp = 16.dp
        val searchBox: Dp = 22.dp
        val sheet: Dp = 26.dp
        val tile: Dp = 29.dp
        val viewerPhoto: Dp = 28.dp
        val shutter: Dp = 27.dp
        val lastPhoto: Dp = 5.dp
        val speech: Dp = 37.dp
        val cta: Dp = 83.dp
    }

    object Elevation {
        val none: Dp = 0.dp
        val bubble: Dp = 2.dp
        val low: Dp = 2.dp
        val medium: Dp = 4.dp
        val high: Dp = 8.dp
        val cta: Dp = 12.dp
    }

    object IconSize {
        val sm: Dp = 16.dp
        val organizer: Dp = 20.dp
        val settings: Dp = 22.dp
        val md: Dp = 24.dp
        val chevronPill: Dp = 25.dp
        val mic: Dp = 28.dp
        val search: Dp = 30.dp
        val lg: Dp = 33.dp
        val category: Dp = 40.dp
        val logo: Dp = 85.dp
    }

    object ComponentSize {
        val headerHeight: Dp = 74.dp
        val navBarHeight: Dp = 80.dp
        val navItemWidth: Dp = 80.dp
        val searchBoxHeight: Dp = 54.dp
        val micButton: Dp = 54.dp
        val categoryTileHeight: Dp = 80.dp
        val utilityRowHeight: Dp = 43.dp
        val recentThumbWidth: Dp = 87.dp
        val recentThumbHeight: Dp = 80.dp
        val gridThumbSize: Dp = 76.dp
        val albumCardSize: Dp = 160.dp
        val photoStageHeight: Dp = 455.dp
        val cameraStageHeight: Dp = 424.dp
        val photoActionBarHeight: Dp = 87.dp
        val photoActionButton: Dp = 52.dp
        val shutterOuter: Dp = 80.dp
        val lastPhotoThumb: Dp = 44.dp
        val settingsRowHeight: Dp = 85.dp
        val voiceAvatarSize: Dp = 200.dp
        val voiceMicOuter: Dp = 150.dp
        val voiceMicInner: Dp = 100.dp
        val chatAvatar: Dp = 40.dp
        val companionCompact: Dp = 200.dp
        val companionChat: Dp = 320.dp
        val companionLarge: Dp = 112.dp
        val onboardingCtaWidth: Dp = 245.dp
        val onboardingCtaHeight: Dp = 73.dp
        val aiPillHeight: Dp = 30.dp
        val gridMinCell: Dp = 80.dp
        val peopleGridMinCell: Dp = 148.dp
        val faceThumb: Dp = 72.dp
        val progressHeight: Dp = 10.dp
        val borderThin: Dp = 1.dp
        val borderMedium: Dp = 2.dp
    }

    object Motion {
        const val fastMs: Int = 150
        const val normalMs: Int = 280
        const val drawerSlideMs: Int = 360
        const val slowMs: Int = 450
        const val bobCycleMs: Int = 2600
        const val blinkCycleMs: Int = 3800
        const val blinkHoldMs: Int = 150
        val standardEasing: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    }

    val AppShapes = Shapes(
        extraSmall = RoundedCornerShape(Radii.xs),
        small = RoundedCornerShape(Radii.sm),
        medium = RoundedCornerShape(Radii.searchBox),
        large = RoundedCornerShape(Radii.sheet),
        extraLarge = RoundedCornerShape(Radii.tile),
    )

    val PillShape = CircleShape

    val HeroTitleStyle = TextStyle(
        fontFamily = GothamRounded,
        fontWeight = FontWeight.Bold,
        fontSize = 56.sp,
        lineHeight = 64.sp,
    )

    val HeroSubtitleStyle = TextStyle(
        fontFamily = GothamRounded,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    )

    val CtaLabelStyle = TextStyle(
        fontFamily = GothamRounded,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    )

    private val tightTextPlatformStyle = PlatformTextStyle(includeFontPadding = false)

    val AppTypography = Typography(
        headlineMedium = TextStyle(
            fontFamily = GothamRounded,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            platformStyle = tightTextPlatformStyle,
        ),
        headlineSmall = TextStyle(
            fontFamily = GothamRounded,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            platformStyle = tightTextPlatformStyle,
        ),
        titleLarge = TextStyle(
            fontFamily = GothamRounded,
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp,
            lineHeight = 22.sp,
            platformStyle = tightTextPlatformStyle,
        ),
        titleMedium = TextStyle(
            fontFamily = GothamRounded,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            platformStyle = tightTextPlatformStyle,
        ),
        titleSmall = TextStyle(
            fontFamily = GothamRounded,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            platformStyle = tightTextPlatformStyle,
        ),
        bodyLarge = TextStyle(
            fontFamily = GothamRounded,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 21.sp,
            platformStyle = tightTextPlatformStyle,
        ),
        bodyMedium = TextStyle(
            fontFamily = GothamRounded,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            platformStyle = tightTextPlatformStyle,
        ),
        bodySmall = TextStyle(
            fontFamily = GothamRounded,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            platformStyle = tightTextPlatformStyle,
        ),
        labelLarge = TextStyle(
            fontFamily = GothamRounded,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            platformStyle = tightTextPlatformStyle,
        ),
        labelMedium = TextStyle(
            fontFamily = GothamRounded,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            platformStyle = tightTextPlatformStyle,
        ),
        labelSmall = TextStyle(
            fontFamily = GothamRounded,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            platformStyle = tightTextPlatformStyle,
        ),
    )
}

@Immutable
data class ExtendedColors(
    val warningContainer: Color,
    val onWarningContainer: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val surfaceAccent: Color,
    val mutedText: Color,
    val avatarBg: Color,
    val primarySoft: Color,
    val heroTextBrush: Brush,
    val buttonBrush: Brush,
    val aiBrush: Brush,
    val headerScrimBrush: Brush,
    val cameraWordmarkBrush: Brush,
)
