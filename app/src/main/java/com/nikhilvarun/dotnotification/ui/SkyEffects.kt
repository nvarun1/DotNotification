/*
 * Dot Notification
 * SkyEffects.kt: Animated sky effects: rain, snow, stars, festival skies and more.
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

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import com.nikhilvarun.dotnotification.data.Sky
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

/** One falling or drifting thing: where it starts (0..1 of the screen), its speed, size and phase. */
private class Bit(val x: Float, val y: Float, val speed: Float, val size: Float, val phase: Float)

private fun bits(n: Int, seed: Int) = Random(seed).let { r ->
    List(n) { Bit(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 0.8f, r.nextFloat(), r.nextFloat() * 6.28f) }
}

/**
 * A quiet weather or season effect behind the app's content, tinted for the theme.
 * It only runs while the screen is showing; with system animations off it stays still.
 */
@Composable
fun SkyEffects(sky: Sky, dark: Boolean, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val still = remember {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val time by produceState(0f, still) {
        if (still) { value = 3.3f; return@produceState }
        val start = withFrameNanos { it }
        while (true) withFrameNanos { value = (it - start) / 1_000_000_000f }
    }
    val drops = remember { bits(90, 1) }
    val flakes = remember { bits(60, 2) }
    val petals = remember { bits(26, 3) }
    val stars = remember { bits(70, 4) }
    val lanterns = remember { bits(9, 5) }
    val blobs = remember { bits(6, 6) }

    Canvas(modifier.fillMaxSize()) {
        when (sky) {
            Sky.Sunny -> sun(time, dark)
            Sky.Cloudy -> clouds(time, dark, heavy = false)
            Sky.Fog -> fog(time, dark)
            Sky.Rain -> { clouds(time, dark, heavy = true); rain(time, drops, dark) }
            Sky.Thunder -> { clouds(time, dark, heavy = true); rain(time, drops, dark); lightning(time, dark) }
            Sky.Snow -> snow(time, flakes, dark)
            Sky.Spring -> { sun(time, dark, soft = true); falling(time, petals, BLOSSOM, 1.6f, dark) }
            Sky.Autumn -> falling(time, petals, LEAVES, 2.2f, dark)
            Sky.Night -> { night(time, stars, dark); shootingStars(time, dark, period = 11f, streams = 1) }
            Sky.Aurora -> { night(time, stars, dark, faint = true); aurora(time, dark) }
            Sky.Monsoon -> monsoon(time, drops, dark)
            Sky.Meteors -> { night(time, stars, dark); shootingStars(time, dark, period = 2.8f, streams = 2) }
            Sky.Diwali -> diwali(time, lanterns, dark)
            Sky.Holi -> holi(time, blobs, dark)
            Sky.Navratri -> { mandalas(time, dark); falling(time, petals, MARIGOLD, 1.3f, dark) }
            Sky.Eid -> { night(time, stars, dark); crescent(dark); hangingLanterns(time, dark) }
            Sky.Christmas -> { snow(time, flakes, dark); fairyLights(time, dark) }
        }
    }
}

/** A warm glow in the top corner with slowly turning rays. */
private fun DrawScope.sun(t: Float, dark: Boolean, soft: Boolean = false) {
    val c = Offset(size.width * 0.88f, size.height * 0.06f)
    val warm = Color(0xFFFFB347)
    val strength = (if (dark) 0.22f else 0.32f) * (if (soft) 0.6f else 1f)
    drawCircle(Brush.radialGradient(listOf(warm.copy(alpha = strength), Color.Transparent), c, size.width * 0.75f), size.width * 0.75f, c)
    rotate(t * 3f, c) {
        repeat(12) { i ->
            val a = i * (2 * PI / 12).toFloat()
            val len = size.width * (0.55f + 0.1f * sin(t * 0.8f + i))
            drawLine(
                warm.copy(alpha = strength * 0.35f),
                c, c + Offset(cos(a) * len, sin(a) * len),
                strokeWidth = size.width * 0.04f, cap = StrokeCap.Round,
            )
        }
    }
}

/** Soft cloud banks drifting across the top. */
private fun DrawScope.clouds(t: Float, dark: Boolean, heavy: Boolean) {
    val tone = if (dark) Color(0xFF9AA7B8) else Color(0xFF7E8A99)
    val alpha = (if (dark) 0.10f else 0.12f) * (if (heavy) 1.5f else 1f)
    repeat(4) { i ->
        val w = size.width
        val x = ((i * 0.33f + t * (0.010f + i * 0.004f)) % 1.4f - 0.2f) * w
        val y = size.height * (0.04f + i * 0.07f)
        listOf(-0.12f to 0.10f, 0f to 0.14f, 0.13f to 0.11f).forEach { (dx, r) ->
            val centre = Offset(x + dx * w, y)
            drawCircle(Brush.radialGradient(listOf(tone.copy(alpha = alpha), Color.Transparent), centre, r * w * 1.6f), r * w * 1.6f, centre)
        }
    }
}

private fun DrawScope.fog(t: Float, dark: Boolean) {
    val tone = if (dark) Color(0xFFB8C2CC) else Color(0xFF8C97A3)
    repeat(5) { i ->
        val y = size.height * (0.12f + i * 0.2f)
        val shift = sin(t * 0.15f + i) * size.width * 0.15f
        drawRect(
            Brush.horizontalGradient(
                listOf(Color.Transparent, tone.copy(alpha = if (dark) 0.10f else 0.13f), Color.Transparent),
                startX = shift - size.width * 0.2f, endX = shift + size.width * 1.2f,
            ),
            topLeft = Offset(0f, y), size = Size(size.width, size.height * 0.09f),
        )
    }
}

/** Slanted streaks falling fast. */
private fun DrawScope.rain(t: Float, drops: List<Bit>, dark: Boolean) {
    val tone = if (dark) Color(0xFFA9C7FF) else Color(0xFF3D6FB6)
    val len = size.height * 0.035f
    drops.forEach { d ->
        val y = ((d.y + t * 0.9f * d.speed) % 1.1f - 0.05f) * size.height
        val x = (d.x * 1.2f - 0.1f) * size.width + y * 0.12f
        drawLine(
            tone.copy(alpha = (if (dark) 0.22f else 0.26f) * (0.5f + d.size)),
            Offset(x, y), Offset(x - len * 0.12f, y - len * (0.7f + d.size * 0.6f)),
            strokeWidth = (0.8f + d.size * 0.8f) * density, cap = StrokeCap.Round,
        )
    }
}

/** Every few seconds: a bright double flash and a forked bolt. */
private fun DrawScope.lightning(t: Float, dark: Boolean) {
    val cycle = 7f
    val n = floor(t / cycle).toInt()
    val local = t - n * cycle
    val flash = when {
        local < 0.12f -> 1f - local / 0.12f
        local in 0.22f..0.5f -> 1f - (local - 0.22f) / 0.28f
        else -> 0f
    }
    if (flash <= 0f) return
    drawRect(Color.White.copy(alpha = (if (dark) 0.16f else 0.30f) * flash))
    val r = Random(n)
    var x = size.width * (0.2f + r.nextFloat() * 0.6f)
    var y = 0f
    val bolt = Path().apply { moveTo(x, y) }
    while (y < size.height * 0.45f) {
        x += (r.nextFloat() - 0.5f) * size.width * 0.12f
        y += size.height * (0.03f + r.nextFloat() * 0.04f)
        bolt.lineTo(x, y)
    }
    val boltColour = if (dark) Color(0xFFEFF3FF) else Color(0xFF5B6CFF)
    drawPath(bolt, boltColour.copy(alpha = 0.35f * flash), style = Stroke(width = 6f * density, cap = StrokeCap.Round))
    drawPath(bolt, boltColour.copy(alpha = 0.9f * flash), style = Stroke(width = 1.8f * density, cap = StrokeCap.Round))
}

/** Flakes drifting down and swaying. */
private fun DrawScope.snow(t: Float, flakes: List<Bit>, dark: Boolean) {
    val tone = if (dark) Color.White else Color(0xFF8FA6C4)
    flakes.forEach { f ->
        val y = ((f.y + t * 0.045f * f.speed) % 1.05f - 0.02f) * size.height
        val x = f.x * size.width + sin(t * 0.8f * f.speed + f.phase) * size.width * 0.03f
        drawCircle(tone.copy(alpha = (if (dark) 0.45f else 0.55f) * (0.5f + f.size * 0.5f)), (1.5f + f.size * 2.5f) * density, Offset(x, y))
    }
}

private val BLOSSOM = listOf(Color(0xFFFFB7C9), Color(0xFFFF8FB1), Color(0xFFFFD1DC))
private val LEAVES = listOf(Color(0xFFE07B39), Color(0xFFC1440E), Color(0xFFE9B44C))
private val MARIGOLD = listOf(Color(0xFFFF9F1C), Color(0xFFFFC22E), Color(0xFFE8590C))

/** Petals or leaves in [tones], [ratio] times as long as they are wide, tumbling as they fall. */
private fun DrawScope.falling(t: Float, items: List<Bit>, tones: List<Color>, ratio: Float, dark: Boolean) {
    val alpha = if (dark) 0.45f else 0.6f
    items.forEachIndexed { i, p ->
        val y = ((p.y + t * 0.035f * p.speed) % 1.08f - 0.04f) * size.height
        val x = p.x * size.width + sin(t * 0.7f + p.phase) * size.width * 0.06f
        val w = (7f + p.size * 7f) * density
        rotate(t * 40f * p.speed + p.phase * 57f, Offset(x, y)) {
            drawOval(tones[i % tones.size].copy(alpha = alpha), Offset(x - w / 2, y - w / (2 * ratio)), Size(w, w / ratio))
        }
    }
}

/** Twinkling stars in the top part of the screen. */
private fun DrawScope.night(t: Float, stars: List<Bit>, dark: Boolean, faint: Boolean = false) {
    val tone = if (dark) Color(0xFFFFF6D8) else Color(0xFF6A6FA8)
    val dim = if (faint) 0.6f else 1f
    stars.forEach { s ->
        val twinkle = 0.4f + 0.6f * ((sin(t * (1f + s.speed) + s.phase) + 1f) / 2f)
        drawCircle(tone.copy(alpha = (if (dark) 0.55f else 0.4f) * twinkle * dim), (0.7f + s.size * 1.3f) * density, Offset(s.x * size.width, s.y * size.height * 0.55f))
    }
}

/**
 * Shooting stars: every [period] seconds a streak crosses the upper sky, down and to the left,
 * fading in and out. [streams] overlapping cycles give more of them.
 */
private fun DrawScope.shootingStars(t: Float, dark: Boolean, period: Float, streams: Int) {
    val tone = if (dark) Color(0xFFFFF8E6) else Color(0xFF4C5196)
    val life = 0.32f
    repeat(streams) { k ->
        val tt = t + k * period * 0.47f
        val n = floor(tt / period).toInt()
        val p = tt / period - n
        if (p > life) return@repeat
        val r = Random(n * 31 + k * 977 + 7)
        val start = Offset((0.3f + r.nextFloat() * 0.75f) * size.width, r.nextFloat() * size.height * 0.3f)
        val angle = (0.15f + r.nextFloat() * 0.2f) * PI.toFloat() // below the horizontal, heading left
        val dir = Offset(-cos(angle), sin(angle))
        val travel = size.width * (0.4f + r.nextFloat() * 0.3f)
        val q = p / life
        val alpha = sin(q * PI.toFloat()) * (if (dark) 0.9f else 0.7f)
        val head = start + dir * (travel * q)
        val tail = head - dir * (travel * 0.38f * (0.4f + 0.6f * q))
        drawLine(
            Brush.linearGradient(listOf(Color.Transparent, tone.copy(alpha = alpha)), start = tail, end = head),
            tail, head, strokeWidth = 2f * density, cap = StrokeCap.Round,
        )
        drawCircle(Brush.radialGradient(listOf(tone.copy(alpha = alpha * 0.5f), Color.Transparent), head, 8f * density), 8f * density, head)
        drawCircle(tone.copy(alpha = alpha), 1.6f * density, head)
    }
}

/**
 * The northern lights: three soft curtains of green, teal and violet that wave and shimmer
 * slowly across the top of the sky.
 */
private fun DrawScope.aurora(t: Float, dark: Boolean) {
    val bands = if (dark) {
        listOf(Color(0xFF3DFFB0) to 0.06f, Color(0xFF2BD9FF) to 0.13f, Color(0xFFB36BFF) to 0.02f)
    } else {
        listOf(Color(0xFF0CA678) to 0.06f, Color(0xFF1C7ED6) to 0.13f, Color(0xFF7048E8) to 0.02f)
    }
    val strength = if (dark) 0.32f else 0.2f
    val step = 6f * density
    bands.forEachIndexed { b, (tone, baseY) ->
        val ph = b * 2.1f
        var x = 0f
        while (x <= size.width) {
            val u = x / size.width
            val top = size.height * (baseY + sin(u * 5f + t * 0.22f + ph) * 0.035f + sin(u * 11f - t * 0.37f + ph * 2f) * 0.014f)
            val h = size.height * (0.15f + 0.07f * sin(u * 7f + t * 0.3f + ph))
            val shimmer = 0.5f + 0.5f * sin(u * 21f + t * 1.1f + ph)
            // Fade towards the sides so the curtain doesn't end abruptly.
            val edge = (sin(u * PI.toFloat()) * 1.4f).coerceAtMost(1f)
            val a = strength * (0.45f + 0.55f * shimmer) * edge * (if (b == 2) 0.7f else 1f)
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.Transparent, tone.copy(alpha = a), tone.copy(alpha = a * 0.3f), Color.Transparent),
                    startY = top, endY = top + h,
                ),
                topLeft = Offset(x, top), size = Size(step + 1f, h),
            )
            x += step
        }
    }
}

