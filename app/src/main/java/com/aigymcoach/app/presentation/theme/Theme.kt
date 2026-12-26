package com.aigymcoach.app.presentation.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.aigymcoach.app.domain.model.AppThemeMode

@Immutable
data class CoachExtendedColors(
    val mode: AppThemeMode,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHighlight: Color,
    val border: Color,
    val borderWidth: Dp,
    val accent: Color,
    val accentSecondary: Color,
    val accentSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val cardShape: Shape,
    val chipShape: Shape,
    val buttonShape: Shape,
    val bubbleShape: Shape,
    val isDark: Boolean,
)

private val BrutalColors = CoachExtendedColors(
    mode = AppThemeMode.BRUTAL_GYM,
    background = Color(0xFF141414),
    surface = Color(0xFF1F2123),
    surfaceElevated = Color(0xFF282B2E),
    surfaceHighlight = Color(0xFF3A3D40),
    border = Color(0xFF44484D),
    borderWidth = 1.5.dp,
    accent = Color(0xFFD96B27),
    accentSecondary = Color(0xFF9E2A2B),
    accentSoft = Color(0xFF2F2018),
    textPrimary = Color(0xFFF0F2F5),
    textSecondary = Color(0xFFB8BDC2),
    textMuted = Color(0xFF7F868C),
    success = Color(0xFF6B9E5B),
    warning = Color(0xFFD98F27),
    danger = Color(0xFFB83A3A),
    cardShape = RoundedCornerShape(3.dp),
    chipShape = RoundedCornerShape(2.dp),
    buttonShape = RoundedCornerShape(3.dp),
    bubbleShape = RoundedCornerShape(4.dp),
    isDark = true,
)

private val AnimeColors = CoachExtendedColors(
    mode = AppThemeMode.ANIME_KAWAII,
    background = Color(0xFFFFF5F8),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFE9F1),
    surfaceHighlight = Color(0xFFFFD6E6),
    border = Color(0xFFFFB6D0),
    borderWidth = 1.5.dp,
    accent = Color(0xFFD81B60),
    accentSecondary = Color(0xFFFF7EB3),
    accentSoft = Color(0xFFFFE0EB),
    textPrimary = Color(0xFF3D1727),
    textSecondary = Color(0xFF7A4158),
    textMuted = Color(0xFFA66F85),
    success = Color(0xFF2E9E72),
    warning = Color(0xFFE07A2E),
    danger = Color(0xFFD81B60),
    cardShape = RoundedCornerShape(20.dp),
    chipShape = RoundedCornerShape(50),
    buttonShape = RoundedCornerShape(18.dp),
    bubbleShape = RoundedCornerShape(20.dp),
    isDark = false,
)

private val BrutalScheme: ColorScheme = darkColorScheme(
    primary = BrutalColors.accent,
    onPrimary = Color(0xFF141414),
    primaryContainer = BrutalColors.accentSoft,
    onPrimaryContainer = BrutalColors.textPrimary,
    secondary = BrutalColors.accentSecondary,
    onSecondary = Color(0xFFF5F5F5),
    background = BrutalColors.background,
    onBackground = BrutalColors.textPrimary,
    surface = BrutalColors.surface,
    onSurface = BrutalColors.textPrimary,
    surfaceVariant = BrutalColors.surfaceElevated,
    onSurfaceVariant = BrutalColors.textSecondary,
    outline = BrutalColors.border,
    error = BrutalColors.danger,
)

private val AnimeScheme: ColorScheme = lightColorScheme(
    primary = AnimeColors.accent,
    onPrimary = Color.White,
    primaryContainer = AnimeColors.accentSoft,
    onPrimaryContainer = AnimeColors.textPrimary,
    secondary = AnimeColors.accentSecondary,
    onSecondary = AnimeColors.textPrimary,
    background = AnimeColors.background,
    onBackground = AnimeColors.textPrimary,
    surface = AnimeColors.surface,
    onSurface = AnimeColors.textPrimary,
    surfaceVariant = AnimeColors.surfaceElevated,
    onSurfaceVariant = AnimeColors.textSecondary,
    outline = AnimeColors.border,
    error = AnimeColors.danger,
)

private val BrutalTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 26.sp,
        letterSpacing = 0.8.sp,
        lineHeight = 30.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        letterSpacing = 0.5.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        letterSpacing = 0.3.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 0.5.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 0.4.sp,
    ),
)

private val AnimeTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 30.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
    ),
)

val LocalCoachColors = staticCompositionLocalOf { BrutalColors }

object CoachTheme {
    val colors: CoachExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCoachColors.current
}

@Composable
fun AiGymCoachTheme(
    mode: AppThemeMode,
    content: @Composable () -> Unit,
) {
    val extColors = when (mode) {
        AppThemeMode.BRUTAL_GYM -> BrutalColors
        AppThemeMode.ANIME_KAWAII -> AnimeColors
    }
    val scheme = when (mode) {
        AppThemeMode.BRUTAL_GYM -> BrutalScheme
        AppThemeMode.ANIME_KAWAII -> AnimeScheme
    }
    val typography = when (mode) {
        AppThemeMode.BRUTAL_GYM -> BrutalTypography
        AppThemeMode.ANIME_KAWAII -> AnimeTypography
    }
    val shapes = when (mode) {
        AppThemeMode.BRUTAL_GYM -> Shapes(
            small = RoundedCornerShape(2.dp),
            medium = RoundedCornerShape(3.dp),
            large = RoundedCornerShape(4.dp),
        )
        AppThemeMode.ANIME_KAWAII -> Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp),
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = extColors.background.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = extColors.surface.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !extColors.isDark
            insetsController.isAppearanceLightNavigationBars = !extColors.isDark
        }
    }

    CompositionLocalProvider(LocalCoachColors provides extColors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}
