/*
 * Dot Notification
 * SkyLedges.kt: Snow and rain that settle on the edges of cards.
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import com.nikhilvarun.dotnotification.data.Sky
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Surfaces that snow (or rain drops) can settle on. Each marked surface reports where it is;
 * one layer over the screen draws a thin cap along every top edge and knocks it off when the
 * surface moves or the user drags.
 */
class SkyLedges {
    internal class Ledge(val seed: Int) {
        var full = Rect.Zero
        var visible = Rect.Zero
        var corner = 0f
        /** How much has settled, 0..1. Below 0 means "just appeared". */
        var amount = -1f
        var lastLeft = Float.NaN
        var lastTop = Float.NaN
    }

    internal val map = LinkedHashMap<Any, Ledge>()
    internal var shakes = 0
    internal var shakeDir = Offset.Zero

    internal fun shake(dir: Offset) {
        shakes++
        shakeDir = dir
    }
}

val LocalSkyLedges = staticCompositionLocalOf<SkyLedges?> { null }

/** Lets snow or rain settle on this surface's top edge. [corner] null means a pill (half the height). */
fun Modifier.skyLedge(corner: Dp? = null): Modifier = composed {
    val reg = LocalSkyLedges.current ?: return@composed Modifier
    val density = LocalDensity.current
    val key = remember { Any() }
    DisposableEffect(reg, key) { onDispose { reg.map.remove(key) } }
    Modifier.onGloballyPositioned { c ->
        val l = reg.map.getOrPut(key) { SkyLedges.Ledge(Random.nextInt()) }
        val w = c.size.width.toFloat()
        val h = c.size.height.toFloat()
        l.full = Rect(c.positionInRoot(), Size(w, h))
        l.visible = c.boundsInRoot()
        val r = corner?.let { with(density) { it.toPx() } } ?: (h / 2f)
        l.corner = min(r, min(w, h) / 2f)
    }
}

/** Knocks settled snow off whenever a finger drags anywhere (taps don't count). */
internal fun Modifier.skyShake(reg: SkyLedges): Modifier = composed {
    val slop = LocalViewConfiguration.current.touchSlop
    pointerInput(reg) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var shaken = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val moved = change.position - down.position
                if (!shaken && moved.getDistance() > slop) {
                    shaken = true
                    reg.shake(moved / moved.getDistance())
                }
                if (!change.pressed) break
            }
        }
    }
}

fun Sky.settles() = this == Sky.Snow || this == Sky.Christmas || this == Sky.Rain || this == Sky.Thunder || this == Sky.Monsoon

private class Chunk(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    val r: Float, val phase: Float,
)

private class Sim {
    var lastT = 0f
    var seenShakes = 0
    val chunks = ArrayList<Chunk>()
}

