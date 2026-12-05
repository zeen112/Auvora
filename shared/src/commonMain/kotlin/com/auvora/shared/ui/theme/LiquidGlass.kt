/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Central tokens for the Liquid Glass theme style (ThemeStyle.LIQUID_GLASS).
// Glass surfaces stay translucent so artwork and content behind them show
// through; the seed colour still comes from the same artwork/system source as
// Material You, only the surfaces change. Real backdrop blur is provided by
// the platform blur helpers where a blurred image is drawn behind the surface
// (see LiquidBackground and artworkBlur); everywhere else the translucency
// plus the hairline highlight border carries the glass look.

package com.auvora.shared.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.auvora.shared.settings.Settings
import com.auvora.shared.settings.ThemeStyle

val LocalThemeStyle = compositionLocalOf { ThemeStyle.LIQUID_GLASS }

@Composable
fun isLiquidGlass(): Boolean = Settings.shared.themeStyle == ThemeStyle.LIQUID_GLASS

val LiquidGlassCardRadius = 20.dp
val LiquidGlassSmallRadius = 16.dp
val LiquidGlassBlurRadius = 24.dp

// Large radius for hero surfaces (streak card, player artwork): the Auvalys-like
// floating-card look, deeper than the standard card radius.
val LiquidGlassHeroRadius = 28.dp

// Auvora cream accent, taken from the main icon (cream wave "A" on a black
// rounded square). Used sparingly as the accent that sets Auvora apart from
// Auvalys, e.g. the recognize-music button and the active progress track.
val AuvoraCream = Color(0xFFF2E3C0)

data class LiquidGlassColors(
    val surface: Color,
    val surfaceStrong: Color,
    // Primary-tinted translucent surface, used where the opaque surface was a
    // primary container (e.g. the expressive miniplayer).
    val surfaceTint: Color,
    // Hairline border around glass surfaces.
    val border: Color,
    // Brighter top-edge sheen, used for gradient overlays on artwork tiles.
    val highlight: Color,
    val scrim: Color,
    // Cream accent tint for highlighted controls on glass surfaces.
    val accentCream: Color,
)

@Composable
fun rememberLiquidGlassColors(): LiquidGlassColors {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    return remember(scheme, isDark) { liquidGlassColors(scheme, isDark) }
}

fun liquidGlassColors(
    scheme: ColorScheme,
    isDark: Boolean,
): LiquidGlassColors {
    val edge = if (isDark) Color.White else Color.Black
    return LiquidGlassColors(
        surface = scheme.surfaceContainer.copy(alpha = 0.72f),
        surfaceStrong = scheme.surfaceContainerHigh.copy(alpha = 0.8f),
        surfaceTint = scheme.primaryContainer.copy(alpha = 0.72f),
        border = edge.copy(alpha = if (isDark) 0.22f else 0.12f),
        highlight = Color.White.copy(alpha = if (isDark) 0.35f else 0.45f),
        scrim = Color.Black.copy(alpha = 0.28f),
        accentCream = AuvoraCream.copy(alpha = if (isDark) 0.9f else 0.75f),
    )
}

fun liquidGlassBorder(colors: LiquidGlassColors): BorderStroke = BorderStroke(1.dp, colors.border)

// Translucent variant of a generated color scheme for Liquid Glass mode.
// The background and surface stay opaque so the window background and text
// contrast are unchanged; only the container surfaces turn to glass.
fun ColorScheme.liquidGlass(): ColorScheme =
    copy(
        surfaceVariant = surfaceVariant.copy(alpha = 0.72f),
        surfaceContainerLowest = surfaceContainerLowest.copy(alpha = 0.55f),
        surfaceContainerLow = surfaceContainerLow.copy(alpha = 0.62f),
        surfaceContainer = surfaceContainer.copy(alpha = 0.7f),
        surfaceContainerHigh = surfaceContainerHigh.copy(alpha = 0.78f),
        surfaceContainerHighest = surfaceContainerHighest.copy(alpha = 0.85f),
    )
