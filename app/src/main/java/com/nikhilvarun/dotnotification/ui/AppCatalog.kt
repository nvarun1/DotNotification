/*
 * Dot Notification
 * AppCatalog.kt: Loads the list of installed apps with their names, icons and logo colours.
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

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.nikhilvarun.dotnotification.data.LedPalette
import com.nikhilvarun.dotnotification.data.LogoColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The list of installed apps with their icons and logo colours.
 *
 * Loading means drawing every icon, which is the slow part, so it is spread over all CPU
 * cores and the result is kept for the life of the process. Reopening the app shows the
 * kept list at once; [load] with `refresh = true` rebuilds it to catch installs and removals.
 *
 * App names are always in the phone's language, as on the home screen, even when Dot
 * Notification itself is shown in another language (otherwise "Phone" turns into "Телефон").
 */
object AppCatalog {
    private const val TAG = "AppCatalog"
    private val mutex = Mutex()

    @Volatile
    var cached: List<AppItem>? = null
        private set

    /** The phone's languages when [cached] was built; names are rebuilt if these change. */
    private var cachedLocales: LocaleList? = null

    /**
     * The phone's own languages. From Android 13 a per-app language also changes what this
     * process sees as the "system" language, so ask LocaleManager for the real one there.
     */
    private fun phoneLocales(ctx: Context): LocaleList =
        if (Build.VERSION.SDK_INT >= 33) ctx.getSystemService(android.app.LocaleManager::class.java).systemLocales
        else Resources.getSystem().configuration.locales

    suspend fun load(context: Context, refresh: Boolean = false): List<AppItem> = mutex.withLock {
        cached?.takeIf { !refresh && cachedLocales == phoneLocales(context) }?.let { return it }
        val locales = phoneLocales(context)
        val started = SystemClock.elapsedRealtime()
        val apps = build(context.applicationContext)
        Log.d(TAG, "Loaded ${apps.size} apps in ${SystemClock.elapsedRealtime() - started} ms")
        cached = apps
        cachedLocales = locales
        apps
    }

    private suspend fun build(ctx: Context): List<AppItem> = withContext(Dispatchers.Default) {
        val pm = ctx.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val iconPx = (40 * ctx.resources.displayMetrics.density).toInt()
        val phoneConfig = Configuration(ctx.resources.configuration).apply { setLocales(phoneLocales(ctx)) }
        val infos = pm.queryIntentActivities(launcher, PackageManager.MATCH_ALL)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != ctx.packageName }

        val workers = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
        val chunk = (infos.size + workers - 1) / workers
        coroutineScope {
            infos.chunked(chunk.coerceAtLeast(1))
                .map { part -> async { part.map { toItem(pm, it, iconPx, phoneConfig) } } }
                .awaitAll()
                .flatten()
        }.sortedBy { it.label.lowercase() }
    }

    /** [info]'s name in the phone's language ([phoneConfig]), not the language Dot Notification is shown in. */
    private fun labelOf(pm: PackageManager, info: ApplicationInfo, phoneConfig: Configuration): String {
        info.nonLocalizedLabel?.let { return it.toString() }
        if (Build.VERSION.SDK_INT >= 33 && info.labelRes != 0) {
            try {
                return pm.getResourcesForApplication(info, phoneConfig).getText(info.labelRes).toString()
            } catch (_: Exception) {
                // Fall back to Android's own lookup below.
            }
        }
        return pm.getApplicationLabel(info).toString()
    }

    private fun toItem(pm: PackageManager, info: ApplicationInfo, iconPx: Int, phoneConfig: Configuration): AppItem {
        val bitmap = try {
            pm.getApplicationIcon(info).toBitmap(iconPx, iconPx)
        } catch (_: Exception) {
            null
        }
        return AppItem(
            pkg = info.packageName,
            label = labelOf(pm, info, phoneConfig),
            icon = bitmap?.asImageBitmap(),
            logoColor = bitmap?.let(LogoColor::of) ?: LedPalette.suggestedFor(info.packageName),
        )
    }
}