/**
 * Monsoon: dark heavy clouds, sheets of rain driven by gusts of wind, and ripples where it
 * lands along the bottom.
 */
private fun DrawScope.monsoon(t: Float, drops: List<Bit>, dark: Boolean) {
    val cloud = if (dark) Color(0xFF55606E) else Color(0xFF4A5563)
    drawRect(Brush.verticalGradient(listOf(cloud.copy(alpha = if (dark) 0.22f else 0.16f), Color.Transparent), endY = size.height * 0.4f))
    clouds(t, dark, heavy = true)
    val tone = if (dark) Color(0xFFB4CCF0) else Color(0xFF2F5C9A)
    val gust = 0.22f + 0.12f * sin(t * 0.33f) + 0.05f * sin(t * 1.7f)
    val len = size.height * 0.05f
    // Two passes of the drops, offset, for heavier rain.
    repeat(2) { pass ->
        drops.forEach { d ->
            val speed = 1.35f * d.speed * (1f + pass * 0.15f)
            val y = ((d.y + pass * 0.5f + t * speed) % 1.1f - 0.05f) * size.height
            val x = ((d.x + pass * 0.37f) % 1f * 1.4f - 0.3f) * size.width + y * gust
            drawLine(
                tone.copy(alpha = (if (dark) 0.26f else 0.28f) * (0.5f + d.size)),
                Offset(x, y), Offset(x - len * gust, y - len * (0.8f + d.size * 0.5f)),
                strokeWidth = (0.9f + d.size) * density, cap = StrokeCap.Round,
            )
        }
    }
    // Ripples along the bottom.
    drops.take(16).forEach { d ->
        val p = (t * 0.9f * d.speed + d.phase) % 1f
        val c = Offset(d.x * size.width, size.height * (0.86f + d.y * 0.13f))
        val r = (4f + p * 22f) * density
        drawOval(
            tone.copy(alpha = (1f - p) * (if (dark) 0.3f else 0.32f)),
            topLeft = Offset(c.x - r, c.y - r * 0.35f), size = Size(r * 2f, r * 0.7f),
            style = Stroke(1.2f * density),
        )
    }
}

