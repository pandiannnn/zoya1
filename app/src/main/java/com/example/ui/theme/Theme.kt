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
data class ZoyaGlassPalette(
    val isDark: Boolean,
    val canvasStart: Color,
    val canvasEnd: Color,
    val cardFill: Color,
    val cardFillElevated: Color,
    val cardBorder: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color,
    val accentViolet: Color,
)

private val DarkGlassPalette = ZoyaGlassPalette(
    isDark = true,
    canvasStart = MidnightVoid,
    canvasEnd = DeepOcean,
    cardFill = GlassNavy.copy(alpha = 0.62f),
    cardFillElevated = GlassSlateDark.copy(alpha = 0.78f),
    cardBorder = CyanPulse.copy(alpha = 0.24f),
    glowPrimary = CyanPulse,
    glowSecondary = SapphireElectric,
    positive = StatusEmerald,
    warning = StatusAmber,
    danger = StatusCoral,
    accentViolet = StatusViolet,
)

private val LightGlassPalette = ZoyaGlassPalette(
    isDark = false,
    canvasStart = FrostCanvas,
    canvasEnd = FrostCard,
    cardFill = FrostSurface.copy(alpha = 0.80f),
    cardFillElevated = Color.White.copy(alpha = 0.92f),
    cardBorder = FrostBorder.copy(alpha = 0.90f),
    glowPrimary = LagoonCyan,
    glowSecondary = OceanPrimary,
    positive = Color(0xFF059669),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDC2626),
    accentViolet = Color(0xFF4F46E5),
)

val LocalZoyaGlass = staticCompositionLocalOf { DarkGlassPalette }

private val ZoyaDarkColorScheme = darkColorScheme(
    primary = CyanPulse,
    onPrimary = MidnightVoid,
    primaryContainer = GlassSlateDark,
    onPrimaryContainer = CyanGlow,
    secondary = SapphireElectric,
    onSecondary = IceWhite,
    secondaryContainer = Color(0xFF15346A),
    onSecondaryContainer = SkyLuminous,
    tertiary = AquaMint,
    onTertiary = MidnightVoid,
    background = MidnightVoid,
    onBackground = IceWhite,
    surface = DeepOcean,
    onSurface = IceWhite,
    surfaceVariant = GlassNavy,
    onSurfaceVariant = MistBlue,
    outline = SubtleBlueBorder,
    outlineVariant = SubtleBlueBorder.copy(alpha = 0.5f),
    error = StatusCoral,
    onError = Color.White,
)

private val ZoyaLightColorScheme = lightColorScheme(
    primary = OceanPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4E6FF),
    onPrimaryContainer = Color(0xFF002F6C),
    secondary = LagoonCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCF2FA),
    onSecondaryContainer = Color(0xFF004054),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    background = FrostCanvas,
    onBackground = FrostInk,
    surface = FrostSurface,
    onSurface = FrostInk,
    surfaceVariant = FrostCard,
    onSurfaceVariant = FrostMuted,
    outline = FrostBorder,
    outlineVariant = FrostBorder.copy(alpha = 0.6f),
    error = Color(0xFFDC2626),
    onError = Color.White,
)

val ZoyaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun ZoyaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) ZoyaDarkColorScheme else ZoyaLightColorScheme
    val glassPalette = if (darkTheme) DarkGlassPalette else LightGlassPalette

    CompositionLocalProvider(LocalZoyaGlass provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ZoyaTypography,
            shapes = ZoyaShapes,
            content = content,
        )
    }
}
