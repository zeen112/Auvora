package com.auvora.shared.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.auvora.shared.ui.navigation.rememberNavigationMotion
import com.auvora.shared.ui.theme.AuvoraCream
import com.auvora.shared.ui.theme.AuvoraDesign
import com.auvora.shared.ui.theme.AuvoraGlass
import com.auvora.shared.ui.theme.AuvoraShapes
import com.auvora.shared.ui.theme.rememberAuvoraGlassColors

// Auvora splash mark: the cream wave "A" on its black liquid tile.
//
// The mark is the app icon's identity, drawn as vector paths instead of a
// bitmap: two flowing legs joined by a wavy crossbar — the same geometry as
// the launcher glyph in androidApp's ic_launcher_foreground.xml (108dp
// space, central safe zone).
// On appearance the strokes draw themselves once (a one-shot 900ms
// entrance), then the tile breathes slowly. Both animations are local to
// this composable — graphicsLayer scale plus one small Canvas redraw —
// never a recomposition of the screen around it. With reduced motion the
// mark is drawn complete and still.

/** The wave "A" as three stroked paths in a 108dp box, scaled to [scale]. */
private fun waveMarkPaths(scale: Float): List<Path> {
    val p = { x: Float, y: Float -> x * scale to y * scale }
    val leftLeg =
        Path().apply {
            val (x0, y0) = p(26f, 84f)
            moveTo(x0, y0)
            val (x1, y1) = p(34f, 64f)
            val (x2, y2) = p(44f, 44f)
            val (x3, y3) = p(54f, 24f)
            cubicTo(x1, y1, x2, y2, x3, y3)
        }
    val rightLeg =
        Path().apply {
            val (x0, y0) = p(54f, 24f)
            moveTo(x0, y0)
            val (x1, y1) = p(64f, 44f)
            val (x2, y2) = p(74f, 64f)
            val (x3, y3) = p(82f, 84f)
            cubicTo(x1, y1, x2, y2, x3, y3)
        }
    val crossbar =
        Path().apply {
            val (x0, y0) = p(38f, 64f)
            moveTo(x0, y0)
            val (x1, y1) = p(44f, 58f)
            val (x2, y2) = p(48f, 70f)
            val (x3, y3) = p(54f, 64f)
            cubicTo(x1, y1, x2, y2, x3, y3)
            val (x4, y4) = p(60f, 58f)
            val (x5, y5) = p(64f, 70f)
            val (x6, y6) = p(70f, 64f)
            cubicTo(x4, y4, x5, y5, x6, y6)
        }
    return listOf(leftLeg, rightLeg, crossbar)
}

@Composable
fun AuvoraSplashMark(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val motionEnabled = rememberNavigationMotion().enabled
    val glass = rememberAuvoraGlassColors()
    val drawProgress = remember { Animatable(if (animate && motionEnabled) 0f else 1f) }
    val transition =
        if (animate && motionEnabled) {
            rememberInfiniteTransition(label = "splashBreathe")
        } else {
            null
        }
    val breath: State<Float>? =
        transition?.animateFloat(
            initialValue = 1f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(tween(2_400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "splashBreath",
        )
    LaunchedEffect(animate, motionEnabled) {
        if (animate && motionEnabled) {
            drawProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        } else {
            drawProgress.snapTo(1f)
        }
    }
    Box(
        modifier
            .size(96.dp)
            .graphicsLayer {
                val scale = breath?.value ?: 1f
                scaleX = scale
                scaleY = scale
            }.background(AuvoraDesign.Ink, AuvoraShapes.hero)
            .border(AuvoraGlass.border(glass), AuvoraShapes.hero)
            .clip(AuvoraShapes.hero),
        contentAlignment = Alignment.Center,
    ) {
        // Kilau specular di tepi atas tile — cahaya di permukaan cairan.
        Box(
            Modifier
                .matchParentSize()
                .background(AuvoraGlass.specularBrush(glass), AuvoraShapes.hero),
        )
        Canvas(Modifier.size(64.dp)) {
            // Progress dibaca hanya di draw scope: tiap frame menggambar
            // ulang Canvas kecil ini, bukan recomposition di sekitarnya.
            val progress = drawProgress.value
            val scale = size.minDimension / 108f
            val strokeWidth = 9f * scale
            val style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val measure = PathMeasure()
            val segment = Path()
            waveMarkPaths(scale).forEach { path ->
                measure.setPath(path, false)
                segment.reset()
                measure.getSegment(0f, measure.length * progress, segment, true)
                drawPath(segment, AuvoraCream, style = style)
            }
        }
    }
}
