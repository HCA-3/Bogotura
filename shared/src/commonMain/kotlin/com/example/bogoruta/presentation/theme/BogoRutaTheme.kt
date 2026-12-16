package com.example.bogoruta.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.bogoruta.core.preferences.AppThemeMode

object BogoColors {
    val Navy = Color(0xFF0A1D37)
    val NavyContainer = Color(0xFF143159)
    val Gold = Color(0xFFF5A623)
    val GoldSoft = Color(0xFFFFF3D6)
    val GoldDark = Color(0xFFB4690E)

    val SafeEmerald = Color(0xFF0E9F6E)
    val SafeEmeraldSoft = Color(0xFFDCFCE7)
    val AlertCrimson = Color(0xFFDC2626)
    val AlertCrimsonSoft = Color(0xFFFEE2E2)
    val WarningAmber = Color(0xFFD97706)
    val WarningAmberSoft = Color(0xFFFEF3C7)
    val TransitBlue = Color(0xFF0284C7)
    val TransitBlueSoft = Color(0xFFE0F2FE)
    val EcoTeal = Color(0xFF0D9488)
    val EcoTealSoft = Color(0xFFCCFBF1)
    val CicloviaViolet = Color(0xFF7C3AED)
    val CicloviaVioletSoft = Color(0xFFEDE9FE)

    val SurfaceBg = Color(0xFFF3F6FB)
    val CardWhite = Color(0xFFFFFFFF)
    val BorderLight = Color(0xFFE2E8F0)
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)

    // Map Palette
    val MapBackground = Color(0xFFEBF1F8)
    val MapCerros = Color(0xFFD3E9D7)
    val MapGrid = Color(0xFFDCE5F0)
    val MapRoadBase = Color(0xFFB8C7DA)
    val MapRoadArterial = Color(0xFF94A8C2)
}

private val LightColorScheme = lightColorScheme(
    primary = BogoColors.Navy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E6F7),
    onPrimaryContainer = BogoColors.Navy,
    secondary = BogoColors.Gold,
    onSecondary = BogoColors.Navy,
    secondaryContainer = BogoColors.GoldSoft,
    onSecondaryContainer = BogoColors.Navy,
    tertiary = BogoColors.SafeEmerald,
    onTertiary = Color.White,
    background = BogoColors.SurfaceBg,
    onBackground = BogoColors.TextPrimary,
    surface = BogoColors.CardWhite,
    onSurface = BogoColors.TextPrimary,
    surfaceVariant = Color(0xFFE9EEF6),
    onSurfaceVariant = BogoColors.TextSecondary,
    outline = BogoColors.BorderLight,
    error = BogoColors.AlertCrimson,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = BogoColors.Gold,
    onPrimary = BogoColors.Navy,
    primaryContainer = BogoColors.NavyContainer,
    onPrimaryContainer = Color.White,
    secondary = BogoColors.SafeEmerald,
    onSecondary = Color.White,
    background = Color(0xFF081221),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF102038),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF182D4C),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF284166),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

private val HighContrastColorScheme = lightColorScheme(
    primary = Color(0xFF001B44),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCE0FF),
    onPrimaryContainer = Color(0xFF00112E),
    secondary = Color(0xFF92400E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE5A3),
    onSecondaryContainer = Color(0xFF1F0D00),
    tertiary = Color(0xFF065F46),
    onTertiary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFF8FAFC),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF111827),
    outline = Color(0xFF111827),
    error = Color(0xFF991B1B),
    onError = Color.White,
)

private val BogoTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
    ),
)

@Composable
fun BogoRutaTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    BogoRutaTheme(
        themeMode = if (darkTheme) AppThemeMode.DARK else AppThemeMode.LIGHT,
        content = content,
    )
}

@Composable
fun BogoRutaTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val scheme = when (themeMode) {
        AppThemeMode.SYSTEM -> if (systemDark) DarkColorScheme else LightColorScheme
        AppThemeMode.LIGHT -> LightColorScheme
        AppThemeMode.DARK -> DarkColorScheme
        AppThemeMode.HIGH_CONTRAST -> HighContrastColorScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = BogoTypography,
        content = content,
    )
}