/** Draws the settled snow caps or rain beads, and the bits falling off. Sits above the content. */
@Composable
internal fun SkyLedgeLayer(sky: Sky, dark: Boolean, reg: SkyLedges) {
    val snow = sky == Sky.Snow || sky == Sky.Christmas
    val ctx = LocalContext.current
    val still = remember {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val time by produceState(0f, still) {
        if (still) { value = 0f; return@produceState }
        val start = withFrameNanos { it }
        while (true) withFrameNanos { value = (it - start) / 1_000_000_000f }
    }
    val sim = remember(sky) { Sim() }
    var origin by remember { mutableStateOf(Offset.Zero) }

    Canvas(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        val t = time
        val dt = (t - sim.lastT).coerceIn(0f, 0.05f)
        sim.lastT = t
        val dp = density
        val shook = reg.shakes != sim.seenShakes
        sim.seenShakes = reg.shakes
        // Snow takes a while to build up; drops gather a little faster.
        val fill = if (snow) 40f else 20f
        val settling = t < 2f
        val ledges = reg.map.values.toList()

        for (l in ledges) {
            val fresh = l.amount < 0f
            if (fresh) l.amount = if (still) 1f else 0f
            val moved = !fresh && !l.lastLeft.isNaN() &&
                (abs(l.full.left - l.lastLeft) > 0.5f || abs(l.full.top - l.lastTop) > 0.5f)
            val vel = if (moved) Offset(l.full.left - l.lastLeft, l.full.top - l.lastTop) / max(dt, 1f / 120f) else Offset.Zero
            l.lastLeft = l.full.left
            l.lastTop = l.full.top
            val shown = topVisible(l)
            when {
                still -> {}
                (moved || shook) && shown && !settling -> {
                    val push = if (moved) clampLen(vel, 1500f * dp) * 0.25f else reg.shakeDir * 220f * dp
                    if (l.amount > 0.04f) shed(l, sim, push, snow, dp)
                    l.amount = 0f
                }
                else -> l.amount = min(1f, l.amount + dt / fill)
            }
        }

        // The caps, drawn where each surface's top edge can be seen and isn't covered by another surface.
        for (l in ledges) {
            if (l.amount <= 0.02f || !topVisible(l) || covered(l, ledges)) continue
            clipRect(l.visible.left - origin.x, 0f, l.visible.right - origin.x, size.height) {
                if (snow) snowCap(l, origin, dark, dp) else beads(l, origin, dark, dp)
            }
        }

        // Whatever was knocked off falls away.
        val g = (if (snow) 650f else 1700f) * dp
        val it = sim.chunks.iterator()
        while (it.hasNext()) {
            val c = it.next()
            c.vy += g * dt
            c.vx *= (1f - (if (snow) 1.6f else 0.6f) * dt)
            c.x += c.vx * dt + (if (snow) sin(t * 4f + c.phase) * 10f * dp * dt else 0f)
            c.y += c.vy * dt
            if (c.y - origin.y > size.height + 20f * dp) it.remove()
        }
        for (c in sim.chunks) {
            val p = Offset(c.x, c.y) - origin
            if (snow) {
                drawCircle(snowFill(dark), c.r, p)
                if (!dark) drawCircle(snowEdge, c.r, p, style = Stroke(0.7f * dp))
            } else {
                // A thin streak with a round head, like a drop running off.
                val tail = Offset(c.vx, c.vy) * 0.012f
                drawLine(water(dark).copy(alpha = 0.45f), p, p - tail, strokeWidth = c.r * 0.55f, cap = StrokeCap.Round)
                drawCircle(water(dark), c.r * 0.7f, p)
            }
        }
    }
}

private fun clampLen(v: Offset, maxLen: Float): Offset {
    val d = v.getDistance()
    return if (d > maxLen) v * (maxLen / d) else v
}

private fun topVisible(l: SkyLedges.Ledge) =
    l.visible.width > 1f && abs(l.visible.top - l.full.top) < 1f

/** True if another surface (like the sticky letter pill) sits over this one's top edge. */
private fun covered(l: SkyLedges.Ledge, all: List<SkyLedges.Ledge>): Boolean {
    val y = l.full.top
    val x = l.full.center.x
    return all.any { o ->
        o !== l && o.visible.width > 1f && y > o.visible.top + 2f && y < o.visible.bottom - 2f &&
            x > o.visible.left && x < o.visible.right
    }
}

/** The y of the surface's top edge at [x], following its rounded corners. */
private fun edgeY(l: SkyLedges.Ledge, x: Float): Float {
    val r = l.corner
    val dx = when {
        x < l.full.left + r -> l.full.left + r - x
        x > l.full.right - r -> x - (l.full.right - r)
        else -> return l.full.top
    }
    return l.full.top + r - sqrt(max(0f, r * r - dx * dx))
}

/** Where a cap may sit: the flat top plus a little way round each corner. */
private fun span(l: SkyLedges.Ledge): Pair<Float, Float> {
    val inset = l.corner * 0.55f
    return (l.full.left + inset) to (l.full.right - inset)
}

/** Height of the snow at [x]: a soft, uneven line that thins out at the ends. Never more than a few dp. */
private fun snowHeight(l: SkyLedges.Ledge, x: Float, dp: Float): Float {
    val (a, b) = span(l)
    if (b <= a) return 0f
    val u = ((x - a) / (b - a)).coerceIn(0f, 1f)
    val ends = max(0f, sin(PI.toFloat() * u)).pow(0.35f)
    val s = (l.seed % 1000) / 100f
    val bumps = 0.62f + 0.24f * sin(x / (14f * dp) + s) + 0.14f * sin(x / (5f * dp) + s * 2.3f)
    // Snow lands in patches first and they slowly join up: each spot starts at its own moment.
    val start = 0.5f + 0.3f * sin(x / (23f * dp) + s * 1.7f) + 0.2f * sin(x / (9f * dp) + s * 3.1f) // 0..1
    val local = ((l.amount * 1.6f - start * 0.6f)).coerceIn(0f, 1f)
    return 2.4f * dp * local * bumps * ends
}

private fun snowFill(dark: Boolean) = if (dark) Color(0xF2F2F6FF) else Color.White
private val snowEdge = Color(0x8CA0B3C9)

private fun DrawScope.snowCap(l: SkyLedges.Ledge, origin: Offset, dark: Boolean, dp: Float) {
    val (a, b) = span(l)
    if (b - a < 8f * dp) return
    val step = 3f * dp
    val top = Path()
    val shape = Path()
    var x = a
    var first = true
    var penDown = false
    while (true) {
        val px = min(x, b)
        val h = snowHeight(l, px, dp)
        val p = Offset(px, edgeY(l, px) - h) - origin
        if (first) { shape.moveTo(p.x, p.y); first = false } else shape.lineTo(p.x, p.y)
        if (h > 0.3f * dp) { if (penDown) top.lineTo(p.x, p.y) else top.moveTo(p.x, p.y); penDown = true } else penDown = false
        if (px >= b) break
        x += step
    }
    // Back along the surface edge, slightly inside it so the snow sits on the card, not above it.
    // Where nothing has settled yet, the bottom meets the top, so no stray line is drawn.
    x = b
    while (x >= a) {
        val p = Offset(x, edgeY(l, x) + min(0.8f * dp, snowHeight(l, x, dp))) - origin
        shape.lineTo(p.x, p.y)
        x -= step
    }
    shape.close()
    drawPath(shape, snowFill(dark))
    if (!dark) drawPath(top, snowEdge, style = Stroke(0.8f * dp, cap = StrokeCap.Round))
}

private class Bead(val u: Float, val r: Float, val at: Float)

private fun beadsOf(l: SkyLedges.Ledge, dp: Float): List<Bead> {
    val (a, b) = span(l)
    val n = ((b - a) / (40f * dp)).toInt().coerceAtLeast(2)
    val r = Random(l.seed)
    return List(n) { Bead(r.nextFloat(), (1.4f + r.nextFloat() * 1.6f) * dp, r.nextFloat()) }
}

private fun water(dark: Boolean) = if (dark) Color(0x99BFD8FF) else Color(0x995E8FD0)

private fun DrawScope.beads(l: SkyLedges.Ledge, origin: Offset, dark: Boolean, dp: Float) {
    val (a, b) = span(l)
    for (d in beadsOf(l, dp)) {
        if (d.at > l.amount) continue
        val x = a + d.u * (b - a)
        val c = Offset(x, edgeY(l, x) - d.r * 0.45f) - origin
        drawCircle(water(dark), d.r, c)
        drawCircle(Color.White.copy(alpha = 0.75f), d.r * 0.34f, c + Offset(-d.r * 0.3f, -d.r * 0.3f))
    }
}

/** Turns what has settled on [l] into falling bits. */
private fun shed(l: SkyLedges.Ledge, sim: Sim, push: Offset, snow: Boolean, dp: Float) {
    val (a, b) = span(l)
    if (b <= a) return
    val r = Random
    if (snow) {
        val n = (((b - a) / (7f * dp)) * l.amount).toInt().coerceAtMost(40)
        repeat(n) {
            val x = a + r.nextFloat() * (b - a)
            val h = snowHeight(l, x, dp)
            if (h < 0.3f * dp) return@repeat
            sim.chunks += Chunk(
                x, edgeY(l, x) - h * r.nextFloat(),
                (r.nextFloat() - 0.5f) * 50f * dp + push.x,
                -r.nextFloat() * 45f * dp + push.y,
                (0.9f + r.nextFloat() * 1.5f) * dp * (0.6f + 0.4f * l.amount),
                r.nextFloat() * 6.28f,
            )
        }
    } else {
        for (d in beadsOf(l, dp)) {
            if (d.at > l.amount) continue
            val x = a + d.u * (b - a)
            sim.chunks += Chunk(x, edgeY(l, x) - d.r * 0.45f, push.x * 0.5f, 40f * dp + r.nextFloat() * 60f * dp, d.r, 0f)
        }
    }
    while (sim.chunks.size > 500) sim.chunks.removeAt(0)
}
