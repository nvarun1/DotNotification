/*
 * Dot Notification
 * LogoColor.kt: Picks the main colour from an app's icon.
 *
 * Author:    Nikhil Kumar Varun
 * GitHub:    https://github.com/nvarun1
 * LinkedIn:  https://www.linkedin.com/in/nikhil-kumar-varun/
 * Created:   2026
 *
 * Copyright (c) 2026 Nikhil Kumar Varun. All rights reserved.
 * Made with love in India.
 */

package com.nikhilvarun.dotnotification.data

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Picks the colour that best represents an app's logo, tuned for a light on a black screen.
 *
 * Opaque, colourful pixels vote by hue. The hue with the most votes (plus its close
 * neighbours) wins, so a large green background beats a small white glyph and tiny accents.
 * The winning colour is then pushed to full brightness, so dark brand colours (navy, maroon)
 * still glow visibly. Logos with almost no colour (black, white or grey) become white.
 */
object LogoColor {
    private const val BINS = 36 // 10° of hue each
    private const val MIN_SATURATION = 0.30f
    private const val MIN_VALUE = 0.20f

    /** Icons are shrunk to this size first: plenty to judge colour, and fast. */
    private const val SAMPLE = 32

    fun of(icon: Bitmap): Int {
        val small = if (icon.width > SAMPLE || icon.height > SAMPLE) {
            Bitmap.createScaledBitmap(icon, SAMPLE, SAMPLE, true)
        } else {
            icon
        }
        val w = small.width
        val h = small.height
        val pixels = IntArray(w * h)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        if (small !== icon) small.recycle()

        val weight = FloatArray(BINS)
        val hsv = FloatArray(3)
        var opaque = 0
        var colourful = 0
        for (p in pixels) {
            if (Color.alpha(p) < 200) continue
            opaque++
            toHsv(p, hsv)
            if (hsv[1] < MIN_SATURATION || hsv[2] < MIN_VALUE) continue
            colourful++
            weight[(hsv[0] / 360f * BINS).toInt().coerceIn(0, BINS - 1)] += hsv[1] * hsv[2]
        }
        if (opaque == 0 || colourful < opaque * 0.08f) return Color.WHITE

        // Best window of three neighbouring bins (hue wraps around at red).
        var best = 0
        var bestScore = -1f
        for (i in 0 until BINS) {
            val score = weight[(i + BINS - 1) % BINS] + weight[i] + weight[(i + 1) % BINS]
            if (score > bestScore) {
                bestScore = score
                best = i
            }
        }

        // Average hue (circular) and saturation of the pixels in that window.
        val window = setOf((best + BINS - 1) % BINS, best, (best + 1) % BINS)
        var x = 0.0
        var y = 0.0
        var satSum = 0f
        var n = 0
        for (p in pixels) {
            if (Color.alpha(p) < 200) continue
            toHsv(p, hsv)
            if (hsv[1] < MIN_SATURATION || hsv[2] < MIN_VALUE) continue
            if ((hsv[0] / 360f * BINS).toInt().coerceIn(0, BINS - 1) !in window) continue
            val rad = Math.toRadians(hsv[0].toDouble())
            x += cos(rad)
            y += sin(rad)
            satSum += hsv[1]
            n++
        }
        val hue = ((Math.toDegrees(atan2(y, x)) + 360) % 360).toFloat()
        val sat = (satSum / n).coerceIn(0.55f, 1f)
        return Color.HSVToColor(floatArrayOf(hue, sat, 1f))
    }

    /** Same result as [Color.colorToHSV], without a native call per pixel. */
    private fun toHsv(argb: Int, out: FloatArray) {
        val r = (argb shr 16 and 0xFF) / 255f
        val g = (argb shr 8 and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val d = max - min
        var hue = when {
            d == 0f -> 0f
            max == r -> 60f * (((g - b) / d) % 6f)
            max == g -> 60f * ((b - r) / d + 2f)
            else -> 60f * ((r - g) / d + 4f)
        }
        if (hue < 0f) hue += 360f
        out[0] = hue
        out[1] = if (max == 0f) 0f else d / max
        out[2] = max
    }
}
