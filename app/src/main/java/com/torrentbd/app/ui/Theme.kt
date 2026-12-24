package com.torrentbd.app.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A complete, expressive Material 3 palette derived from the TBDdroid mark.
 * Teal carries the brand, sage softens supporting surfaces and a warm coral tertiary
 * gives highlights (ratings, badges, hero cards) a second accent role to play with.
 * Every surface-container role is filled in, so cards, sheets and nested containers
 * step tonally instead of all collapsing onto one flat surface colour.
 */
private val DarkScheme = darkColorScheme(
    primary = Color(0xFF83D5C7),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF005048),
    onPrimaryContainer = Color(0xFF9FF2E4),
    inversePrimary = Color(0xFF006A60),
    secondary = Color(0xFFB1CCC6),
    onSecondary = Color(0xFF1C3531),
    secondaryContainer = Color(0xFF334B47),
    onSecondaryContainer = Color(0xFFCCE8E2),
    tertiary = Color(0xFFFFB59D),
    onTertiary = Color(0xFF5E1600),
    tertiaryContainer = Color(0xFF7E2A10),
    onTertiaryContainer = Color(0xFFFFDAD0),
    background = Color(0xFF0D1513),
    onBackground = Color(0xFFDDE4E1),
    surface = Color(0xFF0D1513),
    onSurface = Color(0xFFDDE4E1),
    surfaceVariant = Color(0xFF3F4946),
    onSurfaceVariant = Color(0xFFBEC9C5),
    surfaceTint = Color(0xFF83D5C7),
    inverseSurface = Color(0xFFDDE4E1),
    inverseOnSurface = Color(0xFF2A3230),
    surfaceDim = Color(0xFF0D1513),
    surfaceBright = Color(0xFF333C39),
    surfaceContainerLowest = Color(0xFF08100E),
    surfaceContainerLow = Color(0xFF141D1B),
    surfaceContainer = Color(0xFF182220),
    surfaceContainerHigh = Color(0xFF222C2A),
    surfaceContainerHighest = Color(0xFF2D3735),
    outline = Color(0xFF89938F),
    outlineVariant = Color(0xFF3F4946),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color.Black,
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF006A60),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF9FF2E4),
    onPrimaryContainer = Color(0xFF00201C),
    inversePrimary = Color(0xFF83D5C7),
    secondary = Color(0xFF4A635F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8E2),
    onSecondaryContainer = Color(0xFF06201C),
    tertiary = Color(0xFF9A4424),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDAD0),
    onTertiaryContainer = Color(0xFF380D00),
    background = Color(0xFFF5FBF8),
    onBackground = Color(0xFF171D1B),
    surface = Color(0xFFF5FBF8),
    onSurface = Color(0xFF171D1B),
    surfaceVariant = Color(0xFFDAE5E1),
    onSurfaceVariant = Color(0xFF3F4946),
    surfaceTint = Color(0xFF006A60),
    inverseSurface = Color(0xFF2A3230),
    inverseOnSurface = Color(0xFFEBF2EE),
    surfaceDim = Color(0xFFD5DBD8),
    surfaceBright = Color(0xFFF5FBF8),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF5F2),
    surfaceContainer = Color(0xFFE9EFEC),
    surfaceContainerHigh = Color(0xFFE3EAE6),
    surfaceContainerHighest = Color(0xFFDDE4E0),
    outline = Color(0xFF6F7975),
    outlineVariant = Color(0xFFBEC9C5),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    scrim = Color.Black,
)

/** Larger, friendlier corner roles for an expressive Material 3 surface language. */
val TbdShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

/** Shape tokens that sit outside the five base roles, for pills and hero containers. */
val TbdPillShape = RoundedCornerShape(percent = 50)

/** An asymmetric expressive hero shape: generous top, tighter bottom-left corner. */
val TbdHeroShape = RoundedCornerShape(
    topStart = 36.dp,
    topEnd = 36.dp,
    bottomEnd = 36.dp,
    bottomStart = 12.dp,
)

/** Softer nested shape for cards inside a hero or tonal container. */
val TbdInnerShape = RoundedCornerShape(
    topStart = 22.dp,
    topEnd = 22.dp,
    bottomEnd = 22.dp,
    bottomStart = 8.dp,
)

private val BaseTypography = Typography()

/**
 * Emphasised, more confident type: heavier display/headline/title roles and bolder
 * action labels. Body copy keeps comfortable reading weights and line heights.
 */
private val TbdTypography = BaseTypography.copy(
    displayLarge = BaseTypography.displayLarge.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp,
    ),
    displayMedium = BaseTypography.displayMedium.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.45).sp,
    ),
    displaySmall = BaseTypography.displaySmall.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.35).sp,
    ),
    headlineLarge = BaseTypography.headlineLarge.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = BaseTypography.headlineMedium.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
    ),
    headlineSmall = BaseTypography.headlineSmall.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.25).sp,
    ),
    titleLarge = BaseTypography.titleLarge.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.15).sp,
    ),
    titleMedium = BaseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = BaseTypography.titleSmall.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.1.sp,
    ),
    labelLarge = BaseTypography.labelLarge.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = BaseTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    labelSmall = BaseTypography.labelSmall.copy(fontWeight = FontWeight.Medium),
)

/**
 * Uses the wallpaper-based Material You palette on Android 12+ when the system provides
 * one, and falls back to the complete teal/coral palette derived from the TBDdroid mark.
 * AMOLED true black also darkens every surface container so cards stay distinguishable
 * on OLED panels without lighting up large areas of the screen.
 */
@Composable
fun TbdTheme(
    dark: Boolean = isSystemInDarkTheme(),
    dynamic: Boolean = true,
    amoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val amoledScheme = DarkScheme.copy(
        background = Color.Black,
        onBackground = DarkScheme.onBackground,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0B1210),
        surfaceContainer = Color(0xFF0F1715),
        surfaceContainerHigh = Color(0xFF141D1B),
        surfaceContainerHighest = Color(0xFF1A2422),
        surfaceBright = Color(0xFF202B28),
    )
    val colorScheme = when {
        dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) {
                val dynamicScheme = dynamicDarkColorScheme(context)
                if (amoled) {
                    dynamicScheme.copy(
                        background = Color.Black,
                        surface = Color.Black,
                        surfaceDim = Color.Black,
                        surfaceContainerLowest = Color.Black,
                        surfaceContainerLow = Color(0xFF0B1210),
                        surfaceContainer = Color(0xFF0F1715),
                        surfaceContainerHigh = Color(0xFF141D1B),
                        surfaceContainerHighest = Color(0xFF1A2422),
                    )
                } else {
                    dynamicScheme
                }
            } else {
                dynamicLightColorScheme(context)
            }
        dark && amoled -> amoledScheme
        dark -> DarkScheme
        else -> LightScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TbdTypography,
        shapes = TbdShapes,
        content = content,
    )
}
