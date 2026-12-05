package com.auvora.shared.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.auvora.shared.ui.theme.AuvoraDesign
import com.auvora.shared.ui.theme.toHsv

fun interpolatePlayerGradientColor(
    start: Color,
    stop: Color,
    fraction: Float,
): Color =
    Color(
        red = start.red + fraction * (stop.red - start.red),
        green = start.green + fraction * (stop.green - start.green),
        blue = start.blue + fraction * (stop.blue - start.blue),
        alpha = start.alpha + fraction * (stop.alpha - start.alpha),
    )

/**
 * Gradien latar halaman dari warna dominan cover yang sedang diputar:
 * warna dominan (diredupkan supaya teks tetap kontras) di atas, memudar
 * lewat campuran dengan tinta, ke tinta hitam kebiruan #0E0F12 di bawah.
 * Tidak ada warna contoh yang di-hardcode di sini — [dominant] selalu
 * berasal dari artwork lagu yang sedang diputar (lihat
 * [com.auvora.shared.ui.theme.rememberArtworkSeedColor]); bila tidak ada
 * artwork, pemanggil memakai warna aksen skema sebagai gantinya.
 */
fun coverGradientColors(dominant: Color): List<Color> {
    // Redupkan dominan ke ~55% kecerahan dan ~80% saturasi supaya teks
    // putih di atasnya tetap memenuhi WCAG AA.
    val hsv = dominant.toHsv()
    val dimmed = Color.hsv(hsv[0], (hsv[1] * 0.8f).coerceIn(0f, 1f), (hsv[2] * 0.55f).coerceIn(0f, 1f))
    val mid = lerp(dimmed, AuvoraDesign.Background, 0.55f)
    return listOf(dimmed, mid, AuvoraDesign.Background, AuvoraDesign.Background)
}

/**
 * Versi menganimasikan [coverGradientColors]: tiap stop warna bergerak
 * halus (500ms) saat lagu berganti, jadi latar tidak meloncat dari satu
 * warna dominan ke warna dominan berikutnya. Animasi hanya mengubah warna
 * (bukan layout), jadi tidak memicu recomposition layar penuh.
 */
@Composable
fun rememberAnimatedCoverGradientColors(dominant: Color): List<Color> {
    val stops = coverGradientColors(dominant)
    return stops.map { stop ->
        val animated by animateColorAsState(stop, tween(500), label = "coverGradientStop")
        animated
    }
}
