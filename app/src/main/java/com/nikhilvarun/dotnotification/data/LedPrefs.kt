/*
 * Dot Notification
 * LedPrefs.kt: Stores every setting: which apps light up, colours, blink, quiet hours and more.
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

import android.content.Context
import androidx.core.content.edit
import com.nikhilvarun.dotnotification.led.Blink

/** All user settings, stored in SharedPreferences. Safe to construct anywhere; it's cheap. */
class LedPrefs(context: Context) {
    private val appContext = context.applicationContext
    private val sp = appContext.getSharedPreferences("led_prefs", Context.MODE_PRIVATE)

    // ---- Bedtime and battery ----

    /** Keep the screen dark while the phone is in a pocket or face down (proximity sensor covered). */
    var pocketGuard: Boolean
        get() = sp.getBoolean(K_POCKET, true)
        set(v) = sp.edit { putBoolean(K_POCKET, v) }

    /**
     * First tap on the black screen shows which apps are waiting; the second dismisses. Off unless
     * chosen: by default one tap goes straight to the lock screen. (Stored under a new key, so the
     * old on-by-default value doesn't carry over.)
     */
    var peek: Boolean
        get() = sp.getBoolean(K_PEEK, false)
        set(v) = sp.edit { putBoolean(K_PEEK, v) }

    /** A green light on the screen-off page while charging; steady when full. Off unless turned on. */
    var chargingLight: Boolean
        get() = sp.getBoolean(K_CHARGING, false)
        set(v) = sp.edit { putBoolean(K_CHARGING, v) }

    /** A red double blink joins the screen-off light when the battery is low. */
    var lowBatteryDot: Boolean
        get() = sp.getBoolean(K_LOW_DOT, true)
        set(v) = sp.edit { putBoolean(K_LOW_DOT, v) }

    /** What the screen-off light does when the battery is low: [LOW_DIM], [LOW_PAUSE] or [LOW_NORMAL]. */
    var lowBatteryMode: String
        get() = sp.getString(K_LOW_MODE, LOW_DIM) ?: LOW_DIM
        set(v) = sp.edit { putString(K_LOW_MODE, v) }

    /** Hear about settings changed elsewhere (e.g. the Quick Settings tile). Keep a reference to [l]. */
    fun listen(l: android.content.SharedPreferences.OnSharedPreferenceChangeListener) = sp.registerOnSharedPreferenceChangeListener(l)
    fun unlisten(l: android.content.SharedPreferences.OnSharedPreferenceChangeListener) = sp.unregisterOnSharedPreferenceChangeListener(l)

    var masterEnabled: Boolean
        get() = sp.getBoolean(K_MASTER, true)
        set(v) = sp.edit { putBoolean(K_MASTER, v) }

    /** Show the dot as an overlay while the phone is unlocked and in use. */
    var showWhileUsing: Boolean
        get() = sp.getBoolean(K_WHILE_USING, true)
        set(v) = sp.edit { putBoolean(K_WHILE_USING, v) }

    /** Wake the screen to a black page with just the dot when the phone is idle. */
    var screenOffLight: Boolean
        get() = sp.getBoolean(K_SCREEN_OFF, true)
        set(v) = sp.edit { putBoolean(K_SCREEN_OFF, v) }

    /** Minutes before the screen-off light gives up (0 = keep going until seen or cleared). */
    var timeoutMinutes: Int
        get() = sp.getInt(K_TIMEOUT, 30)
        set(v) = sp.edit { putInt(K_TIMEOUT, v) }

    var dotSizeDp: Int
        get() = sp.getInt(K_SIZE, DEFAULT_SIZE_DP)
        set(v) = sp.edit { putInt(K_SIZE, v) }

    /** Horizontal offset of the dot centre from the middle of the screen, in dp. */
    var offsetXDp: Int
        get() = sp.getInt(K_X, DEFAULT_X_DP)
        set(v) = sp.edit { putInt(K_X, v) }

    /** Distance of the dot centre from the top edge of the screen, in dp. Starts in the middle of the status bar. */
    var offsetYDp: Int
        get() = sp.getInt(K_Y, defaultYDp)
        set(v) = sp.edit { putInt(K_Y, v) }

