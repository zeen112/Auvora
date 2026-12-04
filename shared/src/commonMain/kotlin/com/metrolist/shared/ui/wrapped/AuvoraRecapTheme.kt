/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora Recap look. Unlike every other screen, which follows the app
// theme, Recap builds its own palette from the top song's cover: the seed
// color pulled from the artwork drives a dark gradient ground, so each
// year's Recap looks like its own poster. Nothing here touches the global
// theme or CommonTheme.

package com.metrolist.shared.ui.wrapped

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.metrolist.shared.ui.theme.getGradientColors
import kotlin.math.min
import kotlin.random.Random

/** Recap colors: a dark cover-driven gradient, white ink, and the seed as accent. */
@Immutable
data class AuvoraRecapPalette(
    val gradient: List<Color>,
    val ink: Color,
    val muted: Color,
    val accent: Color,
) {
    val backgroundBrush: Brush get() = Brush.verticalGradient(gradient)
}

/** Palette from the top song's artwork seed; falls back to the theme primary when the cover has no color yet. */
@Composable
fun auvoraRecapPalette(seed: Color?): AuvoraRecapPalette {
    val accent = seed ?: MaterialTheme.colorScheme.primary
    return AuvoraRecapPalette(
        gradient = getGradientColors(accent),
        ink = Color.White,
        muted = Color.White.copy(alpha = 0.72f),
        accent = accent,
    )
}

/**
 * Film grain: deterministic speckles over the gradient, so the Recap ground
 * never reads as a flat digital fill. The same [seed] always draws the same
 * grain, so pages do not shimmer while swiping.
 */
fun Modifier.auvoraRecapGrain(seed: Int): Modifier =
    drawBehind {
        val random = Random(seed)
        val count = (size.width * size.height / 9000f).toInt().coerceIn(120, 420)
        val radius = min(size.width, size.height) / 480f
        repeat(count) {
            val alpha = random.nextFloat() * 0.09f
            drawCircle(
                Color.White.copy(alpha = alpha),
                radius * (0.5f + random.nextFloat()),
                Offset(random.nextFloat() * size.width, random.nextFloat() * size.height),
            )
        }
    }

/** A dark scrim at the bottom so captions stay readable over bright covers. */
fun auvoraRecapScrim(): Brush =
    Brush.verticalGradient(
        0f to Color.Transparent,
        0.55f to Color.Black.copy(alpha = 0.25f),
        1f to Color.Black.copy(alpha = 0.62f),
    )
