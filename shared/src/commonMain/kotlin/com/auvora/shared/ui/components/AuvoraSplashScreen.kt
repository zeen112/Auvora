package com.auvora.shared.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private val BgColor = Color(0xFF121212)
private val FgColor = Color(0xFFF5F4F0)
private val TileColor = Color(0xFF1A1A1A)
private const val TOTAL_MS = 5100f

// Skala konten splash (logo + animasi) terhadap ukuran layar. Desain digambar
// di ruang 360x640 lalu diskalakan agar muat; tanpa faktor ini squircle
// 200dp memenuhi >50% lebar layar dan splash tampak kebesaran. 0.6 membuat
// tile ~1/3 lebar layar, tetap jelas dan tidak terpotong di layar kecil.
private const val CONTENT_SCALE = 0.6f

// ---------- easing & helper timeline ----------
private fun seg(
    t: Float,
    a: Float,
    b: Float,
) = ((t - a) / (b - a)).coerceIn(0f, 1f)

private fun easeOut(x: Float) = 1f - (1f - x).pow(3)

private fun easeInOut(x: Float) = if (x < .5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f

// ---------- logo "AV" (ruang desain 360x360, diskalakan ke squircle 200x200) ----------
private fun mainStroke() =
    Path().apply {
        moveTo(55f, 260f)
        cubicTo(80f, 232f, 108f, 160f, 122f, 120f)
        cubicTo(129f, 102f, 141f, 102f, 148f, 120f)
        cubicTo(165f, 165f, 190f, 240f, 205f, 246f)
        cubicTo(218f, 252f, 228f, 240f, 240f, 190f)
        cubicTo(247f, 150f, 252f, 117f, 262f, 115f)
        cubicTo(275f, 113f, 285f, 150f, 296f, 170f)
        cubicTo(302f, 180f, 308f, 184f, 315f, 183f)
    }

private fun sweepStroke() =
    Path().apply {
        moveTo(55f, 260f)
        cubicTo(85f, 232f, 110f, 210f, 150f, 192f)
        cubicTo(175f, 182f, 195f, 178f, 207f, 192f)
        cubicTo(214f, 200f, 222f, 190f, 232f, 170f)
        cubicTo(238f, 160f, 242f, 150f, 246f, 140f)
    }

private fun trimmed(
    m: PathMeasure,
    p: Float,
): Path {
    val out = Path()
    if (p > 0f) m.getSegment(0f, m.length * p, out, true)
    return out
}

/**
 * Splash screen animasi Auvora (~4,5 detik + 0,6 detik fade-out).
 * Panggil [onFinished] untuk pindah ke layar berikutnya.
 */
@Composable
fun AuvoraSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        time.animateTo(TOTAL_MS, tween(TOTAL_MS.toInt(), easing = LinearEasing))
        onFinished()
    }

    val measurer = rememberTextMeasurer()
    val measure1 = remember { PathMeasure().apply { setPath(mainStroke(), false) } }
    val measure2 = remember { PathMeasure().apply { setPath(sweepStroke(), false) } }

    Canvas(
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - seg(time.value, 4500f, 5100f) }
            .background(BgColor),
    ) {
        val t = time.value
        val s = min(size.width / 360f, size.height / 640f) * CONTENT_SCALE
        val ox = (size.width - 360f * s) / 2f
        val oy = (size.height - 640f * s) / 2f
        val tex = FgColor

        withTransform({
            translate(ox, oy)
            scale(s, s, Offset.Zero)
        }) {
            // Fase 1: titik cahaya
            val dotA = easeOut(seg(t, 0f, 500f)) * .7f * (1f - seg(t, 550f, 900f))
            if (dotA > 0f) drawCircle(tex.copy(alpha = dotA), 2.2f, Offset(180f, 280f))

            // Fase 2-3: gelombang suara
            val half = easeInOut(seg(t, 500f, 1100f)) * 185f
            val ramp = easeInOut(seg(t, 700f, 1400f))
            val decay = 1f - easeInOut(seg(t, 1500f, 2400f))
            val amp = ramp * decay * 46f
            val waveVis = seg(t, 500f, 650f) * (1f - seg(t, 1900f, 2500f))
            if (waveVis > 0f && half > 0f) {
                val wave = Path()
                var x = 180f - half
                var first = true
                while (x <= 180f + half + .1f) {
                    val env = exp(-((x - 180f) / 140f).pow(2))
                    val y =
                        280f + amp * env * (
                            sin(x * .055f - t * .009f) +
                                .45f * sin(x * .13f + t * .006f) +
                                .25f * sin(x * .021f - t * .004f)
                        )
                    if (first) {
                        wave.moveTo(x, y)
                        first = false
                    } else {
                        wave.lineTo(x, y)
                    }
                    x += 3f
                }
                val f = .5f * (1f - easeInOut(seg(t, 1500f, 2300f))) + .08f
                val a = max(.01f, .5f - f)
                val b = min(.99f, .5f + f)
                val brush =
                    Brush.horizontalGradient(
                        colorStops =
                            arrayOf(
                                0f to Color.Transparent,
                                a to tex,
                                b to tex,
                                1f to Color.Transparent,
                            ),
                        startX = 0f,
                        endX = 360f,
                    )
                // glow mikro (garis lebih tebal & samar)
                drawPath(
                    wave,
                    brush,
                    alpha = waveVis * .3f * (1f - seg(t, 1700f, 2200f)),
                    style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(
                    wave,
                    brush,
                    alpha = waveVis,
                    style = Stroke(1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // Fase 3-4: ikon squircle + logo AV
            val sq = easeOut(seg(t, 2500f, 3500f))
            val logoAlpha = seg(t, 1500f, 1900f)
            scale(.95f + .05f * sq, pivot = Offset(180f, 280f)) {
                // bayangan lembut (berlapis)
                if (sq > 0f) {
                    for (i in 1..4) {
                        drawRoundRect(
                            Color.Black.copy(alpha = .09f * sq),
                            topLeft = Offset(80f - i * 4f, 180f + 10f - i * 3f),
                            size = Size(200f + i * 8f, 200f + i * 8f),
                            cornerRadius = CornerRadius(46f + i * 4f),
                        )
                    }
                    drawRoundRect(
                        TileColor.copy(alpha = sq),
                        topLeft = Offset(80f, 180f),
                        size = Size(200f, 200f),
                        cornerRadius = CornerRadius(46f),
                    )
                }
                // logo digambar bertahap
                translate(80f, 180f) {
                    scale(.5556f, pivot = Offset.Zero) {
                        val st = Stroke(9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val p1 = easeInOut(seg(t, 1600f, 2400f))
                        val p2 = easeInOut(seg(t, 1900f, 2600f))
                        if (logoAlpha > 0f) {
                            drawPath(trimmed(measure1, p1), tex, alpha = logoAlpha, style = st)
                            drawPath(trimmed(measure2, p2), tex, alpha = logoAlpha, style = st)
                        }
                    }
                }
            }

            // Fase 5: spinner tipis
            val sp = easeOut(seg(t, 3500f, 3900f))
            if (sp > 0f) {
                rotate(t * .3f, pivot = Offset(180f, 588f)) {
                    drawArc(
                        tex.copy(alpha = sp * .5f),
                        startAngle = 0f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(171f, 579f),
                        size = Size(18f, 18f),
                        style = Stroke(1.4f, cap = StrokeCap.Round),
                    )
                }
            }
        }

        // Teks "Auvora" (digambar di koordinat layar agar ukuran font tetap tajam)
        val tx = easeOut(seg(t, 2600f, 3500f))
        if (tx > 0f) {
            val layout =
                measurer.measure(
                    "Auvora",
                    TextStyle(
                        color = tex.copy(alpha = tx),
                        fontSize = (26f * s).sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (7f * s).sp,
                    ),
                )
            drawText(
                layout,
                topLeft =
                    Offset(
                        ox + 180f * s - layout.size.width / 2f,
                        oy + (410f + 20f * (1f - tx)) * s,
                    ),
            )
        }
    }
}
