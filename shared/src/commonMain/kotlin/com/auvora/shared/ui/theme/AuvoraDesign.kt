/*
 * Auvora Design — SPEK DEFINITIF UI/UX (5 Des 2026).
 *
 * SATU sistem tema tunggal untuk seluruh aplikasi. Jangan buat tema kedua:
 * semua permukaan — kartu, sheet, player, navigasi, dialog, latar — memakai
 * token di file ini. Warna, bentuk, dan kaca dihitung dari satu sumber, jadi
 * tampilan Auvora tetap satu bahasa visual di mana pun ia muncul.
 *
 * DNA Auvora spek definitif (menggantikan krem #F2E3C0 dan aksen violet
 * #8B7CFF ronde 4, serta hijau Spotify ronde 3):
 * - "Tinta kebiruan": latar gelap hitam kebiruan #0E0F12, permukaan/kartu
 *   abu gelap #1A1B1F. Teks utama putih #FFFFFF, teks sekunder abu redup.
 * - "Satu aksen terang": tombol utama memakai PUTIH (teks/ikon di atasnya
 *   tinta gelap). Oranye api hanya untuk streak; hijau/merah hanya untuk
 *   status akun. Jangan memakai warna lain sebagai aksen.
 * - "Gradien cover": latar halaman bergradasi lembut dari warna dominan
 *   cover yang sedang diputar, memudar ke gelap #0E0F12 (lihat
 *   PlayerGradientColor.kt dan ArtworkBackgroundShader.kt).
 * - Font geometris rounded: Plus Jakarta Sans untuk teks UI, Poppins untuk
 *   display — keduanya OFL, dibundel di composeResources/font (lihat
 *   Typography.kt). Judul besar tebal, tracking sedikit negatif.
 * - "Sangat membulat": radius 16–28dp (tile 16, kartu 24, hero 28).
 *   Tombol dan pill penuh. Tap target minimal 48dp.
 * - Ikon outline tipis; ikon utama (play/pause, tab aktif) solid.
 * - Transisi halus (spring), efek tekan scale 0.95, haptic ringan.
 *   Kontras teks mengikuti WCAG AA di atas #0E0F12.
 * - Logo gelombang "A" krem tetap menjadi tanda pengenal aplikasi (ikon
 *   aplikasi dan splash mark tidak berubah); krem bukan aksen UI.
 *
 * ATURAN PAKAI KACA (pilih varian berdasarkan apa yang ada di belakangnya):
 * - FROSTED (default): panel di atas konten yang harus tetap terbaca
 *   (daftar lagu, sheet, dialog, kartu Home, panel kontrol player).
 *   Translusensi sedang, border hairline.
 * - LIQUID: permukaan yang harus sedikit lebih menonjol — tombol utama
 *   (play), kartu hero streak. Tint lebih kuat dari FROSTED, tetap satu
 *   lapis, tanpa kilau tambahan.
 * - DEEP: lapisan paling belakang saat artwork memenuhi layar (latar
 *   player, scrim di bawah sheet). Gelap, nyaris opak, supaya teks di
 *   atasnya tetap kontras.
 * - Jangan menumpuk kaca di atas kaca: satu permukaan, satu lapis. Bila
 *   sebuah kartu duduk di atas panel kaca lain, kartu itu memakai
 *   permukaan solid (surfaceContainer).
 * - Blur hanya dari artwork yang sudah di-cache (LiquidBackground /
 *   artworkBlur). Jangan pernah blur per-frame atau blur pada permukaan
 *   yang bergerak.
 *
 * ATURAN WARNA:
 * - Aksen dipakai hemat dan bermakna: aksen aktif, progres, indikator
 *   terpilih, dan tombol utama. Jangan jadikan aksen warna latar penuh,
 *   dan jangan menabur aksen di setiap rak atau tombol — satu layar cukup
 *   punya satu atau dua titik aksen.
 * - Warna aksen lain (oranye api, dsb.) hanya untuk maknanya sendiri
 *   (api streak = oranye; status = warna sistem). Jangan memakai warna
 *   aksen sebagai pengganti aksen utama.
 * - Di tema terang, kaca mengambil tint gelap tipis supaya border dan teks
 *   tetap terbaca; di tema gelap, kaca mengambil tint terang.
 *
 * ATURAN BENTUK:
 * - Kartu konten: AuvoraRadii.card (24.dp). Hero (streak, artwork player):
 *   AuvoraRadii.hero (28.dp). Tile kecil: AuvoraRadii.tile (16.dp).
 * - Tombol dan pill: penuh (100.dp). Sheet: hanya sudut atas
 *   (AuvoraRadii.sheet, 28.dp). Dialog: AuvoraRadii.dialog (24.dp).
 * - Droplet dipakai untuk aksen kecil yang harus terasa cair (tile api,
 *   badge, kartu sorotan) — jangan pakai droplet untuk semua kartu, atau
 *   ia berhenti istimewa.
 * - Nav bawah: satu pil mengambang translusen gelap; tab aktif = pil
 *   putih dengan ikon + label gelap. Saat scroll ke bawah, nav menciut
 *   jadi satu tombol bulat berisi ikon tab aktif dan mini player mengecil.
 *   Chip: pil gelap; yang terpilih = putih dengan teks gelap. Search bar: pil.
 *
 * ATURAN SPACING: pakai MdSpacing (xxs 4, xs 8, sm 16, md 24, lg 32,
 * xl 48). Jarak antar-rak Home: md (24.dp) di layar lebar, sm (16.dp) di
 * ponsel. Jangan menambah skala spacing baru di file ini.
 *
 * PERFORMA:
 * - Token di sini adalah nilai (Dp/Color/Shape), bukan composable yang
 *   membaca state — membacanya tidak memicu recomposition.
 * - GlassPanel memakai satu Surface; jangan menambah lapisan blur,
 *   gradasi, atau animasi di dalamnya.
 * - Animasi hanya di dalam ikon (api, logo): graphicsLayer + Canvas lokal,
 *   tidak pernah di level kartu atau layar.
 */

