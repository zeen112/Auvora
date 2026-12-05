package com.auvora.shared.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.auvora.shared.ui.navigation.rememberNavigationMotion

// Auvora streak flame: a small living flame, drawn as three layered
// teardrop paths (outer, mid, pale core) whose height, sway and inner
// flicker drift on separate slow cycles, like a real flame. The flame is
// fire orange (spek definitif) — the hottest heart is pale amber, never
// the cream logo colour.
//
// Performance: the animation is local to this Canvas only. The animated
// values are read as State<Float>.value inside the draw scope, so each
// frame invalidates the drawing, never recomposition of the streak card
// or the screen around it. Paths are reused and reset each frame instead
// of allocated. When motion is disabled (reduced motion) or [animate] is
// false, a single static flame is drawn.

/** Outer layer of the Auvora flame: deep fire orange. */
val AuvoraFlameOuter = Color(0xFFE65100)

/** Middle layer of the Auvora flame: bright fire orange. */
val AuvoraFlameMid = Color(0xFFFF6D00)

/** Core of the Auvora flame: pale amber, the hottest part. */
val AuvoraFlameCore = Color(0xFFFFD54F)

private fun Path.flame(
    width: Float,
    height: Float,
    centerX: Float,
    baseY: Float,
    halfWidth: Float,
    tipX: Float,
    tipY: Float,
    sway: Float,
) {
    reset()
    val wobble = sway * 0.05f * width
    moveTo(centerX - halfWidth, baseY)
    cubicTo(
        centerX - halfWidth * 1.15f,
        baseY - height * 0.32f,
        centerX - halfWidth * 0.55f + wobble,
        baseY - height * 0.62f,
        tipX,
        tipY,
    )
    cubicTo(
        centerX + halfWidth * 0.65f + wobble,
        baseY - height * 0.58f,
        centerX + halfWidth * 1.18f,
        baseY - height * 0.30f,
        centerX + halfWidth,
        baseY,
    )
    cubicTo(
        centerX + halfWidth * 0.45f,
        baseY + height * 0.05f,
        centerX - halfWidth * 0.45f,
        baseY + height * 0.05f,
        centerX - halfWidth,
        baseY,
    )
    close()
}

/**
 * A living Auvora flame for the streak card. Subagen A owns the card
 * design and placement; this is only the motion: three flame layers that
 * breathe, sway and flicker on independent cycles.
 *
 * Size comes from [modifier] (for example `Modifier.size(24.dp)`).
 */
@Composable
fun AuvoraFlame(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    outerColor: Color = AuvoraFlameOuter,
    midColor: Color = AuvoraFlameMid,
    coreColor: Color = AuvoraFlameCore,
) {
    val motionEnabled = rememberNavigationMotion().enabled
    val transition = rememberInfiniteTransition(label = "auvoraFlame")
    // Height breathing: slow inhale-exhale of the whole flame.
    val flicker =
        transition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "flameFlicker",
        )
    // Sideways sway of the tip, on its own slower cycle.
    val sway =
        transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1050, easing = LinearEasing), RepeatMode.Reverse),
            label = "flameSway",
        )
    // The inner flame flickers faster and out of phase with the outer one.
    val innerPulse =
        transition.animateFloat(
            initialValue = 0.9f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(480, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "flameInner",
        )
    // The pale amber core glows brighter and dimmer, like a heartbeat.
    val coreGlow =
        transition.animateFloat(
            initialValue = 0.75f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "flameCore",
        )
    val outerPath = remember { Path() }
    val midPath = remember { Path() }
    val corePath = remember { Path() }
    Canvas(modifier) {
        // State is read only here, inside the draw scope: frames redraw
        // this Canvas and nothing else.
        val active = animate && motionEnabled
        val breath = if (active) flicker.value else 1f
        val drift = if (active) sway.value else 0f
        val inner = if (active) innerPulse.value else 1f
        val glow = if (active) coreGlow.value else 1f
        val width = size.width
        val height = size.height
        val centerX = width * 0.5f
        val baseY = height * 0.94f
        outerPath.flame(
            width = width,
            height = height * breath,
            centerX = centerX,
            baseY = baseY,
            halfWidth = width * 0.30f,
            tipX = centerX + drift * width * 0.10f,
            tipY = height * 0.02f + (1f - breath) * height * 0.10f,
            sway = drift,
        )
        drawPath(outerPath, outerColor)
        midPath.flame(
            width = width,
            height = height * 0.62f * inner,
            centerX = centerX,
            baseY = baseY,
            halfWidth = width * 0.19f,
            tipX = centerX + drift * width * 0.06f,
            tipY = height * 0.30f + (1f - inner) * height * 0.08f,
            sway = drift * 0.6f,
        )
        drawPath(midPath, midColor)
        corePath.flame(
            width = width,
            height = height * 0.36f * inner,
            centerX = centerX,
            baseY = baseY,
            halfWidth = width * 0.10f,
            tipX = centerX + drift * width * 0.03f,
            tipY = height * 0.56f + (1f - inner) * height * 0.05f,
            sway = drift * 0.3f,
        )
        drawPath(corePath, coreColor.copy(alpha = glow))
    }
}
