/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Dimensi spek definitif Auvora — satu sumber angka layout yang dipakai
 * fondasi dan komponen global (mini player, nav bawah, tombol). Angka di
 * sini adalah nilai, bukan composable — membacanya tidak memicu
 * recomposition.
 */

package com.auvora.shared.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AuvoraDimensions {
    /** Tap target minimal spek definitif (WCAG): semua kontrol sentuh. */
    val TapTarget: Dp = 48.dp

    /** Tinggi mini player penuh (pill mengambang). */
    val MiniPlayerHeight: Dp = 64.dp

    /** Tinggi mini player mengecil saat nav bawah menciut. */
    val MiniPlayerCompactHeight: Dp = 48.dp

    /** Cover bulat mini player penuh; berputar saat lagu diputar. */
    val MiniPlayerCoverSize: Dp = 44.dp

    /** Cover bulat mini player mengecil. */
    val MiniPlayerCompactCoverSize: Dp = 36.dp

    /** Tombol play/pause lingkaran putih mini player. */
    val MiniPlayerPlayButtonSize: Dp = 48.dp

    /** Ikon di dalam tombol play/pause lingkaran putih. */
    val MiniPlayerPlayIconSize: Dp = 24.dp

    /** Tinggi pil nav bawah mengambang. */
    val NavigationBarHeight: Dp = 64.dp

    /** Tinggi item tab di dalam pil nav. */
    val NavigationItemHeight: Dp = 48.dp

    /** Satu tombol bulat nav saat menciut (ikon tab aktif). */
    val NavigationCollapsedSize: Dp = 56.dp

    /** Jarak antara mini player mengecil dan tombol nav yang menciut. */
    val NavigationCollapsedGap: Dp = 12.dp

    /** Ketebalan garis progres tipis di tepi mini player. */
    val MiniPlayerProgressThickness: Dp = 2.dp
}