package com.auvora.shared.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Jangkar aksen Auvora spek definitif: PUTIH. Tombol utama, progres, dan
// indikator terpilih memakai putih di atas tinta gelap — satu-satunya
// definisi nilai ini di codebase.
val AuvoraAccent = Color.White

// Krem Auvora, diambil dari ikon utama (gelombang "A" krem di atas kotak
// hitam membulat). Krem HANYA untuk logo (splash mark, ikon aplikasi) —
// bukan aksen UI. Jangan memakai krem untuk progres, indikator terpilih,
// atau tombol.
val AuvoraCream = Color(0xFFF2E3C0)

object AuvoraDesign {
    // Aksen yang sama, sebagai anggota objek agar mudah ditemukan dari token.
    val Accent: Color = AuvoraAccent

    // Aksen yang lebih dalam, untuk teks/ikon gelap di atas tombol putih di
    // tema terang (aksen putih tidak terbaca di atas permukaan terang).
    val AccentDeep = Color(0xFF3A3A3E)

    // Latar gelap spek definitif: hitam kebiruan #0E0F12 dan permukaan
    // abu gelap #1A1B1F. Gradasi latar halaman memudar ke Background.
    val Background = Color(0xFF0E0F12)
    val Surface = Color(0xFF1A1B1F)

    // Latar smoke untuk mode Liquid Glass: abu gelap yang sedikit lebih
    // terang dari Background, supaya permukaan kaca translusen tetap terbaca
    // di atasnya tanpa mengorbankan kontras teks putih.
    val SmokeBackground = Color(0xFF23262B)

