/*
 * Dot Notification
 * QuietHours.kt: Quiet hours: times when the light stays off.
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

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nikhilvarun.dotnotification.data.LedPrefs
import java.util.Calendar

/**
 * Quiet hours: the screen-off light doesn't wake the screen on a schedule (for example at
 * night) or while Do Not Disturb is on. The dot still shows while the phone is in use, and
 * anything that arrived meanwhile lights up when quiet hours end.
 */
object QuietHours {

    /** True when the screen-off light should stay dark right now. */
    fun isQuiet(context: Context, prefs: LedPrefs = LedPrefs(context)): Boolean =
        (prefs.quietEnabled && inSchedule(prefs.quietStartMin, prefs.quietEndMin)) ||
            (prefs.quietFollowDnd && dndOn(context))

    /** Is the time now inside start..end (minutes after midnight)? Handles spans across midnight. */
    fun inSchedule(startMin: Int, endMin: Int, now: Calendar = Calendar.getInstance()): Boolean {
        if (startMin == endMin) return false
        val m = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        return if (startMin < endMin) m in startMin until endMin else m >= startMin || m < endMin
    }

    private fun dndOn(context: Context): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        val filter = nm.currentInterruptionFilter
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }

    /** The next time the clock reads [endMin] (minutes after midnight), in wall-clock millis. */
    private fun nextAt(endMin: Int): Long {
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, endMin / 60)
            set(Calendar.MINUTE, endMin % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_MONTH, 1)
        return c.timeInMillis
    }

    /**
     * Ask Android to wake us when quiet hours start (to turn a glowing screen-off light off) and
     * end (so missed notifications light up then). Uses inexact alarms (no special permission);
     * they may arrive a few minutes late.
     */
    fun scheduleEnd(context: Context, prefs: LedPrefs = LedPrefs(context)) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        listOf(0 to prefs.quietEndMin, 1 to prefs.quietStartMin).forEach { (code, minutes) ->
            val pi = PendingIntent.getBroadcast(
                context, code, Intent(context, QuietEndReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am.cancel(pi)
            if (prefs.quietEnabled && prefs.quietStartMin != prefs.quietEndMin) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextAt(minutes), pi)
            }
        }
    }
}

/** Fired when quiet hours start or end: turns the screen-off light off, or shows what arrived meanwhile. */
class QuietEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        LedController.init(context)
        LedController.onQuietChanged()
        QuietHours.scheduleEnd(context) // and tomorrow's
    }
}