    /** Halfway down this phone's status bar, in dp (14 dp if the phone doesn't say how tall it is). */
    val defaultYDp: Int
        get() {
            val res = appContext.resources
            val id = res.getIdentifier("status_bar_height", "dimen", "android")
            if (id == 0) return 14
            val px = res.getDimensionPixelSize(id)
            return Math.round(px / res.displayMetrics.density / 2f).coerceAtLeast(1)
        }

    /** Screen brightness (percent) while the screen-off light is showing. */
    var screenOffBrightness: Int
        get() = sp.getInt(K_BRIGHTNESS, 20)
        set(v) = sp.edit { putInt(K_BRIGHTNESS, v) }

    /** Move the dot in a slow circle so the same pixels are never lit for long (burn-in protection). */
    var rotate: Boolean
        get() = sp.getBoolean(K_ROTATE, true)
        set(v) = sp.edit { putBoolean(K_ROTATE, v) }

    /** Radius of that circle, in dp. */
    var orbitDp: Int
        get() = sp.getInt(K_ORBIT, 6)
        set(v) = sp.edit { putInt(K_ORBIT, v) }

    /** The circle radius in dp to use now: 0 when rotation is off. */
    val activeOrbitDp: Int get() = if (rotate) orbitDp else 0

    /** With rotation on, hop to the mirrored spot on the other side of the screen on a timer. */
    var autoSwap: Boolean
        get() = sp.getBoolean(K_AUTO_SWAP, false)
        set(v) = sp.edit { putBoolean(K_AUTO_SWAP, v) }

    /** Minutes the dot stays on one side before hopping across. */
    var swapMinutes: Int
        get() = sp.getInt(K_SWAP_MIN, 5)
        set(v) = sp.edit { putInt(K_SWAP_MIN, v) }

    /**
     * How long the dot stays on each side, in ms, or 0 for no swapping. Swapping is part of
     * rotation, and a dot in the exact middle has no other side to go to.
     */
    val activeSwapMs: Long get() = if (rotate && autoSwap && offsetXDp != 0) swapMinutes * 60_000L else 0L

    /** "dot" beside the camera, or "ring" around the punch-hole camera. */
    var lightStyle: String
        get() = sp.getString(K_STYLE, STYLE_DOT) ?: STYLE_DOT
        set(v) = sp.edit { putString(K_STYLE, v) }

    val ringMode: Boolean get() = lightStyle == STYLE_RING



    /** Quiet hours: the screen-off light stays dark between these times. */
    var quietEnabled: Boolean
        get() = sp.getBoolean(K_QUIET, false)
        set(v) = sp.edit { putBoolean(K_QUIET, v) }

    /** Minutes after midnight. Default 23:00 to 07:00. */
    var quietStartMin: Int
        get() = sp.getInt(K_QUIET_START, 23 * 60)
        set(v) = sp.edit { putInt(K_QUIET_START, v) }

    var quietEndMin: Int
        get() = sp.getInt(K_QUIET_END, 7 * 60)
        set(v) = sp.edit { putInt(K_QUIET_END, v) }

    /** Also stay dark while Do Not Disturb is on. */
    var quietFollowDnd: Boolean
        get() = sp.getBoolean(K_QUIET_DND, false)
        set(v) = sp.edit { putBoolean(K_QUIET_DND, v) }

    /** The app version whose "What's new" the user has already seen (0 = none yet). */
    var whatsNewSeen: Long
        get() = sp.getLong(K_WHATS_NEW_SEEN, 0L)
        set(v) = sp.edit { putLong(K_WHATS_NEW_SEEN, v) }

    /** Set once the first-launch welcome has been finished or skipped. */
    var onboarded: Boolean
        get() = sp.getBoolean(K_ONBOARDED, false)
        set(v) = sp.edit { putBoolean(K_ONBOARDED, v) }

    /** The app's look, by theme id (see Skins). Null until the user picks one. */
    var skin: String?
        get() = sp.getString(K_SKIN, null)
        set(v) = sp.edit { putString(K_SKIN, v) }

    /** Follow the system's dark mode: [skinLight] in light mode, [skinDark] in dark mode. */
    var skinAuto: Boolean
        get() = sp.getBoolean(K_SKIN_AUTO, false)
        set(v) = sp.edit { putBoolean(K_SKIN_AUTO, v) }