    // Tint gelap untuk latar: permukaan abu gelap di atas tinta, bukan
    // hitam polos. Dipakai untuk gradasi latar splash/onboarding.
    val AccentGlow = Surface
    val AccentDark = Background

    // Teks sekunder abu redup dan teks utama putih.
    val SecondaryText = Color(0xFFA9ABB0)

    // Krem logo, sebagai anggota objek agar mudah ditemukan dari token.
    val Cream: Color = AuvoraCream

    // Krem yang lebih dalam, untuk aksen di tema terang (teks/ikon di atas krem).
    val CreamDeep = Color(0xFFE3CFA0)

    // Tinta — hitam kebiruan spek definitif. Dipakai untuk latar splash,
    // tile logo, dan teks di atas aksen putih.
    val Ink = Color(0xFF0E0F12)
    val InkSoft = Color(0xFF1A1B1F)

    // Api streak: oranye menyala dengan inti kuning pucat. Satu-satunya
    // tempat oranye dipakai adalah api — jangan pakai oranye untuk aksen lain.
    val Flame = Color(0xFFFF6D00)
    val FlameLight = Color(0xFFFFB300)
    val FlamePale = Color(0xFFFFD54F)

    // Status akun: hijau untuk terhubung/aktif, merah untuk putus/error.
    // Satu-satunya tempat hijau/merah dipakai adalah status — jangan pakai
    // untuk aksen lain.
    val StatusGreen = Color(0xFF34C759)
    val StatusRed = Color(0xFFFF453A)

    /**
     * Gradasi latar Auvora spek definitif: permukaan abu gelap di atas,
     * memudar ke tinta hitam kebiruan di bawah. Dipakai untuk layar penuh
     * bermuatan merek (splash, onboarding) — bukan untuk latar daftar.
     * Latar halaman bermusik memakai gradasi dari warna dominan cover
     * (lihat PlayerGradientColor.coverGradientColors).
     */
    fun backgroundBrush(): Brush =
        Brush.verticalGradient(
            listOf(AccentGlow, AccentDark, Ink),
        )
}

/** Varian kaca — pilih berdasarkan apa yang ada di belakang permukaan. */
enum class AuvoraGlassVariant {
    FROSTED,
    LIQUID,
    DEEP,
}

data class AuvoraGlassColors(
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
    // Accent tint for highlighted controls on glass surfaces.
    val accent: Color,
)

@Composable
fun rememberAuvoraGlassColors(): AuvoraGlassColors {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val glassEnabled = isLiquidGlass()
    return remember(scheme, isDark, glassEnabled) {
        if (glassEnabled) auvoraGlassColors(scheme, isDark) else auvoraSolidColors(scheme, isDark)
    }
}

/**
 * Opaque counterpart of [auvoraGlassColors], used when Liquid Glass is
 * switched off: the same surfaces fully opaque, with no hairline border,
 * so panels read as solid Auvalys surfaces instead of glass.
 */
fun auvoraSolidColors(
    scheme: ColorScheme,
    isDark: Boolean,
): AuvoraGlassColors =
    auvoraGlassColors(scheme, isDark).copy(
        surface = scheme.surfaceContainer,
        surfaceStrong = scheme.surfaceContainerHigh,
        surfaceTint = scheme.primaryContainer,
        border = Color.Transparent,
    )

fun auvoraGlassColors(
    scheme: ColorScheme,
    isDark: Boolean,
): AuvoraGlassColors {
    val edge = if (isDark) Color.White else Color.Black
    return AuvoraGlassColors(
        surface = scheme.surfaceContainer.copy(alpha = AuvoraGlassAlpha.SURFACE),
        surfaceStrong = scheme.surfaceContainerHigh.copy(alpha = AuvoraGlassAlpha.SURFACE_STRONG),
        surfaceTint = scheme.primaryContainer.copy(alpha = AuvoraGlassAlpha.SURFACE),
        border = edge.copy(alpha = if (isDark) AuvoraGlassAlpha.BORDER_DARK else AuvoraGlassAlpha.BORDER_LIGHT),
        highlight = Color.White.copy(alpha = if (isDark) AuvoraGlassAlpha.HIGHLIGHT_DARK else AuvoraGlassAlpha.HIGHLIGHT_LIGHT),
        scrim = Color.Black.copy(alpha = AuvoraGlassAlpha.SCRIM),
        accent = AuvoraAccent.copy(alpha = if (isDark) AuvoraGlassAlpha.ACCENT_DARK else AuvoraGlassAlpha.ACCENT_LIGHT),
    )
}

