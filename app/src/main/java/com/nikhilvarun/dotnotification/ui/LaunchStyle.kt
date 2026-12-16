/*
 * Dot Notification
 * LaunchStyle.kt: Look of the welcome and loading screens.
 *
 * Author:    Nikhil Kumar Varun
 * GitHub:    https://github.com/nvarun1
 * LinkedIn:  https://www.linkedin.com/in/nikhil-kumar-varun/
 * Created:   2026
 *
 * Copyright (c) 2026 Nikhil Kumar Varun. All rights reserved.
 * Made with love in India.
 */

package com.nikhilvarun.dotnotification.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/** Colours of the black launch screens (welcome and loading), matching the splash. */
object Launch {
    val Background = Color(0xFF000000)
    val Text = Color(0xFFEDEDED)
    val Muted = Color(0xFFB5B5B5)
    val Card = Color(0xFF141414)
    val Track = Color(0xFF3A3A3A)
    val Accent = Color(0xFF00E676)
    val OnAccent = Color(0xFF00230F)
}

/** The app's dot, breathing and glowing like a notification LED. [size] is the whole glow area. */
@Composable
fun PulsingDot(size: Dp, color: Color = Launch.Accent, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "pulse")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse),
        label = "p",
    )
    Canvas(modifier.size(size)) {
        val core = this.size.minDimension * 0.30f * (0.9f + 0.12f * p)
        drawCircle(
            Brush.radialGradient(
                listOf(color.copy(alpha = 0.35f + 0.35f * p), Color.Transparent),
                center = center,
                radius = this.size.minDimension / 2,
            ),
        )
        drawCircle(color, radius = core)
    }
}

/** Lights shown when nothing has a colour yet: one of each kind, so the cycle still reads. */
private val FallbackLights = listOf(
    Color(0xFFFF8C1A), Color(0xFFFF4D4D), Color(0xFFFF2DA0), Color(0xFF7B7BFF), Color(0xFF2BE37A),
)

/**
 * The loading dot: it breathes like the real light and changes to the next app's colour at its
 * dimmest point. At each change a ring in the new colour ripples out, like a notification arriving.
 * [size] is the whole area the rings spread over; the glow itself is about a quarter of it.
 */
@Composable
fun PingDot(colors: List<Color>, size: Dp, modifier: Modifier = Modifier, onLight: Boolean = false) {
    // On a light background faint colour disappears, so keep the dot and rings stronger there.
    val ringBoost = if (onLight) 1.6f else 1f
    val coreFloor = if (onLight) 0.5f else 0.25f
    val lights = colors.ifEmpty { FallbackLights }
    // Seconds since this dot appeared, updated every frame.
    val time by produceState(0f) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { value = (it - start) / 1_000_000_000f }
    }
    Canvas(modifier.size(size)) {
        val period = 2.2f // one breath per colour, as on the real light
        val tau = (Math.PI * 2).toFloat()
        val step = (time / period).toInt()
        val color = lights[step % lights.size]
        val phase = time - step * period // 0 at the dim point, where the colour changes
        val p = (1f - kotlin.math.cos(tau * phase / period)) / 2f
        val half = this.size.minDimension / 2

        // Two rings ripple out from the dot each time the colour changes.
        listOf(0f to 1f, 0.28f to 0.45f).forEach { (delay, strength) ->
            val k = (phase - delay) / 1.7f
            if (k > 0f && k < 1f) {
                val eased = 1f - (1f - k) * (1f - k) * (1f - k)
                drawCircle(
                    color.copy(alpha = ((1f - k) * 0.75f * strength * ringBoost).coerceAtMost(1f)),
                    radius = half * (0.15f + 0.83f * eased),
                    center = center,
                    style = Stroke(width = (if (strength == 1f) 2.5f else 1.5f) * ringBoost.coerceAtMost(1.3f) * density),
                )
            }
        }

        val glow = half * 0.55f
        drawCircle(
            Brush.radialGradient(
                listOf(color.copy(alpha = 0.3f + 0.4f * p), Color.Transparent),
                center = center,
                radius = glow,
            ),
            radius = glow,
        )
        drawCircle(color.copy(alpha = coreFloor + (1f - coreFloor) * p), radius = glow * 0.3f * (0.9f + 0.12f * p))
    }
}
