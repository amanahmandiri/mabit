package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Warm cream & sage-parchment surfaces matching the visual direction
val CreamBackground = Color(0xFFFAF6EE)
val CreamBarSurface = Color(0xFFF0E9D8)
val CreamCardSurface = Color(0xFFFFFDF9)
val CreamBannerSurface = Color(0xFFEFE4CE)
val CreamSurfaceVariant = Color(0xFFF3ECE0)
val CreamBorder = Color(0xFFDFD6C3)
val CreamDivider = Color(0xFFE7DEC9)

// Deep dignified emerald primary palette
val EmeraldPrimary = Color(0xFF1F5E36)
val EmeraldPrimaryPressed = Color(0xFF17492A)
val EmeraldContainer = Color(0xFFE2F0E5)
val OnEmeraldContainer = Color(0xFF123B21)
val EmeraldSoft = Color(0xFF317749)

// High-contrast ink neutrals
val InkPrimary = Color(0xFF23261F)
val InkSecondary = Color(0xFF635F53)
val InkMuted = Color(0xFF9C9688)

// Semantic status accents
val StatusWarning = Color(0xFFB86C24)
val StatusWarningBg = Color(0xFFF9EAD8)
val StatusDanger = Color(0xFFA93F3F)
val StatusDangerBg = Color(0xFFF9E5E3)
val StatusSuccess = Color(0xFF2A6F40)
val StatusSuccessBg = Color(0xFFE4F2E8)

// Dark theme warm charcoal-emerald palette
val DarkBg = Color(0xFF151916)
val DarkBarSurface = Color(0xFF1D231F)
val DarkCardSurface = Color(0xFF222924)
val DarkBannerSurface = Color(0xFF2B2F27)
val DarkBorder = Color(0xFF38403A)
val DarkInkPrimary = Color(0xFFF2ECE0)
val DarkInkSecondary = Color(0xFFB9B3A4)
val DarkEmeraldPrimary = Color(0xFF6EC488)
val DarkEmeraldContainer = Color(0xFF1D4029)

// Partner / City color tokens (matching reference: Oranye, Biru, Hijau, Ungu + 2 optional extras)
enum class CityColorKey(
    val key: String,
    val labelId: String,
    val solid: Color,
    val tint: Color,
    val border: Color,
    val darkTint: Color,
) {
    ORANGE(
        key = "ORANGE",
        labelId = "Oranye",
        solid = Color(0xFFD07B34),
        tint = Color(0xFFFDF0E2),
        border = Color(0xFFDC9458),
        darkTint = Color(0xFF3D2918),
    ),
    BLUE(
        key = "BLUE",
        labelId = "Biru",
        solid = Color(0xFF328191),
        tint = Color(0xFFE5F2F5),
        border = Color(0xFF569DAB),
        darkTint = Color(0xFF18333A),
    ),
    GREEN(
        key = "GREEN",
        labelId = "Hijau",
        solid = Color(0xFF357F39),
        tint = Color(0xFFE7F3E7),
        border = Color(0xFF599B5C),
        darkTint = Color(0xFF1B361D),
    ),
    PURPLE(
        key = "PURPLE",
        labelId = "Ungu",
        solid = Color(0xFF8B54A6),
        tint = Color(0xFFF2EBF6),
        border = Color(0xFFA778BF),
        darkTint = Color(0xFF33213D),
    ),
    ROSE(
        key = "ROSE",
        labelId = "Mawar",
        solid = Color(0xFFB6535E),
        tint = Color(0xFFF9ECEE),
        border = Color(0xFFCA7B84),
        darkTint = Color(0xFF3D2024),
    ),
    GOLD(
        key = "GOLD",
        labelId = "Emas",
        solid = Color(0xFFB88725),
        tint = Color(0xFFFBF3E0),
        border = Color(0xFFCCA34F),
        darkTint = Color(0xFF3A2E14),
    );

    companion object {
        fun fromKey(key: String): CityColorKey {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: BLUE
        }
    }
}