// ---------------------------------------------------------------- Festivals

/** Diwali: a warm glow from below, sky lanterns rising, and fireworks bursting now and then. */
private fun DrawScope.diwali(t: Float, lanterns: List<Bit>, dark: Boolean) {
    val warm = Color(0xFFFF9A3C)
    val base = Offset(size.width / 2f, size.height * 1.05f)
    val reach = size.height * 0.6f
    drawCircle(Brush.radialGradient(listOf(warm.copy(alpha = if (dark) 0.20f else 0.22f), Color.Transparent), base, reach), reach, base)
    lanterns.forEach { l ->
        val y = (1.1f - (l.y + t * 0.018f * l.speed) % 1.25f) * size.height
        val x = l.x * size.width + sin(t * 0.4f + l.phase) * size.width * 0.02f
        val w = (8f + l.size * 8f) * density
        val h = w * 1.3f
        val flicker = 0.82f + 0.18f * sin(t * 7f + l.phase * 3f)
        val c = Offset(x, y)
        drawCircle(Brush.radialGradient(listOf(warm.copy(alpha = 0.35f * flicker), Color.Transparent), c, w * 2.4f), w * 2.4f, c)
        drawRoundRect(
            Color(0xFFFFB25A).copy(alpha = (if (dark) 0.75f else 0.85f) * flicker),
            Offset(x - w / 2, y - h / 2), Size(w, h), androidx.compose.ui.geometry.CornerRadius(w * 0.4f),
        )
        drawCircle(Color(0xFFFFF1C1).copy(alpha = 0.9f * flicker), w * 0.17f, Offset(x, y + h * 0.28f))
    }
    fireworks(t, listOf(Color(0xFFFFD54F), Color(0xFFFF5C8A), Color(0xFF5CFF9D), Color(0xFF6FB6FF), Color(0xFFFFA24C)), dark)
}

