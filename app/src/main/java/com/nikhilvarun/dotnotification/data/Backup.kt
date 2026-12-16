/*
 * Dot Notification
 * Backup.kt: Saving all colours and settings to a file and restoring them.
 *
 * Author:    Nikhil Kumar Varun
 * GitHub:    https://github.com/nvarun1
 * LinkedIn:  https://www.linkedin.com/in/nikhil-kumar-varun/
 * Created:   2026
 *
 * Copyright (c) 2026 Nikhil Kumar Varun. All rights reserved.
 * Made with love in India.
 */

package com.nikhilvarun.dotnotification.data

import com.nikhilvarun.dotnotification.R
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.edit
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Back up and restore: all your choices (app colours, blink patterns, priority apps, light
 * settings, quiet hours, theme and sky) saved to a small JSON file you keep wherever you like,
 * and read back on this or another phone. No internet, no account.
 *
 * Each app is matched by its package (its unique id on every phone). On restore, only apps
 * installed on this phone are set up; the others are skipped and listed by name, which the
 * backup keeps for that reason.
 *
 * Left out on purpose: things that belong to one phone or one moment (the last weather, when a
 * notification last arrived, the steps ticked for this phone's maker, whether the welcome was seen).
 */
object Backup {

    private const val FORMAT = "dot-notification-backup"
    private const val VERSION = 1

    /** Keys that describe this phone or this moment, not the user's choices. */
    private val skipKeys = setOf(
        LedPrefs.K_LAST_HEARD, LedPrefs.K_WEATHER_SKY, LedPrefs.K_WEATHER_AT, LedPrefs.K_ONBOARDED,
    )
    private val skipPrefixes = listOf(LedPrefs.STEP_PREFIX, "ring_fit")

    private fun keep(key: String) = key !in skipKeys && skipPrefixes.none { key.startsWith(it) }

    /** Settings that belong to one app: colour, logo matching, priority and blink pattern. */
    private val appPrefixes = listOf(LedPrefs.COLOR_PREFIX, LedPrefs.LOGO_PREFIX, LedPrefs.PRIORITY_PREFIX, LedPrefs.BLINK_PREFIX)

    /** The app a setting belongs to, or null for a general setting. */
    private fun appOf(key: String) = appPrefixes.firstOrNull { key.startsWith(it) }?.let { key.removePrefix(it) }

    fun fileName(): String =
        "dot-notification-backup-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".json"

    /**
     * Write a backup into the app's own cache, to be shared through the share sheet. Older
     * shared copies are removed first, so only the latest stays on the phone.
     */
    fun exportToCache(ctx: Context): java.io.File {
        val dir = java.io.File(ctx.cacheDir, "backups").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = java.io.File(dir, fileName())
        export(ctx, Uri.fromFile(file))
        return file
    }

    /** What a restore did, for the message shown afterwards. */
    data class Restored(val apps: Int, val skipped: List<String>)

    /** Write every choice to [uri]. Returns the number of apps with a light, or throws. */
    fun export(ctx: Context, uri: Uri): Int {
        val sp = prefs(ctx)
        val values = JSONObject()
        for ((k, v) in sp.all) {
            if (!keep(k) || v == null) continue
            val (type, value) = when (v) {
                is Boolean -> "bool" to v
                is Int -> "int" to v
                is Long -> "long" to v
                is Float -> "float" to v.toDouble()
                is String -> "string" to v
                else -> continue // string sets aren't used
            }
            values.put(k, JSONObject().put("t", type).put("v", value))
        }
        // App names, to say which apps were skipped when restoring on a phone without them.
        val names = JSONObject()
        sp.all.keys.mapNotNull { k -> if (k.startsWith(LedPrefs.COLOR_PREFIX)) appOf(k) else null }.forEach { pkg ->
            names.put(pkg, label(ctx, pkg) ?: pkg)
        }
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("exportedAt", System.currentTimeMillis())
            .put("apps", names)
            .put("settings", values)
        ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(root.toString(2).toByteArray()) }
            ?: error("Couldn't open the file")
        return sp.all.keys.count { it.startsWith(LedPrefs.COLOR_PREFIX) }
    }

    /**
     * Replace every choice with the ones in [uri]. The file is fully read and checked before
     * anything changes, so a wrong or damaged file leaves the settings as they were.
     */
    fun restore(ctx: Context, uri: Uri): Restored {
        val text = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: error("Couldn't open the file")
        val root = try { JSONObject(text) } catch (_: Exception) { throw BadFile(com.nikhilvarun.dotnotification.data.AppLanguage.wrap(ctx).getString(R.string.backup_not_ours)) }
        if (root.optString("format") != FORMAT) throw BadFile(com.nikhilvarun.dotnotification.data.AppLanguage.wrap(ctx).getString(R.string.backup_not_ours))
        if (root.optInt("version") > VERSION) throw BadFile(com.nikhilvarun.dotnotification.data.AppLanguage.wrap(ctx).getString(R.string.backup_newer))
        val values = root.optJSONObject("settings") ?: throw BadFile(com.nikhilvarun.dotnotification.data.AppLanguage.wrap(ctx).getString(R.string.backup_empty))

        // Read everything first. App settings only for apps on this phone; the rest are skipped.
        val names = root.optJSONObject("apps")
        val installedCache = HashMap<String, Boolean>()
        val skippedApps = sortedSetOf<String>()
        val parsed = mutableListOf<Pair<String, Any>>()
        for (k in values.keys()) {
            if (!keep(k)) continue
            val pkg = appOf(k)
            if (pkg != null && !installedCache.getOrPut(pkg) { installed(ctx, pkg) }) {
                skippedApps += pkg
                continue
            }
            val e = values.optJSONObject(k) ?: continue
            val v: Any = when (e.optString("t")) {
                "bool" -> e.optBoolean("v")
                "int" -> e.optInt("v")
                "long" -> e.optLong("v")
                "float" -> e.optDouble("v").toFloat()
                "string" -> e.optString("v")
                else -> continue
            }
            parsed += k to v
        }

        // Then swap the user's choices in one go, keeping this phone's own values.
        val sp = prefs(ctx)
        sp.edit(commit = true) {
            sp.all.keys.filter(::keep).forEach { remove(it) }
            for ((k, v) in parsed) when (v) {
                is Boolean -> putBoolean(k, v)
                is Int -> putInt(k, v)
                is Long -> putLong(k, v)
                is Float -> putFloat(k, v)
                is String -> putString(k, v)
            }
        }
        val apps = parsed.count { it.first.startsWith(LedPrefs.COLOR_PREFIX) }
        // Only apps that had a light count as skipped (not, say, a leftover pattern setting).
        val skipped = skippedApps.filter { values.has(LedPrefs.COLOR_PREFIX + it) }
            .map { names?.optString(it)?.takeIf(String::isNotBlank) ?: it }
            .sortedBy { it.lowercase() }
        return Restored(apps, skipped)
    }

    class BadFile(message: String) : Exception(message)

    private fun label(ctx: Context, pkg: String): String? = try {
        val pm = ctx.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private fun installed(ctx: Context, pkg: String) = try {
        ctx.packageManager.getApplicationInfo(pkg, 0); true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences("led_prefs", Context.MODE_PRIVATE)
}
