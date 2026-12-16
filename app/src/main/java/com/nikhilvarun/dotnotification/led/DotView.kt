/*
 * Dot Notification
 * DotView.kt: Draws the glowing dot or camera ring and animates its blinking.
 *
 * Author:    Nikhil Kumar Varun
 * GitHub:    https://github.com/nvarun1
 * LinkedIn:  https://www.linkedin.com/in/nikhil-kumar-varun/
 * Created:   2026
 *
 * Copyright (c) 2026 Nikhil Kumar Varun. All rights reserved.
 * Made with love in India.
 */

package com.nikhilvarun.dotnotification.led

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import android.view.View
import androidx.core.graphics.ColorUtils

/**
 * Draws one softly glowing dot that blinks in each app's own pattern ([Blink]). With several
 * apps it gives each one beat in turn, switching in the dark between beats, like a multi-colour LED.
 *
 * Burn-in protection: with [orbitRadius] above 0 the dot circles its centre once every
 * [ORBIT_PERIOD_MS], so no pixel stays lit for long. The pulse already redraws every frame,
 * so the movement costs nothing extra.
 *
 * With [swapPeriodMs] above 0 the dot also alternates between its spot and the mirrored spot
 * on the other side of the screen. The side follows the clock, so every view agrees on it,
 * and the hop waits for the dim point of the pulse so it fades out on one side and in on the other.
 */
class DotView(context: Context) : View(context) {
    private var lights: List<Light> = emptyList()
    private var radius = 10f
    private var level = 1f
    private var beatStart = SystemClock.uptimeMillis()

    /** Dot centre in view coordinates; null means the middle of the view. */
    var centerX: Float? = null
    var centerY: Float? = null

    /** True when [centerX]/[centerY] are screen pixels, so the view's own place on screen is taken off. */
    var centerOnScreen = false
    private val onScreen = IntArray(2)

    /**
     * Above 0: draw a ring of this radius (its centre line, in px) around the centre instead of a
     * dot, for camera ring mode. The dot radius then means half the ring's thickness.
     */
    var ringRadius = 0f

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    /** Radius of the slow burn-in circle, in px; 0 keeps the dot still. */
    var orbitRadius = 0f

    /** How long to stay on each side, in ms; 0 keeps the dot on its own side. */
    var swapPeriodMs = 0L
        set(v) {
            field = v
            onOtherSide = sideNow() // take the right side straight away, without waiting for a dim point
        }

    /**
     * The x the dot is mirrored around when it is on the other side. Null: this view doesn't
     * move the dot itself, and its owner moves the window in [onSideChanged] instead.
     */
    var mirrorAxisX: Float? = null

    /** Called (on the main thread) when the dot hops sides; true means the other side. */
    var onSideChanged: ((Boolean) -> Unit)? = null

    /** True while the dot is shown on the mirrored side. */
    var onOtherSide = false
        private set

    private fun sideNow() = swapPeriodMs > 0 && (System.currentTimeMillis() / swapPeriodMs) % 2 == 1L

    // Start at a random point on the circle so each showing wears different pixels.
    private val orbitStart = SystemClock.uptimeMillis() - (Math.random() * ORBIT_PERIOD_MS).toLong()

    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    /** Redraws every frame while attached; the beat itself is worked out from the clock. */
    private val ticker = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1000
        repeatCount = ValueAnimator.INFINITE
        addUpdateListener { invalidate() }
    }

    fun setDot(lights: List<Light>, radiusPx: Float) {
        // New lights start from the first one, at the dim start of a beat.
        if (lights != this.lights) beatStart = SystemClock.uptimeMillis()
        this.lights = lights
        radius = radiusPx
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        ticker.start()
    }

    override fun onDetachedFromWindow() {
        ticker.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (lights.isEmpty()) return
        val elapsed = SystemClock.uptimeMillis() - beatStart
        val light = lights[((elapsed / Blink.CYCLE_MS) % lights.size).toInt()]
        val color = light.color
        // Hop sides only when the light is dim, so the move is hardly visible. A steady light is
        // never dim, so it dips for the hop.
        val wanted = sideNow()
        val phase = (elapsed % Blink.CYCLE_MS) / Blink.CYCLE_MS.toFloat()
        level = light.blink.level(phase, handOver = lights.size > 1 || wanted != onOtherSide)
        if (wanted != onOtherSide && level < 0.3f) {
            onOtherSide = wanted
            onSideChanged?.let { cb -> post { cb(wanted) } }
        }

        var cx = centerX ?: (width / 2f)
        var cy = centerY ?: (height / 2f)
        if (centerOnScreen && centerX != null && centerY != null) {
            getLocationOnScreen(onScreen)
            cx -= onScreen[0]
            cy -= onScreen[1]
        }
        if (ringRadius > 0f) {
            drawRing(canvas, cx, cy, color)
            return
        }
        val axis = mirrorAxisX
        if (onOtherSide && axis != null) cx = 2 * axis - cx
        if (orbitRadius > 0f) {
            val turn = ((SystemClock.uptimeMillis() - orbitStart) % ORBIT_PERIOD_MS) / ORBIT_PERIOD_MS.toDouble()
            val angle = turn * 2 * Math.PI
            cx += (orbitRadius * Math.cos(angle)).toFloat()
            cy += (orbitRadius * Math.sin(angle)).toFloat()
        }
        val alpha = (level * 255).toInt()

        val glowRadius = radius * 2.2f
        glowPaint.shader = RadialGradient(
            cx, cy, glowRadius,
            intArrayOf(ColorUtils.setAlphaComponent(color, 150), ColorUtils.setAlphaComponent(color, 0)),
            null, Shader.TileMode.CLAMP,
        )
        glowPaint.alpha = alpha
        canvas.drawCircle(cx, cy, glowRadius, glowPaint)

        corePaint.color = color
        corePaint.alpha = alpha
        canvas.drawCircle(cx, cy, radius, corePaint)
    }

    /**
     * The camera ring: a soft glow on both sides of a thin line around the camera. It can't move
     * like the dot, so for burn-in protection it slowly breathes in and out by a pixel or two.
     */
    private fun drawRing(canvas: Canvas, cx: Float, cy: Float, color: Int) {
        val thickness = radius * 2f
        var r = ringRadius
        if (orbitRadius > 0f) {
            val turn = ((SystemClock.uptimeMillis() - orbitStart) % ORBIT_PERIOD_MS) / ORBIT_PERIOD_MS.toDouble()
            r += (Math.sin(turn * 2 * Math.PI) * minOf(orbitRadius * 0.3f, thickness)).toFloat()
        }
        val alpha = (level * 255).toInt()
        val glow = thickness * 2.6f
        val outer = r + glow
        val inner = (r - glow).coerceAtLeast(0f)
        glowPaint.shader = RadialGradient(
            cx, cy, outer,
            intArrayOf(
                ColorUtils.setAlphaComponent(color, 0), ColorUtils.setAlphaComponent(color, 0),
                ColorUtils.setAlphaComponent(color, 140), ColorUtils.setAlphaComponent(color, 0),
            ),
            floatArrayOf(0f, inner / outer, r / outer, 1f),
            Shader.TileMode.CLAMP,
        )
        glowPaint.alpha = alpha
        canvas.drawCircle(cx, cy, outer, glowPaint)
        ringPaint.color = color
        ringPaint.alpha = alpha
        ringPaint.strokeWidth = thickness
        canvas.drawCircle(cx, cy, r, ringPaint)
    }

    companion object {
        /** One full circle per minute: slow enough that the movement is hard to notice. */
        const val ORBIT_PERIOD_MS = 60_000L
    }
}
