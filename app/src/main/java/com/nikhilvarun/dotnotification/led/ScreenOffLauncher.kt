/*
 * Dot Notification
 * ScreenOffLauncher.kt: Opens the black screen-off page while the phone is asleep, the way alarm apps do.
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
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.nikhilvarun.dotnotification.R
import com.nikhilvarun.dotnotification.data.AppLanguage

/**
 * While the screen is off, Android (and OxygenOS even more so) blocks apps from opening a screen
 * from the background: nothing of the app is visible, so the usual overlay exemption doesn't apply.
 * Alarm and calling apps get round this with a full-screen notification: the system itself opens
 * the page over the lock screen. This posts one, silent and invisible in practice, and removes it
 * as soon as the page is up.
 */
object ScreenOffLauncher {

    private const val CHANNEL = "screen_off_light"
    private const val ID = 4343
    /** Removed by itself if the page never opens (for example while Do Not Disturb holds it back). */
    private const val TIMEOUT_MS = 15_000L

    /** Whether Android lets the app open the screen-off page this way. */
    fun canLaunch(ctx: Context): Boolean {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        if (!nm.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= 34 && !nm.canUseFullScreenIntent()) return false
        // The user can switch off just this kind of notification in the app's notification settings.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            nm.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE
        ) return false
        return true
    }

    /** What's stopping it, if anything, so the check screen can send the user to the right switch. */
    enum class Block { None, Notifications, Channel, FullScreen }

    fun block(ctx: Context): Block {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return Block.Notifications
        if (!nm.areNotificationsEnabled()) return Block.Notifications
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            nm.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE
        ) return Block.Channel
        if (Build.VERSION.SDK_INT >= 34 && !nm.canUseFullScreenIntent()) return Block.FullScreen
        return Block.None
    }

    /** Opens the settings page that fixes [block]. */
    fun openFix(ctx: Context, block: Block) {
        val pkg = ctx.packageName
        val intents = when (block) {
            Block.FullScreen -> listOf(
                Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", android.net.Uri.parse("package:$pkg")),
            )
            Block.Channel -> listOf(
                Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, pkg)
                    .putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, CHANNEL),
            )
            else -> emptyList()
        } + listOf(
            Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, pkg),
            Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$pkg")),
        )
        for (i in intents) {
            try {
                ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Exception) {
            }
        }
    }

    /** Asks the system to open the screen-off page. Returns false if it isn't allowed. */
    @android.annotation.SuppressLint("MissingPermission") // checked in canLaunch()
    fun launch(ctx: Context): Boolean {
        val app = ctx.applicationContext
        if (!canLaunch(app)) return false
        val nm = app.getSystemService(NotificationManager::class.java)
        val t = AppLanguage.wrap(app)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Must be high importance for the full-screen intent, but makes no sound or buzz.
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, t.getString(R.string.screen_off_channel), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = t.getString(R.string.screen_off_channel_about)
                    setSound(null, null)
                    enableVibration(false)
                    enableLights(false)
                    setShowBadge(false)
                },
            )
        }
        val page = PendingIntent.getActivity(
            app, ID,
            Intent(app, LedActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
            ),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_dot)
            .setContentTitle(t.getString(R.string.screen_off_channel))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(TIMEOUT_MS)
            .setFullScreenIntent(page, true)
            .build()
        return try {
            nm.notify(ID, n)
            true
        } catch (_: Exception) {
            false
        }
    }

    /** The page is up (or no longer wanted): take the notification away. */
    fun done(ctx: Context) {
        try {
            ctx.getSystemService(NotificationManager::class.java).cancel(ID)
        } catch (_: Exception) {
        }
    }
}