/** Two staggered bursts: sparks fly out, fall a little and fade, with a brief flash. */
private fun DrawScope.fireworks(t: Float, tones: List<Color>, dark: Boolean) {
    val cycle = 3.4f
    val life = 1.9f
    repeat(2) { j ->
        val tt = t + j * cycle / 2f
        val n = floor(tt / cycle).toInt()
        val local = tt - n * cycle
        if (local > life) return@repeat
        val r = Random(n * 31 + j * 7)
        val c = Offset(size.width * (0.15f + r.nextFloat() * 0.7f), size.height * (0.08f + r.nextFloat() * 0.3f))
        val tone = tones[r.nextInt(tones.size)]
        val p = local / life
        val spread = (45f + r.nextFloat() * 30f) * density * (1f - (1f - p) * (1f - p))
        val fade = (1f - p) * (1f - p)
        if (p < 0.12f) {
            val flash = 1f - p / 0.12f
            drawCircle(Brush.radialGradient(listOf(tone.copy(alpha = 0.5f * flash), Color.Transparent), c, 26f * density), 26f * density, c)
        }
        val sparks = 26
        repeat(sparks) { i ->
            val a = i * (2 * PI / sparks).toFloat() + r.nextFloat() * 0.12f
            val dir = Offset(cos(a), sin(a))
            val drop = Offset(0f, p * p * 22f * density)
            val head = c + dir * spread + drop
            val tail = c + dir * (spread * 0.78f) + drop * 0.8f
            val alpha = (if (dark) 0.85f else 0.75f) * fade
            drawLine(tone.copy(alpha = alpha * 0.45f), tail, head, strokeWidth = 1.4f * density, cap = StrokeCap.Round)
            drawCircle(tone.copy(alpha = alpha), 1.7f * density, head)
        }
    }
}

