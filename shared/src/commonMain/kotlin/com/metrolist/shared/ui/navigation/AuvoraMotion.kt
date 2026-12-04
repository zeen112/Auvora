/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora: one spring for every transition in the app, so screen changes,
// cards and the player artwork all move the same way. Screen transitions
// use it through NavigationMotion; the player artwork morph uses
// albumArtBoundsTransform. The MiniPlayer already morphs into the full
// player through the bottom-sheet morph (morphCollapsedContainer) plus the
// album-art shared element in PlayerScreen, so no second shared element
// is added here: two elements with the same shared key on screen at once
// would fight over the transition.

package com.metrolist.shared.ui.navigation

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

object AuvoraMotion {
    /** Shared spatial spring for screen and card movement. */
    fun <T> spatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.8f, stiffness = 400f)

    /** Slightly snappier spring for fades and other effects. */
    fun <T> effectsSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.85f, stiffness = 500f)

    /** Bounds transform for the player album artwork morph. */
    val albumArtBoundsTransform: BoundsTransform =
        BoundsTransform { _, _ ->
            spring(
                stiffness = Spring.StiffnessMediumLow,
                dampingRatio = Spring.DampingRatioNoBouncy,
            )
        }
}