    var skinLight: String?
        get() = sp.getString(K_SKIN_LIGHT, null)
        set(v) = sp.edit { putString(K_SKIN_LIGHT, v) }

    var skinDark: String?
        get() = sp.getString(K_SKIN_DARK, null)
        set(v) = sp.edit { putString(K_SKIN_DARK, v) }

    /** The user's own theme from the theme maker, as JSON (see CustomSkin). */
    var customSkin: String?
        get() = sp.getString(K_CUSTOM_SKIN, null)
        set(v) = sp.edit { putString(K_CUSTOM_SKIN, v) }

    /** A light tap when flipping a switch or picking an option. */
    var haptics: Boolean
        get() = sp.getBoolean(K_HAPTICS, true)
        set(v) = sp.edit { putBoolean(K_HAPTICS, v) }

    /** How firm the taps are: 0 light, 1 medium, 2 strong (the default). */
    var hapticStrength: Int
        get() = sp.getInt(K_HAPTIC_STRENGTH, 2).coerceIn(0, 2)
        set(v) = sp.edit { putInt(K_HAPTIC_STRENGTH, v.coerceIn(0, 2)) }

    /** The sky chosen with "Pick one", by name. */
    var skyPick: String?
        get() = sp.getString(K_SKY_PICK, null)
        set(v) = sp.edit { putString(K_SKY_PICK, v) }

    /** Background sky effect: off, the season, or live weather (opt-in, the only use of the internet). */
    var skyMode: String?
        get() = sp.getString(K_SKY_MODE, null)
        set(v) = sp.edit { putString(K_SKY_MODE, v) }

    /** The last live weather, kept so the app opens with it and refreshes only now and then. */
    var weatherSky: String?
        get() = sp.getString(K_WEATHER_SKY, null)
        set(v) = sp.edit { putString(K_WEATHER_SKY, v) }

    /**
     * When the app last received any notification (just the time, nothing about it), so the check
     * screen can tell whether it is still running. Written at most every few minutes.
     */
    val lastHeardAt: Long get() = sp.getLong(K_LAST_HEARD, 0L)

    fun noteHeard() {
        val now = System.currentTimeMillis()
        if (now - lastHeardAt > 5 * 60_000L) sp.edit { putLong(K_LAST_HEARD, now) }
    }

    /** Brand steps the user has marked as done on the check screen. */
    fun stepDone(id: String) = sp.getBoolean(STEP_PREFIX + id, false)
    fun setStepDone(id: String, done: Boolean) = sp.edit { if (done) putBoolean(STEP_PREFIX + id, true) else remove(STEP_PREFIX + id) }

    /** Festival skies on their days (Diwali, Holi, Navratri, Eid, Christmas). On unless turned off. */
    var festivals: Boolean
        get() = sp.getBoolean(K_FESTIVALS, true)
        set(v) = sp.edit { putBoolean(K_FESTIVALS, v) }

    var weatherAt: Long
        get() = sp.getLong(K_WEATHER_AT, 0L)
        set(v) = sp.edit { putLong(K_WEATHER_AT, v) }

    fun colorOf(pkg: String): Int? =
        if (sp.contains(COLOR_PREFIX + pkg)) sp.getInt(COLOR_PREFIX + pkg, 0) else null

    /** Pass null to turn the light off for this app. Picking a fixed colour stops logo matching. */
    fun setColor(pkg: String, color: Int?) = sp.edit {
        if (color == null) {
            remove(COLOR_PREFIX + pkg)
            remove(PRIORITY_PREFIX + pkg) // no light, so nothing to put first
            remove(BLINK_PREFIX + pkg)
        } else {
            putInt(COLOR_PREFIX + pkg, color)
        }
        remove(LOGO_PREFIX + pkg)
    }

    /** How this app's light blinks (Pulse unless the user chose another pattern). */
    fun blinkOf(pkg: String): Blink = Blink.byId(sp.getString(BLINK_PREFIX + pkg, null))

    fun setBlink(pkg: String, blink: Blink) = sp.edit {
        if (blink == Blink.Pulse) remove(BLINK_PREFIX + pkg) else putString(BLINK_PREFIX + pkg, blink.id)
    }

