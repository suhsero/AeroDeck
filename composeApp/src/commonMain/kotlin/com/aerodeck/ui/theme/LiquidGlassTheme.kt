package com.aerodeck.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aerodeck.domain.GlassAccent
import com.aerodeck.domain.GlassThemeMode
import com.aerodeck.platform.LightVector

/**
 * Semantic color tokens for AeroDeck's Liquid Glass surfaces and ambient mesh background.
 */
@Immutable
data class LiquidGlassPalette(
    val isDark: Boolean,
    val backgroundBase: Color,
    val backgroundDeep: Color,
    val orbCyan: Color,
    val orbIndigo: Color,
    val orbViolet: Color,
    val orbEmerald: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassElevatedFill: Color,
    val glassBorderBright: Color,
    val glassBorderDim: Color,
    val specularHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val inputFill: Color,
)

val DarkGlassPalette =
    LiquidGlassPalette(
        isDark = true,
        backgroundBase = Color(0xFF060A18),
        backgroundDeep = Color(0xFF0B132B),
        orbCyan = Color(0xFF0EA5E9),
        orbIndigo = Color(0xFF6366F1),
        orbViolet = Color(0xFF8B5CF6),
        orbEmerald = Color(0xFF10B981),
        glassFillTop = Color(0x28FFFFFF),
        glassFillBottom = Color(0x0D94A3B8),
        glassElevatedFill = Color(0x361E293B),
        glassBorderBright = Color(0x70FFFFFF),
        glassBorderDim = Color(0x1E94A3B8),
        specularHighlight = Color(0x45FFFFFF),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFCBD5E1),
        textMuted = Color(0xFF94A3B8),
        success = Color(0xFF34D399),
        warning = Color(0xFFFBBF24),
        danger = Color(0xFFFB7185),
        accentPrimary = Color(0xFF38BDF8),
        accentSecondary = Color(0xFF818CF8),
        inputFill = Color(0x330F172A),
    )

val LightFrostedPalette =
    LiquidGlassPalette(
        isDark = false,
        backgroundBase = Color(0xFFEAF2FF),
        backgroundDeep = Color(0xFFDCE7FA),
        orbCyan = Color(0xFF38BDF8),
        orbIndigo = Color(0xFF818CF8),
        orbViolet = Color(0xFFC084FC),
        orbEmerald = Color(0xFF34D399),
        glassFillTop = Color(0xB8FFFFFF),
        glassFillBottom = Color(0x78E2E8F0),
        glassElevatedFill = Color(0xCCFFFFFF),
        glassBorderBright = Color(0xE6FFFFFF),
        glassBorderDim = Color(0x5594A3B8),
        specularHighlight = Color(0xB0FFFFFF),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF334155),
        textMuted = Color(0xFF64748B),
        success = Color(0xFF059669),
        warning = Color(0xFFD97706),
        danger = Color(0xFFE11D48),
        accentPrimary = Color(0xFF0284C7),
        accentSecondary = Color(0xFF4F46E5),
        inputFill = Color(0x99FFFFFF),
    )

val LocalGlassPalette = staticCompositionLocalOf { DarkGlassPalette }
val LocalLightVector = staticCompositionLocalOf { LightVector() }

private val AeroTypography =
    Typography(
        headlineLarge =
            TextStyle(
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            ),
        headlineMedium =
            TextStyle(
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.3).sp,
            ),
        titleLarge =
            TextStyle(
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        titleMedium =
            TextStyle(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        bodyMedium =
            TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
            ),
        labelMedium =
            TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp,
            ),
        labelSmall =
            TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp,
            ),
    )

/**
 * Provides AeroDeck's Liquid Glass theme tokens and live tilt/cursor light vector to descendants.
 */
@Composable
fun AeroDeckTheme(
    mode: GlassThemeMode,
    lightVector: LightVector,
    content: @Composable () -> Unit,
) {
    val palette =
        when (mode) {
            GlassThemeMode.DARK_GLASS -> DarkGlassPalette
            GlassThemeMode.LIGHT_FROSTED -> LightFrostedPalette
        }

    val colorScheme =
        if (palette.isDark) {
            darkColorScheme(
                primary = palette.accentPrimary,
                secondary = palette.accentSecondary,
                background = palette.backgroundBase,
                surface = palette.backgroundDeep,
                onPrimary = Color(0xFF041222),
                onBackground = palette.textPrimary,
                onSurface = palette.textPrimary,
                error = palette.danger,
            )
        } else {
            lightColorScheme(
                primary = palette.accentPrimary,
                secondary = palette.accentSecondary,
                background = palette.backgroundBase,
                surface = palette.backgroundDeep,
                onPrimary = Color.White,
                onBackground = palette.textPrimary,
                onSurface = palette.textPrimary,
                error = palette.danger,
            )
        }

    CompositionLocalProvider(
        LocalGlassPalette provides palette,
        LocalLightVector provides lightVector,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AeroTypography,
            content = content,
        )
    }
}

fun GlassAccent.toColor(isDark: Boolean): Color {
    val base = Color(argb)
    return if (isDark) {
        base
    } else {
        when (this) {
            GlassAccent.CYAN -> Color(0xFF0284C7)
            GlassAccent.INDIGO -> Color(0xFF4F46E5)
            GlassAccent.VIOLET -> Color(0xFF7C3AED)
            GlassAccent.EMERALD -> Color(0xFF059669)
            GlassAccent.AMBER -> Color(0xFFD97706)
            GlassAccent.ROSE -> Color(0xFFE11D48)
            GlassAccent.CORAL -> Color(0xFFEA580C)
            GlassAccent.ICE -> Color(0xFF0369A1)
        }
    }
}
