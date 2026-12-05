/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Bentuk Material global Auvora: radius cair dari AuvoraDesign, bukan angka
 * rounded standar. Satu sumber bentuk — lihat AuvoraDesign.kt.
 */

package com.auvora.shared.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auvora.shared.settings.Settings

val AuvoraMaterialShapes =
    Shapes(
        extraSmall = RoundedCornerShape(AuvoraRadii.tile),
        small = RoundedCornerShape(AuvoraRadii.card),
        medium = RoundedCornerShape(AuvoraRadii.card),
        large = RoundedCornerShape(AuvoraRadii.hero),
        extraLarge = RoundedCornerShape(AuvoraRadii.hero),
    )

object ComponentShapes {
    val CardShape = AuvoraShapes.card
    val BottomSheetShape = AuvoraShapes.topSheet
    val SmallThumbnailShape get() = RoundedCornerShape(uiEnhanced(16.dp, AuvoraRadii.tile))
    val ThumbnailShape get() = RoundedCornerShape(uiEnhanced(16.dp, AuvoraRadii.tile))
    val AlbumArtShape get() = RoundedCornerShape(uiEnhanced(16.dp, AuvoraRadii.hero))
    val MenuExteriorShape = RoundedCornerShape(AuvoraRadii.hero)
    val MenuGroupShape = RoundedCornerShape(AuvoraRadii.card)
    val MenuItemShape = RoundedCornerShape(16.dp)
    val SearchExteriorCornerRadius = AuvoraRadii.card
    val SearchItemCornerRadius = 12.dp
}

fun <T> uiEnhanced(
    legacy: T,
    enhanced: T,
): T = if (Settings.shared.uiEnhancements) enhanced else legacy

fun gridCellShape(): RoundedCornerShape = RoundedCornerShape(uiEnhanced(12.dp, AuvoraRadii.tile))

fun gridCellInset(): Dp = uiEnhanced(1.dp, 4.dp)