private val GULAL = listOf(
    Color(0xFFFF3EA5), Color(0xFFFFD23F), Color(0xFF3BD16F), Color(0xFF3FA9FF), Color(0xFFA45CFF), Color(0xFFFF7A3D),
)

/** Holi: clouds of coloured powder drifting and breathing, and splashes of colour bursting out. */
private fun DrawScope.holi(t: Float, blobs: List<Bit>, dark: Boolean) {
    blobs.forEachIndexed { i, b ->
        val c = Offset(
            (b.x + sin(t * 0.06f * b.speed + b.phase) * 0.15f) * size.width,
            (b.y * 0.95f + cos(t * 0.05f * b.speed + b.phase) * 0.06f) * size.height,
        )
        val r = size.width * (0.35f + 0.25f * b.size) * (1f + 0.08f * sin(t * 0.5f + b.phase))
        val tone = GULAL[i % GULAL.size]
        drawCircle(Brush.radialGradient(listOf(tone.copy(alpha = if (dark) 0.2f else 0.22f), Color.Transparent), c, r), r, c)
    }
    val cycle = 2.6f
    val life = 2.2f
    repeat(2) { j ->
        val tt = t + j * cycle / 2f
        val n = floor(tt / cycle).toInt()
        val local = tt - n * cycle
        if (local > life) return@repeat
        val r = Random(n * 17 + j * 5 + 3)
        val c = Offset(size.width * (0.1f + r.nextFloat() * 0.8f), size.height * (0.1f + r.nextFloat() * 0.75f))
        val p = local / life
        val ease = 1f - (1f - p) * (1f - p) * (1f - p)
        val fade = 1f - p
        repeat(34) {
            val a = r.nextFloat() * 2 * PI.toFloat()
            val dist = (20f + r.nextFloat() * 60f) * density * ease
            val dot = (2f + r.nextFloat() * 3.5f) * density
            val tone = GULAL[r.nextInt(GULAL.size)]
            drawCircle(tone.copy(alpha = (if (dark) 0.6f else 0.7f) * fade), dot, c + Offset(cos(a), sin(a)) * dist)
        }
    }
}

