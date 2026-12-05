/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora motion language: one fluid language for every movement in the app,
// built to serve the Liquid Glass theme. Motion feels like liquid glass
// flowing, never stiff: soft springs with no hard bounce, eases that settle
// slowly, and only transform/alpha animation (graphicsLayer) so nothing
// recomposes per frame.
//
// The vocabulary, in words:
// - Spatial (screen and card movement): a soft spring, damping 0.82,
//   stiffness 380. It glides and settles without overshoot.
// - Effects (fades, scrims, highlights): a snappier spring, damping 0.9,
//   stiffness 600. Fades arrive quickly but land softly.
// - Sheets (bottom sheets, the player morph): a heavier spring, damping
//   0.86, stiffness 320. Glass is weighty; sheets glide up and settle.
// - Dialogs and popups: damping 0.88, stiffness 500, growing from 0.94
//   scale. A popup blooms instead of popping.
// - Press (buttons, tiles, nav items): a quick spring, damping 0.7,
//   stiffness 700, squishing to 0.95 scale. Feedback is felt at once.
// - Nav collapse: the floating bar shrinks to one round button (active
//   tab icon) on a soft spring, damping 0.85, stiffness 400, when the
//   user scrolls down; it springs back on scroll up or on tap.
// - Swipe back and the mini-player return keep the springs they already
//   had (no-bounce settle, gentle bouncy return); only their names moved
//   here so every spring lives in one place.
// - Lists: items enter staggered, 24ms apart, capped at the first 8
//   items, fading and sliding a twelfth of their height. No parallax:
//   it costs scroll performance while a song is playing.
//
// Every spec below is cheap by construction: springs and tweens drive
// graphicsLayer transform/alpha only. Do not animate a property that
// recomposes layout per frame, and do not add per-frame blur.

package com.auvora.shared.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer

object AuvoraMotion {
    /** The liquid ease: fast out of the gate, then a long soft settle. */
    val LiquidEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** Shared spatial spring for screen and card movement. */
    fun <T> spatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.82f, stiffness = 380f)

    /** Slightly snappier spring for fades and other effects. */
    fun <T> effectsSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.9f, stiffness = 600f)

    /** Heavy, gliding spring for bottom sheets and the player morph. */
    fun <T> sheetSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.86f, stiffness = 320f)

    /** Blooming spring for dialogs and popups. */
    fun <T> dialogSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.88f, stiffness = 500f)

    /** Quick squish spring for press feedback. */
    fun <T> pressSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.7f, stiffness = 700f)

    /** Spring for the floating navigation bar collapsing to one round button (and back). */
    fun <T> navCollapseSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.85f, stiffness = 400f)

    /** Settle spring for swipe-back gestures: no bounce, gentle stop. */
    fun <T> swipeBackSpec(): FiniteAnimationSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

    /** Gentle bouncy spring for the mini-player swipe return. */
    fun <T> miniPlayerReturnSpec(): FiniteAnimationSpec<T> =
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)

    /** Artwork morph spring for shared-element artwork transitions. */
    fun <T> artworkSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.85f, stiffness = 350f)

    /**
     * Shared-element key for the mini player cover morphing into the full
     * player artwork. The morph itself is driven by the player bottom
     * sheet (morphCollapsedContainer) together with CrossfadeArtwork; this
     * key names the shared artwork so both ends refer to the same element.
     */
    const val MINI_PLAYER_ARTWORK_SHARED_KEY = "mini-player-artwork"

    /** Bounds transform for the mini player cover -> full player artwork morph. */
    val miniPlayerArtworkBoundsTransform: BoundsTransform =
        BoundsTransform { _, _ -> artworkSpec() }

    /** Bounds transform for the player album artwork morph. */
    val albumArtBoundsTransform: BoundsTransform =
        BoundsTransform { _, _ -> artworkSpec() }

    /** Bounds tween for the desktop player artwork morph. */
    fun artworkBoundsSpec(): FiniteAnimationSpec<Rect> = tween(durationMillis = 320, easing = LiquidEasing)

    /** Plain liquid fade, for desktop player visibility and similar fades. */
    fun <T> fadeSpec(durationMillis: Int = 200): FiniteAnimationSpec<T> = tween(durationMillis, easing = LiquidEasing)

    /** A sheet glides up from a third of its height while fading in. */
    fun sheetEnter(): EnterTransition = fadeIn(effectsSpec()) + slideInVertically(sheetSpec()) { it / 3 }

    /** A sheet sinks back down a third of its height while fading out. */
    fun sheetExit(): ExitTransition = fadeOut(effectsSpec()) + slideOutVertically(sheetSpec()) { it / 3 }

    /** A dialog blooms from 0.94 scale while fading in. */
    fun dialogEnter(): EnterTransition = fadeIn(effectsSpec()) + scaleIn(dialogSpec(), initialScale = 0.94f)

    /** A dialog shrinks towards 0.96 scale while fading out. */
    fun dialogExit(): ExitTransition = fadeOut(effectsSpec()) + scaleOut(dialogSpec(), targetScale = 0.96f)

    /** Gap in milliseconds between consecutive list items entering. */
    const val STAGGER_STEP_MS = 24

    /** Only the first items stagger; later items enter together. */
    const val STAGGER_MAX_ITEMS = 8

    /** Entrance delay for the item at [index], capped so long lists stay fast. */
    fun staggerDelayMs(index: Int): Int = index.coerceIn(0, STAGGER_MAX_ITEMS - 1) * STAGGER_STEP_MS

    /** List item entrance: fade plus a short rise, delayed by [index]. */
    fun staggerEnter(index: Int): EnterTransition {
        val delay = staggerDelayMs(index)
        return fadeIn(tween(durationMillis = 240, delayMillis = delay, easing = LiquidEasing)) +
            slideInVertically(
                animationSpec = tween(durationMillis = 300, delayMillis = delay, easing = LiquidEasing),
                initialOffsetY = { it / 12 },
            )
    }

    /** List item exit: a plain quick fade, never staggered. */
    fun staggerExit(): ExitTransition = fadeOut(tween(durationMillis = 150, easing = LiquidEasing))
}

/** Scale an element is pressed to (spek definitif: 0.95). Keep it subtle: glass dents, it never collapses. */
const val AUVORA_PRESS_SCALE = 0.95f

/**
 * Liquid press feedback for a clickable element: while [interactionSource]
 * reports pressed, the element squishes to [AUVORA_PRESS_SCALE] on a quick
 * spring and springs back on release. Applied through graphicsLayer only,
 * so pressing never recomposes the content underneath.
 *
 * Pass the same [interactionSource] the element's clickable uses.
 */
@Composable
fun Modifier.auvoraPress(
    interactionSource: InteractionSource,
    pressedScale: Float = AUVORA_PRESS_SCALE,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = AuvoraMotion.pressSpec(),
        label = "auvoraPress",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
        transformOrigin = TransformOrigin.Center
    }
}

/**
 * Staggered entrance for one list item at [index]: it fades and rises in
 * after the items before it. Wrap the item content; the visibility starts
 * visible so the entrance plays once on first composition.
 */
@Composable
fun AuvoraStaggerItem(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = true,
        modifier = modifier,
        enter = AuvoraMotion.staggerEnter(index),
        exit = AuvoraMotion.staggerExit(),
    ) {
        content()
    }
}
