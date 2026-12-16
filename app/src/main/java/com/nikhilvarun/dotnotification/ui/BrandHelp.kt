/*
 * Dot Notification
 * BrandHelp.kt: Step-by-step help for each phone brand's battery and background settings.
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

import android.content.ComponentName
import com.nikhilvarun.dotnotification.R
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Extra steps some phone makers need before an app can run in the background. Android can't
 * report these switches to apps, so each step opens the right page (as close as this phone
 * allows) and the user ticks it off once done.
 *
 * Settings pages move between versions of each maker's software, so every step lists several
 * pages to try in order and always ends at the app's own page in Android settings.
 */
data class BrandStep(
    val id: String,
    val title: String,
    val how: String,
    /** Pages to try in order; empty means there's nothing to open (e.g. a gesture). */
    val pages: List<Intent> = emptyList(),
)

data class Brand(
    /** Shown as "For your <name> phone". */
    val name: String,
    /** The maker's own name for its software, for the intro line. */
    val software: String,
    val steps: List<BrandStep>,
    /** The page about this maker on dontkillmyapp.com, a long-running guide to these settings. */
    val guide: String,
)

object BrandHelp {

    /** The steps for this phone, or null when the maker needs nothing beyond the checks (e.g. Pixel). */
    fun forThisPhone(ctx: Context): Brand? {
        val maker = (Build.MANUFACTURER + " " + Build.BRAND).lowercase()
        val app = appDetails(ctx)
        fun page(pkg: String, cls: String) = Intent().setComponent(ComponentName(pkg, cls))
        val recents = BrandStep(
            "lock_recents",
            ctx.getString(R.string.step_lock_recents_title),
            ctx.getString(R.string.step_lock_recents_how),
        )
        return when {
            listOf("oneplus", "oppo", "realme").any { it in maker } -> Brand(
                name = when {
                    "oneplus" in maker -> "OnePlus"
                    "realme" in maker -> "Realme"
                    else -> "Oppo"
                },
                // OnePlus phones sold outside China run OxygenOS; Realme has its own name for the same base.
                software = when {
                    "oneplus" in maker -> "OxygenOS"
                    "realme" in maker -> "Realme UI"
                    else -> "ColorOS"
                },
                guide = if ("oneplus" in maker) "oneplus" else if ("realme" in maker) "realme" else "oppo",
                steps = listOf(
                    BrandStep(
                        "background",
                        ctx.getString(R.string.step_background_title),
                        ctx.getString(R.string.step_background_how),
                        listOf(app),
                    ),
                    BrandStep(
                        "auto_launch",
                        ctx.getString(R.string.step_auto_launch_title),
                        ctx.getString(R.string.step_auto_launch_how),
                        listOf(
                            page("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
                            page("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
                            page("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
                            app,
                        ),
                    ),
                    BrandStep(
                        "popups",
                        ctx.getString(R.string.step_popups_title),
                        ctx.getString(R.string.step_popups_how),
                        listOf(app),
                    ),
                    recents,
                ),
            )
            listOf("xiaomi", "redmi", "poco").any { it in maker } -> Brand(
                name = if ("poco" in maker) "POCO" else if ("redmi" in maker) "Redmi" else "Xiaomi",
                software = "HyperOS / MIUI",
                guide = "xiaomi",
                steps = listOf(
                    BrandStep(
                        "autostart",
                        ctx.getString(R.string.step_autostart_title),
                        ctx.getString(R.string.step_autostart_how),
                        listOf(
                            page("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
                            app,
                        ),
                    ),
                    BrandStep(
                        "battery_saver",
                        ctx.getString(R.string.step_battery_saver_title),
                        ctx.getString(R.string.step_battery_saver_how),
                        listOf(app),
                    ),
                    BrandStep(
                        "popups",
                        ctx.getString(R.string.step_popups_2_title),
                        ctx.getString(R.string.step_popups_2_how),
                        listOf(
                            Intent("miui.intent.action.APP_PERM_EDITOR")
                                .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                                .putExtra("extra_pkgname", ctx.packageName),
                            app,
                        ),
                    ),
                    recents,
                ),
            )
            listOf("vivo", "iqoo").any { it in maker } -> Brand(
                name = if ("iqoo" in maker) "iQOO" else "Vivo",
                software = "Funtouch OS / OriginOS",
                guide = "vivo",
                steps = listOf(
                    BrandStep(
                        "background",
                        ctx.getString(R.string.step_background_2_title),
                        ctx.getString(R.string.step_background_2_how),
                        listOf(
                            page("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
                            page("com.vivo.abe", "com.vivo.applicationbehaviorengine.ui.ExcessivePowerManagerActivity"),
                            app,
                        ),
                    ),
                    BrandStep(
                        "autostart",
                        ctx.getString(R.string.step_autostart_2_title),
                        ctx.getString(R.string.step_autostart_2_how),
                        listOf(
                            page("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
                            page("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
                            app,
                        ),
                    ),
                    BrandStep(
                        "popups",
                        ctx.getString(R.string.step_popups_3_title),
                        ctx.getString(R.string.step_popups_3_how),
                        listOf(app),
                    ),
                    recents,
                ),
            )
            "samsung" in maker -> Brand(
                name = "Samsung",
                software = "One UI",
                guide = "samsung",
                steps = listOf(
                    BrandStep(
                        "never_sleeping",
                        ctx.getString(R.string.step_never_sleeping_title),
                        ctx.getString(R.string.step_never_sleeping_how),
                        listOf(
                            page("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
                            page("com.samsung.android.sm", "com.samsung.android.sm.battery.ui.BatteryActivity"),
                            app,
                        ),
                    ),
                    BrandStep(
                        "unused_sleep",
                        ctx.getString(R.string.step_unused_sleep_title),
                        ctx.getString(R.string.step_unused_sleep_how),
                        listOf(
                            page("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
                            app,
                        ),
                    ),
                ),
            )
            listOf("huawei", "honor").any { it in maker } -> Brand(
                name = if ("honor" in maker) "Honor" else "Huawei",
                software = "EMUI / MagicOS",
                guide = if ("honor" in maker) "honor" else "huawei",
                steps = listOf(
                    BrandStep(
                        "app_launch",
                        ctx.getString(R.string.step_app_launch_title),
                        ctx.getString(R.string.step_app_launch_how),
                        listOf(
                            page("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
                            page("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"),
                            app,
                        ),
                    ),
                    recents,
                ),
            )
            listOf("motorola", "asus", "nothing", "tecno", "infinix", "itel", "lenovo", "nokia", "hmd", "lava", "micromax")
                .any { it in maker } -> Brand(
                name = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
                software = "",
                guide = "", // not every maker has a page there; the home page covers them all
                steps = listOf(
                    BrandStep(
                        "background",
                        ctx.getString(R.string.step_background_3_title),
                        ctx.getString(R.string.step_background_3_how),
                        listOf(app),
                    ),
                    recents,
                ),
            )
            else -> null
        }
    }

    fun appDetails(ctx: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))

    /** Opens the first page this phone has. */
    fun open(ctx: Context, pages: List<Intent>) {
        for (intent in pages) {
            try {
                ctx.startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Exception) {
            }
        }
    }
}