/** Navratri: rangoli-like mandalas slowly turning in two corners. */
private fun DrawScope.mandalas(t: Float, dark: Boolean) {
    val alpha = if (dark) 0.13f else 0.17f
    mandala(Offset(size.width * 0.9f, size.height * 0.06f), size.width * 0.26f, t, alpha)
    mandala(Offset(size.width * 0.06f, size.height * 0.94f), size.width * 0.2f, -t, alpha)
}

private fun DrawScope.mandala(c: Offset, r: Float, t: Float, alpha: Float) {
    val rings = listOf(
        Triple(16, 1.0f, Color(0xFFFF8A00)),
        Triple(12, 0.72f, Color(0xFFE0218A)),
        Triple(8, 0.46f, Color(0xFFFFC22E)),
    )
    rings.forEachIndexed { i, (petals, k, tone) ->
        val spin = t * (if (i % 2 == 0) 4f else -6f)
        val len = r * k * 0.34f
        val wid = len * 0.34f
        repeat(petals) { p ->
            rotate(spin + p * 360f / petals, c) {
                drawOval(tone.copy(alpha = alpha), Offset(c.x - wid / 2, c.y - r * k), Size(wid, len))
            }
        }
    }
    drawCircle(Color(0xFFFFC22E).copy(alpha = alpha * 1.4f), r * 0.12f, c)
    drawCircle(Color(0xFFE0218A).copy(alpha = alpha), r * 0.2f, c, style = Stroke(1.5f * density))
}

private fun eidGold(dark: Boolean) = if (dark) Color(0xFFF4D58A) else Color(0xFFD69A1E)

/** Eid: a glowing crescent moon with a star. */
private fun DrawScope.crescent(dark: Boolean) {
    val gold = eidGold(dark)
    val c = Offset(size.width * 0.8f, size.height * 0.1f)
    val r = size.width * 0.085f
    drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.28f), Color.Transparent), c, r * 3f), r * 3f, c)
    val moon = Path().apply {
        op(
            Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) },
            Path().apply { addOval(androidx.compose.ui.geometry.Rect(c + Offset(r * 0.42f, -r * 0.18f), r * 0.84f)) },
            androidx.compose.ui.graphics.PathOperation.Difference,
        )
    }
    drawPath(moon, gold.copy(alpha = if (dark) 0.9f else 0.8f))
    star(c + Offset(r * 0.55f, -r * 0.05f), r * 0.32f, gold.copy(alpha = if (dark) 0.9f else 0.8f))
}

private fun DrawScope.star(c: Offset, r: Float, color: Color) {
    val path = Path()
    repeat(10) { i ->
        val a = (-PI / 2 + i * PI / 5).toFloat()
        val rr = if (i % 2 == 0) r else r * 0.42f
        val p = c + Offset(cos(a) * rr, sin(a) * rr)
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, color)
}

