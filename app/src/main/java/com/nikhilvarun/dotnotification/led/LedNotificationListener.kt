/*
 * Dot Notification
 * LedNotificationListener.kt: Listens for notifications arriving and being cleared.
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

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.content.ContextCompat

/** Receives every notification posted on the phone and hands it to [LedController]. */
class LedNotificationListener : NotificationListenerService() {

    private var receiverRegistered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> LedController.onScreenOff()
                Intent.ACTION_USER_PRESENT -> LedController.onUserPresent()
                Intent.ACTION_POWER_CONNECTED -> LedController.onPowerChanged(connected = true)
                Intent.ACTION_POWER_DISCONNECTED -> LedController.onPowerChanged(connected = false)
            }
        }
    }

    override fun onListenerConnected() {
        LedController.init(this)
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            }
            ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            receiverRegistered = true
        }
        val active = try { activeNotifications?.toList().orEmpty() } catch (_: SecurityException) { emptyList() }
        LedController.onListenerConnected(active)
    }

    override fun onListenerDisconnected() {
        unregisterScreenReceiver()
        LedController.onListenerDisconnected()
    }

    override fun onDestroy() {
        unregisterScreenReceiver()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = LedController.onPosted(sbn)

    override fun onNotificationRemoved(sbn: StatusBarNotification) = LedController.onRemoved(sbn.key)

    /** Do Not Disturb turned on or off: quiet hours may follow it. */
    override fun onInterruptionFilterChanged(interruptionFilter: Int) = LedController.onQuietChanged()

    private fun unregisterScreenReceiver() {
        if (receiverRegistered) {
            unregisterReceiver(screenReceiver)
            receiverRegistered = false
        }
    }
}
