/*
 * Dot Notification
 * CameraHole.kt: Works out the phone's camera hole and the shape of the top of the screen.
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

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Path
import android.graphics.Point
import android.graphics.RectF
import android.os.Build
import android.view.Display
import android.view.DisplayCutout
import android.view.RoundedCorner
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * The front camera cutout(s) and screen corners of the phone this app runs on, in screen
 * pixels (portrait), so a preview can draw the top of *this* phone's screen to scale.
 *
 * - [shape]: the cutout's exact outline, as the phone maker declared it (Android 12+).
 *   Null when the phone declares only a plain box, which says nothing about the real hole.
 * - [boxes]: the box around each top cutout (Android 9+). Used when there is no exact shape.
 * - [cornerRadius]: the radius of the screen's top corners (Android 12+), 0 if unknown.
 */
class DeviceTop(
    val screenWidth: Float,
    val shape: Path?,
    val boxes: List<RectF>,
    val cornerRadius: Float,
)

@Composable
fun rememberDeviceTop(): DeviceTop {
    val view = LocalView.current
    val context = LocalContext.current
    return remember(view) { readDeviceTop(context, view) }
}

@Suppress("DEPRECATION")
private fun readDeviceTop(context: Context, view: View): DeviceTop {
    // Read from the activity's own window: a dialog's window may not reach the top of the screen.
    val activity = context.findActivity()
    val decor = activity?.window?.decorView ?: view
    val display: Display? = decor.display ?: view.display
    val real = Point().also { display?.getRealSize(it) }
    val width = if (real.x > 0) minOf(real.x, real.y).toFloat() else context.resources.displayMetrics.widthPixels.toFloat()

    val cutout: DisplayCutout? = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> display?.cutout ?: decor.rootWindowInsets?.displayCutout
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> decor.rootWindowInsets?.displayCutout
        else -> null // Android 8 has no cutout API; phone makers each did their own thing.
    }

    // Only cutouts along the top edge matter for a dot near the top.
    val boxes = cutout?.boundingRects.orEmpty()
        .filter { it.top <= 0 || it.top < it.height() }
        .map { RectF(it) }

    var shape: Path? = null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && cutout != null) {
        val path = cutout.cutoutPath
        if (path != null && !path.isEmpty && !path.isRect(RectF())) shape = Path(path)
    }

    var corner = 0f
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val insets = decor.rootWindowInsets
        val left = insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0
        val right = insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius ?: 0
        corner = maxOf(left, right).toFloat()
        if (corner == 0f) {
            corner = (display?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0).toFloat()
        }
    }
    return DeviceTop(width, shape, boxes, corner)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** True when a box is roughly square: a punch hole, not a notch. */
fun RectF.isHoleLike() = width() <= height() * 1.4f && height() <= width() * 2.2f