/** Eid: lanterns hanging from the top on strings, swaying gently, each with a warm light inside. */
private fun DrawScope.hangingLanterns(t: Float, dark: Boolean) {
    val gold = eidGold(dark)
    listOf(0.16f to 0.10f, 0.36f to 0.16f, 0.56f to 0.07f).forEachIndexed { i, (fx, drop) ->
        val top = Offset(size.width * fx, 0f)
        val len = size.height * drop
        rotate(sin(t * 1.1f + i * 1.7f) * 5f, top) {
            drawLine(gold.copy(alpha = 0.45f), top, top + Offset(0f, len), strokeWidth = 1f * density)
            val w = 15f * density
            val h = 22f * density
            val c = top + Offset(0f, len + h / 2 + 4 * density)
            val flicker = 0.85f + 0.15f * sin(t * 6f + i * 2f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB347).copy(alpha = 0.35f * flicker), Color.Transparent), c, w * 2.2f), w * 2.2f, c)
            // The cap, the glass body and the tip.
            val cap = Path().apply {
                moveTo(c.x, c.y - h / 2 - 5 * density)
                lineTo(c.x + w * 0.55f, c.y - h / 2)
                lineTo(c.x - w * 0.55f, c.y - h / 2)
                close()
            }
            drawPath(cap, gold.copy(alpha = 0.8f))
            drawRoundRect(
                Color(0xFFFFD27A).copy(alpha = 0.55f * flicker), Offset(c.x - w / 2, c.y - h / 2), Size(w, h),
                androidx.compose.ui.geometry.CornerRadius(w * 0.3f),
            )
            drawRoundRect(
                gold.copy(alpha = 0.85f), Offset(c.x - w / 2, c.y - h / 2), Size(w, h),
                androidx.compose.ui.geometry.CornerRadius(w * 0.3f), style = Stroke(1.4f * density),
            )
            drawLine(gold.copy(alpha = 0.6f), Offset(c.x, c.y - h / 2), Offset(c.x, c.y + h / 2), strokeWidth = 1f * density)
            drawCircle(Color(0xFFFFF1C1).copy(alpha = 0.9f * flicker), w * 0.16f, c)
            drawCircle(gold.copy(alpha = 0.8f), 2f * density, Offset(c.x, c.y + h / 2 + 3 * density))
        }
    }
}

/** Christmas: strings of fairy lights drooping across the top, twinkling in turn. */
private fun DrawScope.fairyLights(t: Float, dark: Boolean) {
    val tones = listOf(Color(0xFFFF4D4D), Color(0xFF3DDC84), Color(0xFFFFD54F), Color(0xFF4DA3FF))
    val wire = if (dark) Color(0xFF6B7F6B) else Color(0xFF4E6B4E)
    val y0 = size.height * 0.012f
    val sag = size.height * 0.07f
    var bulb = 0
    repeat(2) { half ->
        val a = Offset(size.width * half / 2f, y0)
        val b = Offset(size.width * (half + 1) / 2f, y0)
        val ctrl = Offset((a.x + b.x) / 2f, y0 + sag * 2f)
        val path = Path().apply { moveTo(a.x, a.y); quadraticBezierTo(ctrl.x, ctrl.y, b.x, b.y) }
        drawPath(path, wire.copy(alpha = 0.5f), style = Stroke(1.2f * density))
        val count = 8
        for (i in 1..count) {
            val u = i / (count + 1f)
            val p = a * ((1 - u) * (1 - u)) + ctrl * (2 * u * (1 - u)) + b * (u * u)
            val tone = tones[bulb % tones.size]
            val twinkle = 0.55f + 0.45f * sin(t * 2.2f + bulb * 1.3f)
            val c = p + Offset(0f, 4f * density)
            drawCircle(Brush.radialGradient(listOf(tone.copy(alpha = 0.5f * twinkle), Color.Transparent), c, 9f * density), 9f * density, c)
            drawCircle(tone.copy(alpha = 0.6f + 0.4f * twinkle), 2.8f * density, c)
            bulb++
        }
    }
}
