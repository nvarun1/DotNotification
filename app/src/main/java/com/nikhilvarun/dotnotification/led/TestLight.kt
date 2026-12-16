/*
 * Dot Notification
 * TestLight.kt: Sends a test notification to check that everything works.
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

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.nikhilvarun.dotnotification.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The test light: the app posts a real notification to itself, and the notification listener
 * treats it like any app's notification. If the light comes on, the whole chain works: Android
 * delivers notifications to the app, the app is alive in the background, and it can draw.
 *
 * The notification says only that it is a test, and is removed again after two minutes.
 */
object TestLight {

    const val TAG = "dot_test"
    private const val ID = 4242
    private const val CHANNEL = "test_light"
    private const val CLEAR_AFTER_MS = 2 * 60_000L

    private val main = Handler(Looper.getMainLooper())

    private val _sentAt = MutableStateFlow(0L)
    /** When the last test notification was posted (0 = none yet). */
    val sentAt: StateFlow<Long> = _sentAt

    private val _heardAt = MutableStateFlow(0L)
    /** When the notification listener last received a test notification. */
    val heardAt: StateFlow<Long> = _heardAt

    /** Android 13+ asks the user before an app may post notifications, even to itself. */
    fun canPost(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    /** Post the test notification after [delayMs] (0 = now). Returns false if posting isn't allowed. */
    fun send(ctx: Context, delayMs: Long = 0L): Boolean {
        val app = ctx.applicationContext
        if (!canPost(app)) return false
        main.removeCallbacksAndMessages(null)
        main.postDelayed({ post(app) }, delayMs)
        return true
    }

    /** Called by [LedController] when the listener sees the test notification. */
    internal fun heard() {
        _heardAt.value = System.currentTimeMillis()
    }

    @android.annotation.SuppressLint("MissingPermission") // checked in send()
    private fun post(app: Context) {
        val nm = app.getSystemService(NotificationManager::class.java)
        val t = com.nikhilvarun.dotnotification.data.AppLanguage.wrap(app)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, t.getString(R.string.test_light), NotificationManager.IMPORTANCE_LOW).apply {
                    description = t.getString(R.string.test_channel_about)
                    setShowBadge(false)
                },
            )
        }
        val n = NotificationCompat.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_dot)
            .setContentTitle(t.getString(R.string.test_light))
            .setContentText(t.getString(R.string.test_notification_text))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setTimeoutAfter(CLEAR_AFTER_MS)
            .build()
        _sentAt.value = System.currentTimeMillis()
        try {
            NotificationManagerCompat.from(app).notify(TAG, ID, n)
        } catch (_: SecurityException) {
            _sentAt.value = 0L
        }
    }
}
