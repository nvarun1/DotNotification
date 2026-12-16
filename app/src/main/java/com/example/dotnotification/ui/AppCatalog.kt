package com.example.dotnotification.ui

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.example.dotnotification.data.LedPalette
import com.example.dotnotification.data.LogoColor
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
 */
object AppCatalog {
    private const val TAG = "AppCatalog"
    private val mutex = Mutex()

    @Volatile
    var cached: List<AppItem>? = null
        private set

    suspend fun load(context: Context, refresh: Boolean = false): List<AppItem> = mutex.withLock {
        cached?.takeIf { !refresh }?.let { return it }
        val started = SystemClock.elapsedRealtime()
        val apps = build(context.applicationContext)
        Log.d(TAG, "Loaded ${apps.size} apps in ${SystemClock.elapsedRealtime() - started} ms")
        cached = apps
        apps
    }

    private suspend fun build(ctx: Context): List<AppItem> = withContext(Dispatchers.Default) {
        val pm = ctx.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val iconPx = (40 * ctx.resources.displayMetrics.density).toInt()
        val infos = pm.queryIntentActivities(launcher, PackageManager.MATCH_ALL)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != ctx.packageName }

        val workers = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
        val chunk = (infos.size + workers - 1) / workers
        coroutineScope {
            infos.chunked(chunk.coerceAtLeast(1))
                .map { part -> async { part.map { toItem(pm, it, iconPx) } } }
                .awaitAll()
                .flatten()
        }.sortedBy { it.label.lowercase() }
    }

    private fun toItem(pm: PackageManager, info: ApplicationInfo, iconPx: Int): AppItem {
        val bitmap = try {
            pm.getApplicationIcon(info).toBitmap(iconPx, iconPx)
        } catch (_: Exception) {
            null
        }
        return AppItem(
            pkg = info.packageName,
            label = pm.getApplicationLabel(info).toString(),
            icon = bitmap?.asImageBitmap(),
            logoColor = bitmap?.let(LogoColor::of) ?: LedPalette.suggestedFor(info.packageName),
        )
    }
}
