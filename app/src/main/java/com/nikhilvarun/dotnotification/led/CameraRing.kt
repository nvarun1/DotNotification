/*
 * Dot Notification
 * CameraRing.kt: Finds the camera hole on the screen so the light can ring around it.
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

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.Point
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.Region
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.Surface
import androidx.core.graphics.PathParser
import com.nikhilvarun.dotnotification.data.LedPrefs

/**
 * Where the camera ring goes: the centre of the front camera and the radius of its hole, in
 * screen pixels. [exact] is true when the phone described the hole itself, not just a box.
 */
data class RingSpot(val cx: Float, val cy: Float, val holeR: Float, val exact: Boolean)

/**
 * Camera ring mode: a thin glowing ring right around the front camera instead of a dot.
 *
 * The camera's exact place is read from the phone, from the most to the least precise source:
 *  1. **Android's cutout outline** (Android 12+), when the maker declares the real shape. Pixel,
 *     Samsung, most Xiaomi and many others describe the hole as a circle.
 *  2. **Android's camera protection outline** (`config_frontBuiltInDisplayCutoutProtection`,
 *     Android 12+): the circle the system itself draws around the camera, e.g. for face unlock.
 *  3. **The maker's own screen-hole property**, for makers that publish the hole but give
 *     Android only a box. ColorOS (OnePlus, Oppo, Realme): `ro.oplus.display.screenhole.positon`,
 *     and the older `ro.oppo.screen.heteromorphism`.
 *  4. **The cutout box** (Android 10+), as an estimate: see [holeInBox].
 * Every source is checked against Android's cutout box, so a wrong value is never used.
 * All of it is worked out with the phone upright, then turned to the current rotation, and
 * scaled when the screen runs below its full resolution.
 */
object CameraRing {

    /** The space between the camera hole and the ring, in dp. */
    const val GAP_DP = 2f

    /** In a padded, status-bar-tall cutout box, the hole's width as a share of the box's width. */
    private const val HOLE_IN_TALL_BOX = 0.78f

    /** Makers' properties giving the hole as "left,top:right,bottom" in full-resolution pixels. */
    private val HOLE_PROPERTIES = listOf(
        "ro.oplus.display.screenhole.positon", // ColorOS: OnePlus, Oppo, Realme (sic: "positon")
        "ro.oplus.display.screenhole.position",
        "ro.oppo.screen.heteromorphism", // older Oppo and Realme
    )

    /** Ring thickness in dp, taken from the dot size setting so one slider does both. */
    fun thicknessDp(prefs: LedPrefs) = thicknessDp(prefs.dotSizeDp)
    fun thicknessDp(dotSizeDp: Int) = (dotSizeDp / 4f).coerceIn(1.5f, 4f)

    /** Radius of the ring's centre line around a hole of radius [holeR], in px. */
    fun ringRadius(holeR: Float, thicknessPx: Float, density: Float) = holeR + GAP_DP * density + thicknessPx / 2f

    // ---------------------------------------------------------------- Screen geometry

