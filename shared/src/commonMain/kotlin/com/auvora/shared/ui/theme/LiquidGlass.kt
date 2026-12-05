/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Compatibility layer for the Liquid Glass theme style
// (ThemeStyle.LIQUID_GLASS). All tokens live in AuvoraDesign.kt — the single
// source of truth for the "Liquid Glassmorphism" design system. The symbols
// below only delegate to it, so existing call sites keep working without a
// second copy of any value.
//
// Glass surfaces stay translucent so artwork and content behind them show
// through; the seed colour still comes from the same artwork/system source as
// Material You, only the surfaces change. Real backdrop blur is provided by
// the platform blur helpers where a blurred image is drawn behind the surface
// (see LiquidBackground and artworkBlur); everywhere else the translucency
// plus the hairline highlight border carries the glass look.

package com.auvora.shared.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.auvora.shared.settings.Settings
import com.auvora.shared.settings.ThemeStyle

val LocalThemeStyle = compositionLocalOf { ThemeStyle.LIQUID_GLASS }

@Composable
fun isLiquidGlass(): Boolean = Settings.shared.liquidGlassEnabled && Settings.shared.themeStyle == ThemeStyle.LIQUID_GLASS

val LiquidGlassCardRadius get() = AuvoraRadii.card
val LiquidGlassSmallRadius get() = AuvoraRadii.tile
val LiquidGlassBlurRadius get() = AuvoraGlass.BlurRadius

// Large radius for hero surfaces (streak card, player artwork): the floating
// liquid-card look, deeper than the standard card radius.
val LiquidGlassHeroRadius get() = AuvoraRadii.hero

typealias LiquidGlassColors = AuvoraGlassColors

@Composable
fun rememberLiquidGlassColors(): LiquidGlassColors = rememberAuvoraGlassColors()

fun liquidGlassColors(
    scheme: ColorScheme,
    isDark: Boolean,
): LiquidGlassColors = auvoraGlassColors(scheme, isDark)

fun liquidGlassBorder(colors: LiquidGlassColors): BorderStroke = AuvoraGlass.border(colors)

// Translucent variant of a generated color scheme for Liquid Glass mode.
// The background and surface stay opaque so the window background and text
// contrast are unchanged; only the container surfaces turn to glass.
fun ColorScheme.liquidGlass(): ColorScheme = auvoraLiquidGlass()