/** Satu-satunya definisi angka translusensi kaca di codebase. */
object AuvoraGlassAlpha {
    // Kaca: permukaannya sedikit lebih opak (konten di belakang tidak ikut
    // "ramai"), border dan kilau lebih tipis.
    const val SURFACE = 0.78f
    const val SURFACE_STRONG = 0.86f
    const val SURFACE_LOWEST = 0.55f
    const val SURFACE_LOW = 0.62f
    const val SURFACE_HIGH = 0.84f
    const val SURFACE_HIGHEST = 0.9f
    const val BORDER_DARK = 0.14f
    const val BORDER_LIGHT = 0.10f
    const val HIGHLIGHT_DARK = 0.18f
    const val HIGHLIGHT_LIGHT = 0.20f
    const val SCRIM = 0.28f
    const val ACCENT_DARK = 0.9f
    const val ACCENT_LIGHT = 0.75f
}

/** Radius dan bentuk cair Auvora — spek definitif: sangat membulat 16–28dp. */
object AuvoraRadii {
    val tile: Dp = 16.dp
    val card: Dp = 24.dp
    val hero: Dp = 28.dp
    val sheet: Dp = 28.dp
    val dialog: Dp = 24.dp
    val control: Dp = 20.dp
    val pill: Dp = 100.dp
}

/** Bentuk cair Auvora. */
object AuvoraShapes {
    val tile = RoundedCornerShape(AuvoraRadii.tile)
    val card = RoundedCornerShape(AuvoraRadii.card)
    val hero = RoundedCornerShape(AuvoraRadii.hero)
    val dialog = RoundedCornerShape(AuvoraRadii.dialog)
    val pill = RoundedCornerShape(AuvoraRadii.pill)

    // Droplet: sudut yang mengalir — sedikit lebih besar di kiri-atas dan
    // kanan-bawah, ketat di dua sudut lainnya. Asimetrinya lembut dan
    // konsisten (24.dp lawan 12.dp), bukan ekstrem. Untuk aksen kecil
    // (tile api, badge, kartu sorotan), bukan untuk semua kartu.
    val droplet =
        RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 12.dp,
            bottomEnd = 24.dp,
            bottomStart = 12.dp,
        )
    val dropletMirrored =
        RoundedCornerShape(
            topStart = 12.dp,
            topEnd = 24.dp,
            bottomEnd = 12.dp,
            bottomStart = 24.dp,
        )
    val topSheet =
        RoundedCornerShape(
            topStart = AuvoraRadii.sheet,
            topEnd = AuvoraRadii.sheet,
        )
}

/** Elevasi bayangan Auvora — lembut, satu sumber, tanpa bayangan keras. */
object AuvoraElevation {
    val card: Dp = 6.dp
    val hero: Dp = 12.dp
    val floating: Dp = 8.dp
    val dialog: Dp = 16.dp
}

object AuvoraGlass {
    val BorderWidth: Dp = 1.dp

    // Radius blur latar cair (LiquidBackground): backdrop artwork yang sudah
    // di-cache, bukan blur per-frame.
    val BlurRadius: Dp = 24.dp

    /** Border hairline untuk permukaan kaca. */
    fun border(colors: AuvoraGlassColors): BorderStroke = BorderStroke(BorderWidth, colors.border)