    private fun display(context: Context): Display? =
        context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)

    /** The screen now: size in the current rotation, the rotation, and its full-resolution width upright. */
    private class Screen(val width: Int, val height: Int, val rotation: Int, val fullNaturalW: Int) {
        val sideways get() = rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270
        val naturalW get() = if (sideways) height else width
        val naturalH get() = if (sideways) width else height

        /** Full-resolution pixels to current ones (1 unless the user lowered the resolution). */
        val scale get() = if (fullNaturalW > 0) naturalW.toFloat() / fullNaturalW else 1f

        /** Upright position to where it is on screen now. */
        fun toScreen(x: Float, y: Float): PointF = when (rotation) {
            Surface.ROTATION_90 -> PointF(y, naturalW - x)
            Surface.ROTATION_180 -> PointF(naturalW - x, naturalH - y)
            Surface.ROTATION_270 -> PointF(naturalH - y, x)
            else -> PointF(x, y)
        }

        /** Where it is on screen now to the upright position. */
        fun toNatural(x: Float, y: Float): PointF = when (rotation) {
            Surface.ROTATION_90 -> PointF(naturalW - y, x)
            Surface.ROTATION_180 -> PointF(naturalW - x, naturalH - y)
            Surface.ROTATION_270 -> PointF(y, naturalH - x)
            else -> PointF(x, y)
        }

        fun toNatural(r: RectF): RectF {
            val a = toNatural(r.left, r.top)
            val b = toNatural(r.right, r.bottom)
            return RectF(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))
        }
    }

    @Suppress("DEPRECATION")
    private fun screen(context: Context): Screen? {
        val d = display(context) ?: return null
        val p = Point().also { d.getRealSize(it) }
        if (p.x <= 0 || p.y <= 0) return null
        // The widest supported mode, upright, is the panel's full resolution.
        val full = d.supportedModes.maxOfOrNull { minOf(it.physicalWidth, it.physicalHeight) } ?: 0
        return Screen(p.x, p.y, d.rotation, full)
    }

    // ---------------------------------------------------------------- Finding the camera

    /** The ring's place on screen right now (current rotation), or null if the phone reports no camera cutout. */
    fun spot(context: Context): RingSpot? {
        val sc = screen(context) ?: return null
        val n = naturalSpot(context, sc) ?: return null
        val c = sc.toScreen(n.cx, n.cy)
        return RingSpot(c.x, c.y, n.holeR, n.exact)
    }

    /** The ring's place with the phone upright, and the upright screen width, for drawing previews. */
    fun naturalSpot(context: Context): Pair<RingSpot, Float>? {
        val sc = screen(context) ?: return null
        val n = naturalSpot(context, sc) ?: return null
        return n to sc.naturalW.toFloat()
    }

    private fun naturalSpot(context: Context, sc: Screen): RingSpot? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val cutout = display(context)?.cutout ?: return null
        // The cutout box at the top edge (upright), nearest the middle: the front camera.
        val box = cutout.boundingRects.map { sc.toNatural(RectF(it)) }
            .filter { it.width() > 0 && it.height() > 0 }
            .minByOrNull { it.centerY() * 4 + kotlin.math.abs(it.centerX() - sc.naturalW / 2f) } ?: return null

        fun circle(r: RectF, exact: Boolean) =
            RingSpot(r.centerX(), r.centerY(), minOf(r.width(), r.height()) / 2f, exact)

        // 1. The exact outline Android was given.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val path = cutout.cutoutPath
            if (path != null && !path.isEmpty && !path.isRect(RectF())) {
                val upright = Path(path).apply { transform(toNaturalMatrix(sc)) }
                boundsWithin(upright, box)?.takeIf(::roundish)?.let { return circle(it, true) }
            }
        }
        // 2. The camera protection outline.
        protectionHole(sc)?.takeIf { fitsBox(it, box) && roundish(it) }?.let { return circle(it, true) }
        // 3. The maker's own property.
        makerHole(sc)?.takeIf { fitsBox(it, box) && roundish(it) }?.let { return circle(it, true) }
        // 4. An estimate from the box.
        return circle(holeInBox(box), false)
    }

    /** Matrix taking screen pixels in the current rotation to upright pixels. */
    private fun toNaturalMatrix(sc: Screen) = Matrix().apply {
        when (sc.rotation) {
            Surface.ROTATION_90 -> { setRotate(90f); postTranslate(sc.naturalW.toFloat(), 0f) }
            Surface.ROTATION_180 -> { setRotate(180f); postTranslate(sc.naturalW.toFloat(), sc.naturalH.toFloat()) }
            Surface.ROTATION_270 -> { setRotate(270f); postTranslate(0f, sc.naturalH.toFloat()) }
        }
    }

    /** The bounds of the part of [path] that lies inside [box], or null. */
    private fun boundsWithin(path: Path, box: RectF): RectF? {
        val region = Region()
        val clip = Region(box.left.toInt() - 1, box.top.toInt() - 1, box.right.toInt() + 1, box.bottom.toInt() + 1)
        if (!region.setPath(path, clip)) return null
        return RectF(region.bounds).takeIf { it.width() > 4 && it.height() > 4 }
    }

    /** A camera hole is round: about as wide as it is tall. (A notch isn't, and keeps the box estimate.) */
    private fun roundish(r: RectF) = r.width() > 0 && r.height() > 0 && maxOf(r.width(), r.height()) / minOf(r.width(), r.height()) < 1.35f

    /** True if [hole] lies within the cutout [box] (with a small margin): a sanity check on every source. */
    private fun fitsBox(hole: RectF, box: RectF): Boolean {
        val m = maxOf(box.width(), box.height()) * 0.15f
        return hole.width() > 4 && hole.left >= box.left - m && hole.right <= box.right + m &&
            hole.top >= box.top - m && hole.bottom <= box.bottom + m
    }

    /**
     * Android's camera protection outline, upright, in screen pixels. Written in Android's cutout
     * path format: x from the middle of the screen (or the left with "@left"), y from the top,
     * in pixels or, with "@dp", in dp. Only the top part (before "@bottom") is the front camera.
     */
    @SuppressLint("DiscouragedApi") // the framework doesn't expose this outline any other way
    private fun protectionHole(sc: Screen): RectF? {
        val res = Resources.getSystem()
        val id = res.getIdentifier("config_frontBuiltInDisplayCutoutProtection", "string", "android")
        if (id == 0) return null
        var spec = runCatching { res.getString(id) }.getOrNull()?.trim().orEmpty()
        if (spec.isEmpty()) return null
        spec = spec.substringBefore("@bottom")
        val dp = spec.contains("@dp")
        val left = spec.contains("@left")
        spec = spec.replace(Regex("@[a-z_]+"), "").trim()
        val path = runCatching { PathParser.createPathFromPathData(spec) }.getOrNull() ?: return null
        val m = Matrix()
        if (dp) m.postScale(res.displayMetrics.density, res.displayMetrics.density)
        if (!left) m.postTranslate(sc.naturalW / 2f, 0f)
        path.transform(m)
        return RectF().also { path.computeBounds(it, true) }.takeIf { it.width() > 4 }
    }

    /** The hole from the maker's system property, upright, scaled to the current resolution. */
    private fun makerHole(sc: Screen): RectF? {
        for (name in HOLE_PROPERTIES) {
            val raw = systemProperty(name)?.takeIf { it.isNotBlank() } ?: continue
            val n = Regex("-?\\d+(\\.\\d+)?").findAll(raw).map { it.value.toFloat() }.toList()
            if (n.size != 4) continue
            val k = sc.scale
            val r = RectF(minOf(n[0], n[2]) * k, minOf(n[1], n[3]) * k, maxOf(n[0], n[2]) * k, maxOf(n[1], n[3]) * k)
            if (r.width() > 4 && r.height() > 4) return r
        }
        return null
    }

    @SuppressLint("PrivateApi") // read-only; ro.* properties are public on these phones
    private fun systemProperty(name: String): String? = try {
        Class.forName("android.os.SystemProperties").getMethod("get", String::class.java).invoke(null, name) as? String
    } catch (_: Throwable) {
        null
    }

    /**
     * An estimate when the phone only gives a box. A roughly square box hugs the hole. A box much
     * deeper than it is wide runs the full height of the status bar and is padded around the
     * hole, which is narrower than the box and sits low in it. A notch gets a ring around its middle.
     */
    private fun holeInBox(box: RectF): RectF {
        if (box.height() > box.width() * 1.25f) {
            val d = box.width() * HOLE_IN_TALL_BOX
            val bottom = box.centerY() + box.width() / 2f
            return RectF(box.centerX() - d / 2, bottom - d, box.centerX() + d / 2, bottom)
        }
        val d = minOf(box.width(), box.height())
        return RectF(box.centerX() - d / 2, box.centerY() - d / 2, box.centerX() + d / 2, box.centerY() + d / 2)
    }
}
