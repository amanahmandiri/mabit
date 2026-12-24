package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class QasmExtendedColors(
    val barSurface: Color,
    val cardSurface: Color,
    val bannerSurface: Color,
    val cardBorder: Color,
    val divider: Color,
    val mutedText: Color,
    val warning: Color,
    val warningBg: Color,
    val danger: Color,
    val dangerBg: Color,
    val success: Color,
    val successBg: Color,
    val isDark: Boolean,
)

private val LightExtendedColors = QasmExtendedColors(
    barSurface = CreamBarSurface,
    cardSurface = CreamCardSurface,
    bannerSurface = CreamBannerSurface,
    cardBorder = CreamBorder,
    divider = CreamDivider,
    mutedText = InkMuted,
    warning = StatusWarning,
    warningBg = StatusWarningBg,
    danger = StatusDanger,
    dangerBg = StatusDangerBg,
    success = StatusSuccess,
    successBg = StatusSuccessBg,
    isDark = false,
)

private val DarkExtendedColors = QasmExtendedColors(
    barSurface = DarkBarSurface,
    cardSurface = DarkCardSurface,
    bannerSurface = DarkBannerSurface,
    cardBorder = DarkBorder,
    divider = DarkBorder,
    mutedText = DarkInkSecondary,
    warning = Color(0xFFE0A45C),
    warningBg = Color(0xFF3A2C1B),
    danger = Color(0xFFE28585),
    dangerBg = Color(0xFF3D2222),
    success = Color(0xFF7FD198),
    successBg = Color(0xFF1D3A27),
    isDark = true,
)

val LocalQasmColors = staticCompositionLocalOf { LightExtendedColors }

private val QasmLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = EmeraldSoft,
    onSecondary = Color.White,
    secondaryContainer = CreamBannerSurface,
    onSecondaryContainer = InkPrimary,
    tertiary = Color(0xFFD07B34),
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = InkPrimary,
    surface = CreamCardSurface,
    onSurface = InkPrimary,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = CreamBorder,
    outlineVariant = CreamDivider,
    error = StatusDanger,
    onError = Color.White,
)

private val QasmDarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = Color(0xFF0C2A17),
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = Color(0xFFC2ECD0),
    secondary = Color(0xFF9AC9AA),
    onSecondary = Color(0xFF102A19),
    secondaryContainer = DarkBannerSurface,
    onSecondaryContainer = DarkInkPrimary,
    tertiary = Color(0xFFE6A063),
    onTertiary = Color(0xFF3E2208),
    background = DarkBg,
    onBackground = DarkInkPrimary,
    surface = DarkCardSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkBarSurface,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = Color(0xFFE28585),
    onError = Color(0xFF3D1313),
)

private val QasmShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun QasmPlannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Intentionally preserve our serene warm-cream & emerald palette (disable dynamic color
    // overrides so the visual identity always stays faithful to the design direction).
    val colorScheme = if (darkTheme) QasmDarkColorScheme else QasmLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalQasmColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QasmTypography,
            shapes = QasmShapes,
            content = content,
        )
    }
}

object QasmTheme {
    val colors: QasmExtendedColors
        @Composable get() = LocalQasmColors.current
}
