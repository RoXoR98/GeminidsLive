package com.geminids.live.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 8-point spacing grid tokens only (no off-grid values).
 */
object Space {
    val xs = 8.dp
    val sm = 16.dp
    val md = 24.dp
    val lg = 32.dp
    val xl = 48.dp
}

/**
 * Concentric corner radii: inner = outer - padding (24 - 8 = 16).
 */
object Radii {
    val outer = 24.dp
    val sheet = 32.dp // sheet padding 16 + inner 16
    val inner = 16.dp
    val pill = 24.dp
    val touchMin = 48.dp
}

/**
 * 60-30-10 semantic color palette.
 * 60% surface (neutral obsidian), 30% elevated/text/border neutrals,
 * 10% single brand accent reserved for primary CTA, active states & key live data.
 */
@Immutable
data class SemanticPalette(
    val surface: Color,
    val surfaceElevated: Color,
    val glassFill: Color,
    val glassRimTop: Color,
    val glassRimBottom: Color,
    val specular: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val starPrimary: Color,
    val starMuted: Color,
    val isNightVision: Boolean
)

val StandardPalette = SemanticPalette(
    surface = Color(0xFF090A0D),
    surfaceElevated = Color(0xFF14161C),
    glassFill = Color(0xEB14161C),
    glassRimTop = Color(0x42F2F4F8),
    glassRimBottom = Color(0x14F2F4F8),
    specular = Color(0x2EF2F4F8),
    border = Color(0xFF2A2F3A),
    textPrimary = Color(0xFFF2F4F8),
    textSecondary = Color(0xFF9AA1AE),
    accent = Color(0xFFF5B73B),
    onAccent = Color(0xFF090A0D),
    starPrimary = Color(0xFFF2F4F8),
    starMuted = Color(0xFF6B7280),
    isNightVision = false
)

val NightVisionPalette = SemanticPalette(
    surface = Color(0xFF080202),
    surfaceElevated = Color(0xFF160505),
    glassFill = Color(0xEB180606),
    glassRimTop = Color(0x40D94A4A),
    glassRimBottom = Color(0x14D94A4A),
    specular = Color(0x29D94A4A),
    border = Color(0xFF3E1414),
    textPrimary = Color(0xFFF59090),
    textSecondary = Color(0xFFC96A6A),
    accent = Color(0xFFF25A5A),
    onAccent = Color(0xFF080202),
    starPrimary = Color(0xFFF59090),
    starMuted = Color(0xFF7A2D2D),
    isNightVision = true
)

/**
 * 4-style type scale, 1 typeface, 2 weights (Normal 400, Medium 500), line heights 1.2 - 1.5.
 */
object AppType {
    private val family = FontFamily.SansSerif

    val title = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 34.sp, // 1.21x
        letterSpacing = (-0.5).sp
    )

    val headline = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp, // 1.33x
        letterSpacing = (-0.2).sp
    )

    val body = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp // 1.43x
    )

    val caption = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp, // 1.33x
        letterSpacing = 0.2.sp
    )

    fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
}

val LocalPalette = staticCompositionLocalOf { StandardPalette }