    /**
     * Gradasi specular: kilau tipis di tepi atas permukaan kaca, seolah
     * cahaya memantul di cairan. Dipakai hanya untuk logo splash — panel
     * kaca (GlassPanel) tidak lagi memakai kilau ini, supaya satu
     * permukaan benar-benar satu lapis.
     */
    fun specularBrush(colors: AuvoraGlassColors): Brush =
        Brush.verticalGradient(
            listOf(colors.highlight.copy(alpha = 0.30f), colors.highlight.copy(alpha = 0.03f), Color.Transparent),
        )

    /** Warna permukaan untuk satu varian kaca. */
    fun surfaceFor(
        variant: AuvoraGlassVariant,
        colors: AuvoraGlassColors,
    ): Color =
        when (variant) {
            AuvoraGlassVariant.FROSTED -> colors.surface
            AuvoraGlassVariant.LIQUID -> colors.surfaceStrong
            AuvoraGlassVariant.DEEP -> colors.surfaceStrong.copy(alpha = 0.92f)
        }
}

/**
 * Panel kaca Auvora: satu Surface translusen + border hairline. Satu-satunya
 * cara membuat panel kaca baru — jangan merakit Surface + border + gradasi
 * secara manual di layar, supaya semua panel kaca berperilaku sama dan tidak
 * ada yang menambah lapisan blur, kilau, atau kaca kedua di atasnya.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = AuvoraShapes.card,
    variant: AuvoraGlassVariant = AuvoraGlassVariant.FROSTED,
    content: @Composable () -> Unit,
) {
    val colors = rememberAuvoraGlassColors()
    val surface = AuvoraGlass.surfaceFor(variant, colors)
    Box(
        modifier =
            modifier
                .clip(shape)
                .background(surface, shape)
                .border(AuvoraGlass.border(colors), shape),
    ) {
        content()
    }
}

/** Translucent variant of a generated color scheme for Liquid Glass mode.
 * Every container surface turns to glass — not just surfaceContainer*:
 * primary/secondary/tertiaryContainer (chips, player buttons, selected
 * controls) and surfaceDim/surfaceBright/inverseSurface were still opaque,
 * so bars and cards built from them never looked like glass. The page
 * background (background/surface) and all accent and text colors stay
 * opaque so the window background and text contrast are unchanged. */
fun ColorScheme.auvoraLiquidGlass(): ColorScheme =
    copy(
        surfaceVariant = surfaceVariant.copy(alpha = AuvoraGlassAlpha.SURFACE),
        primaryContainer = primaryContainer.copy(alpha = AuvoraGlassAlpha.SURFACE),
        secondaryContainer = secondaryContainer.copy(alpha = AuvoraGlassAlpha.SURFACE),
        tertiaryContainer = tertiaryContainer.copy(alpha = AuvoraGlassAlpha.SURFACE),
        errorContainer = errorContainer.copy(alpha = AuvoraGlassAlpha.SURFACE),
        surfaceDim = surfaceDim.copy(alpha = AuvoraGlassAlpha.SURFACE),
        surfaceBright = surfaceBright.copy(alpha = AuvoraGlassAlpha.SURFACE),
        inverseSurface = inverseSurface.copy(alpha = AuvoraGlassAlpha.SURFACE),
        surfaceContainerLowest = surfaceContainerLowest.copy(alpha = AuvoraGlassAlpha.SURFACE_LOWEST),
        surfaceContainerLow = surfaceContainerLow.copy(alpha = AuvoraGlassAlpha.SURFACE_LOW),
        surfaceContainer = surfaceContainer.copy(alpha = AuvoraGlassAlpha.SURFACE),
        surfaceContainerHigh = surfaceContainerHigh.copy(alpha = AuvoraGlassAlpha.SURFACE_HIGH),
        surfaceContainerHighest = surfaceContainerHighest.copy(alpha = AuvoraGlassAlpha.SURFACE_HIGHEST),
    )
