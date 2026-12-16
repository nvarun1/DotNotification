/*
 * Dot Notification
 * Power.kt: Battery level and charging state.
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

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

/** The battery right now, read from Android's last battery broadcast (no polling, no permission). */
data class BatteryState(val percent: Int, val charging: Boolean, val full: Boolean) {
    /** Low enough for the low-battery dot and for dimming: [LOW_PERCENT] or less, and not charging. */
    val low get() = !charging && percent in 0..LOW_PERCENT

    companion object {
        const val LOW_PERCENT = 15

        fun read(ctx: Context): BatteryState {
            val i: Intent? = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.takeIf { it > 0 } ?: 100
            val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val plugged = (i?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
            val percent = if (level < 0) -1 else level * 100 / scale
            val full = status == BatteryManager.BATTERY_STATUS_FULL || (plugged && percent >= 100)
            val charging = plugged || status == BatteryManager.BATTERY_STATUS_CHARGING || full
            return BatteryState(percent, charging, full)
        }
    }
}
