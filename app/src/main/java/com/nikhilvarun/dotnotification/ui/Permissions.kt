/*
 * Dot Notification
 * Permissions.kt: Checks and asks for the permissions the app needs.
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

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.nikhilvarun.dotnotification.led.LedNotificationListener

data class PermissionState(
    val notificationAccess: Boolean = false,
    val overlay: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    /** Approximate location: only used by the optional live weather effect. */
    val location: Boolean = false,
    /** Whether the screen-off light can open over the lock screen (notifications and full-screen allowed). */
    val screenOffBlock: com.nikhilvarun.dotnotification.led.ScreenOffLauncher.Block = com.nikhilvarun.dotnotification.led.ScreenOffLauncher.Block.None,
) {
    val essentialsGranted get() = notificationAccess && overlay
}

object Permissions {
    fun read(ctx: Context) = PermissionState(
        notificationAccess = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName),
        overlay = Settings.canDrawOverlays(ctx),
        batteryUnrestricted = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName),
        location = com.nikhilvarun.dotnotification.data.LiveWeather.hasLocationPermission(ctx),
        screenOffBlock = com.nikhilvarun.dotnotification.led.ScreenOffLauncher.block(ctx),
    )

    /** The app's own page in Android settings, where location can be turned off again. */
    fun openAppDetails(ctx: Context) = start(
        ctx,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
    )

    fun openNotificationAccess(ctx: Context) {
        val general = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                ComponentName(ctx, LedNotificationListener::class.java).flattenToString(),
            )
            start(ctx, detail, general)
        } else {
            start(ctx, general)
        }
    }

    fun openOverlay(ctx: Context) = start(
        ctx,
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")),
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
    )

    @SuppressLint("BatteryLife")
    fun openBattery(ctx: Context) = start(
        ctx,
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")),
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
    )

    private fun start(ctx: Context, vararg intents: Intent) {
        for (intent in intents) {
            try {
                ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Exception) {
            }
        }
    }
}