    /** Apps with a pattern other than the default pulse. */
    fun appBlinks(): Map<String, Blink> = sp.all.mapNotNull { (k, v) ->
        if (k.startsWith(BLINK_PREFIX) && v is String) k.removePrefix(BLINK_PREFIX) to Blink.byId(v) else null
    }.toMap()

    /** Priority apps always show first when several colours take turns on the dot. */
    fun setPriority(pkg: String, on: Boolean) = sp.edit {
        if (on) putBoolean(PRIORITY_PREFIX + pkg, true) else remove(PRIORITY_PREFIX + pkg)
    }

    fun priorityApps(): Set<String> = sp.all.keys
        .filter { it.startsWith(PRIORITY_PREFIX) }
        .map { it.removePrefix(PRIORITY_PREFIX) }
        .toSet()

    /** Light this app with the colour taken from its logo (stored so the light needs no icon work). */
    fun setLogoColor(pkg: String, color: Int) = sp.edit {
        putInt(COLOR_PREFIX + pkg, color)
        putBoolean(LOGO_PREFIX + pkg, true)
    }

    /** Apps whose light follows their logo colour. */
    fun logoApps(): Set<String> = sp.all.keys
        .filter { it.startsWith(LOGO_PREFIX) }
        .map { it.removePrefix(LOGO_PREFIX) }
        .toSet()

    fun appColors(): Map<String, Int> = sp.all.mapNotNull { (k, v) ->
        if (k.startsWith(COLOR_PREFIX) && v is Int) k.removePrefix(COLOR_PREFIX) to v else null
    }.toMap()

    companion object {
        const val COLOR_PREFIX = "color:"
        const val LOGO_PREFIX = "logo:"
        const val PRIORITY_PREFIX = "prio:"
        const val BLINK_PREFIX = "blink:"
        const val K_MASTER = "master"
        const val K_WHILE_USING = "while_using"
        const val K_SCREEN_OFF = "screen_off"
        const val K_TIMEOUT = "timeout_min"
        /** Out of the box: an 8 dp dot, 30 dp right of the middle, halfway down the status bar. */
        const val DEFAULT_SIZE_DP = 8
        const val DEFAULT_X_DP = 30
        const val K_SIZE = "dot_size"
        const val K_X = "offset_x"
        const val K_Y = "offset_y"
        const val K_BRIGHTNESS = "brightness"
        const val K_ONBOARDED = "onboarded"
        const val K_WHATS_NEW_SEEN = "whats_new_seen"
        const val K_SKIN = "skin"
        const val K_SKIN_AUTO = "skin_auto"
        const val K_SKIN_LIGHT = "skin_light"
        const val K_SKIN_DARK = "skin_dark"
        const val K_CUSTOM_SKIN = "custom_skin"
        const val K_HAPTICS = "haptics"
        const val K_HAPTIC_STRENGTH = "haptic_strength"
        const val K_SKY_PICK = "sky_pick"
        const val K_ROTATE = "rotate"
        const val K_AUTO_SWAP = "auto_swap"
        const val K_SWAP_MIN = "swap_min"
        const val K_ORBIT = "orbit_dp"
        const val K_STYLE = "light_style"
        const val STYLE_DOT = "dot"
        const val STYLE_RING = "ring"
        const val K_QUIET = "quiet_on"
        const val K_QUIET_START = "quiet_start"
        const val K_QUIET_END = "quiet_end"
        const val K_QUIET_DND = "quiet_dnd"
        const val K_SKY_MODE = "sky_mode"
        const val K_WEATHER_SKY = "weather_sky"
        const val K_WEATHER_AT = "weather_at"
        const val K_FESTIVALS = "festivals"
        const val K_LAST_HEARD = "last_heard"
        const val K_POCKET = "pocket_guard"
        const val K_PEEK = "peek_opt_in"
        const val K_CHARGING = "charging_light"
        const val K_LOW_DOT = "low_battery_dot"
        const val K_LOW_MODE = "low_battery_mode"
        const val LOW_DIM = "dim"
        const val LOW_PAUSE = "pause"
        const val LOW_NORMAL = "normal"
        const val STEP_PREFIX = "step:"
    }
}
