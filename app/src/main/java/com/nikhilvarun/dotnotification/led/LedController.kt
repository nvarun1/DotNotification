/*
 * Dot Notification
 * LedController.kt: The heart of the app: decides when the light turns on, off and which colours it shows.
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

import android.annotation.SuppressLint
import android.app.Notification
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.view.Display
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.view.Gravity
import android.view.WindowManager
import com.nikhilvarun.dotnotification.data.LedPrefs

/**
 * The brain of the app. Tracks which notifications are waiting to be seen and decides
 * how to show them:
 *  - phone in use  -> a small glowing dot drawn over other apps (overlay window)
 *  - screen off    -> wakes the screen to a black page with only the dot ([LedActivity])
 *
 * A notification counts as "unseen" until the user unlocks the phone, dismisses the
 * screen-off light, or clears the notification. Everything runs on the main thread.
 */
@SuppressLint("StaticFieldLeak") // only ever holds the application context
object LedController {

    private data class Entry(val pkg: String, val alertAt: Long)

    private lateinit var app: Context
    private val main = Handler(Looper.getMainLooper())

    /** Clearable notifications currently in the shade, keyed by notification key. */
    private val entries = LinkedHashMap<String, Entry>()
    /** Notifications that alerted before this moment have been seen. */
    private var seenAt = 0L

    var isListenerConnected = false
        private set

    private var overlay: DotView? = null
    private var forceOverlay = false
    private var previewLights: List<Light>? = null
    private var ledActivity: LedActivity? = null

    private val endPreview = Runnable { previewLights = null; render() }

    /** The phone was in a pocket or face down when the light wanted to show: show it once uncovered. */
    private var waitingForPocket = false
    /**
     * The charging light was tapped away to see the lock screen. Only for while the screen stays on:
     * the next time it goes off, the charging light comes back (it shows whenever the phone is
     * plugged in and the screen is off, like the LED on older phones).
     */
    private var chargingDismissed = false
    private var pocket: Pocket? = null
    private val hideInPocket = Runnable {
        if (pocket?.covered == true && ledActivity != null) {
            waitingForPocket = true
            ledActivity?.finishQuietly()
        }
    }
    private val endForceOverlay = Runnable { forceOverlay = false; render() }

    /** When to try starting the screen-off page: once the overlay is drawn, then retries. */
    private val START_DELAYS_MS = longArrayOf(350, 700, 1200)
    private const val TAG = "LedController"

    private const val CHARGING_GREEN = 0xFF2FFF7D.toInt()
    private const val LOW_RED = 0xFFFF3B30.toInt()

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        pocket = Pocket(app) { covered -> onPocketChanged(covered) }
        // The camera moves to another edge when the phone turns, and the ring must follow it.
        app.getSystemService(DisplayManager::class.java)?.registerDisplayListener(
            object : DisplayManager.DisplayListener {
                override fun onDisplayAdded(displayId: Int) {}
                override fun onDisplayRemoved(displayId: Int) {}
                override fun onDisplayChanged(displayId: Int) {
                    if (displayId == Display.DEFAULT_DISPLAY && overlay != null && prefs.ringMode) render()
                }
            },
            main,
        )
    }

    private val prefs get() = LedPrefs(app)

    // ---- Events from the notification listener ----

    fun onListenerConnected(active: List<StatusBarNotification>) {
        isListenerConnected = true
        // Alarms don't survive a restart; the listener reconnects after one, so set them again.
        QuietHours.scheduleEnd(app)
        entries.clear()
        // Whatever is already in the shade when we (re)connect counts as seen.
        seenAt = System.currentTimeMillis()
        active.filter(::isRelevant).sortedBy { it.postTime }.forEach {
            entries[it.key] = Entry(it.packageName, it.postTime)
        }
        render()
    }

    fun onListenerDisconnected() {
        isListenerConnected = false
        entries.clear()
        render()
    }

    fun onPosted(sbn: StatusBarNotification) {
        // Proof of life for the check screen: any notification at all shows the listener is running.
        prefs.noteHeard()
        if (sbn.packageName == app.packageName && sbn.tag == TestLight.TAG) TestLight.heard()
        if (!isRelevant(sbn)) {
            if (entries.remove(sbn.key) != null) render()
            return
        }
        val existing = entries.remove(sbn.key)
        val onlyAlertOnce = sbn.notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0
        // An update to an existing notification (e.g. a new chat message) re-alerts
        // unless the app explicitly asked to alert only once.
        val alertAt = if (existing == null || !onlyAlertOnce) System.currentTimeMillis() else existing.alertAt
        entries[sbn.key] = Entry(sbn.packageName, alertAt)

        val p = prefs
        val isNewAlert = alertAt > seenAt && p.masterEnabled && lightOf(sbn.packageName, p) != null
        if (isNewAlert && mayShowScreenOff(p)) launchLed()
        render()
    }

    fun onRemoved(key: String) {
        if (entries.remove(key) != null) render()
    }

    fun onScreenOff() {
        val led = ledActivity
        if (led != null) {
            // The user pressed power while the light was showing: the notifications count as seen.
            markSeen()
            led.finish()
        }
        // The screen is off: light up for unseen notifications, or for charging. The charging
        // light always comes back here, even after being tapped or pressed away.
        main.postDelayed({
            chargingDismissed = false
            if (ledActivity == null && shouldGlow()) launchLed()
        }, 1000)
    }

    fun onUserPresent() {
        ScreenOffLauncher.done(app)
        markSeen()
        ledActivity?.finish()
        // Unlocked: the charging light may show again next time the screen goes off.
        chargingDismissed = false
        waitingForPocket = false
        render()
    }

    /** Charger plugged in or out. */
    fun onPowerChanged(connected: Boolean) {
        if (!::app.isInitialized) return
        if (connected) chargingDismissed = false
        if (connected && ledActivity == null && prefs.chargingLight && shouldGlow()) launchLed() else render()
    }

    /** The proximity sensor changed while the screen-off light was showing or waiting. */
    private fun onPocketChanged(covered: Boolean) {
        main.removeCallbacks(hideInPocket)
        if (covered) {
            // A hand passing over the screen isn't a pocket: wait a moment before going dark.
            if (ledActivity != null) main.postDelayed(hideInPocket, 1500)
        } else if (waitingForPocket) {
            waitingForPocket = false
            if (ledActivity == null && shouldGlow()) showLedNow() else render()
        }
    }

    /**
     * Quiet hours or Do Not Disturb changed. Going quiet turns the screen-off light off (without
     * marking anything as seen); ending it lights up for whatever arrived meanwhile.
     */
    fun onQuietChanged() {
        if (!::app.isInitialized) return
        val p = prefs
        if (QuietHours.isQuiet(app, p)) {
            ledActivity?.finishQuietly()
        } else if (ledActivity == null && shouldGlow()) {
            launchLed()
        }
        render()
    }

    // ---- Calls from the UI and LedActivity ----

    fun markSeen() {
        seenAt = System.currentTimeMillis()
        chargingDismissed = true
        render()
    }

    /**
     * The screen-off light's time limit ran out: the notifications count as seen, but while the
     * phone is charging the page stays on with just the charging light.
     */
    internal fun timedOut(activity: LedActivity) {
        seenAt = System.currentTimeMillis()
        if (chargingShows()) render() else activity.finish()
    }

    private fun chargingShows(p: LedPrefs = prefs): Boolean =
        p.chargingLight && !chargingDismissed && BatteryState.read(app).charging

    /** Settings changed: redraw with the new values. */
    fun refresh() = render()

    /** Show the dot for a few seconds so the user can see its colour, size and position. */
    fun preview(lights: List<Light>) {
        previewLights = lights
        main.removeCallbacks(endPreview)
        main.postDelayed(endPreview, 5000)
        render()
    }

    internal fun ledStarted(activity: LedActivity) {
        ledActivity = activity
        if (prefs.pocketGuard) pocket?.start()
        forceOverlay = false
        main.removeCallbacks(endForceOverlay)
        main.removeCallbacks(tryStartLed)
        ScreenOffLauncher.done(app)
        render()
    }

    internal fun ledStopped(activity: LedActivity) {
        if (ledActivity === activity) ledActivity = null
        ScreenOffLauncher.done(app)
        render()
    }

    // ---- Internals ----

    /** Notifications that can light up: clearable ones from other apps, and the app's own test light. */
    private fun isRelevant(sbn: StatusBarNotification) =
        (sbn.packageName != app.packageName || sbn.tag == TestLight.TAG) && sbn.isClearable && !sbn.isOngoing

    private fun isInteractive() = app.getSystemService(PowerManager::class.java).isInteractive

    /** An app's light, or for the test light the user's first colour (or the default green). */
    private fun lightOf(pkg: String, p: LedPrefs): Light? {
        if (pkg == app.packageName) return Light(p.appColors().values.firstOrNull() ?: com.nikhilvarun.dotnotification.data.LedPalette.default)
        return p.colorOf(pkg)?.let { Light(it, p.blinkOf(pkg)) }
    }

    /**
     * What the black screen-off page shows: the apps waiting to be seen, then the charging light
     * (green; steady when full) and the low-battery light (red double blink) when they're on.
     */
    private fun screenOffLights(p: LedPrefs = prefs): List<Light> {
        val apps = unseenColors()
        if (!p.chargingLight && !p.lowBatteryDot) return apps
        val b = BatteryState.read(app)
        val extra = mutableListOf<Light>()
        if (p.chargingLight && b.charging && !chargingDismissed) extra += Light(CHARGING_GREEN, if (b.full) Blink.Steady else Blink.Pulse)
        if (p.lowBatteryDot && b.low) extra += Light(LOW_RED, Blink.Double)
        return apps + extra
    }

    /** Apps waiting to be seen, in the order their lights show: for tap to peek. */
    internal fun waitingApps(): List<String> {
        val priority = prefs.priorityApps()
        return entries.values.filter { it.alertAt > seenAt && it.pkg != app.packageName }
            .sortedWith(compareByDescending<Entry> { it.pkg in priority }.thenByDescending { it.alertAt })
            .map { it.pkg }.distinct()
            .filter { prefs.colorOf(it) != null }
    }

    /** The screen-off light may show at all right now (screen off, allowed, not quiet, battery). */
    private fun mayShowScreenOff(p: LedPrefs = prefs) = !isInteractive() && screenOffAllowed(p)

    /** The settings, quiet hours and battery allow the screen-off light (whatever the screen is doing). */
    private fun screenOffAllowed(p: LedPrefs): Boolean {
        if (!p.masterEnabled || !p.screenOffLight || QuietHours.isQuiet(app, p)) return false
        if (p.lowBatteryMode == LedPrefs.LOW_PAUSE && BatteryState.read(app).low) return false
        return true
    }

    /**
     * There's something to glow for, and it may show. The low-battery dot alone doesn't wake the
     * screen (that would use the little battery left); it only joins a light that's showing anyway.
     */
    private fun shouldGlow(p: LedPrefs = prefs): Boolean {
        if (!mayShowScreenOff(p)) return false
        if (unseenColors().isNotEmpty()) return true
        val b = BatteryState.read(app)
        return p.chargingLight && b.charging && !chargingDismissed
    }

    private fun unseenColors(): List<Light> {
        val p = prefs
        if (!p.masterEnabled) return emptyList()
        val priority = p.priorityApps()
        // Priority apps first (newest first among them), then everything else, newest first.
        return entries.values
            .filter { it.alertAt > seenAt }
            .sortedWith(compareByDescending<Entry> { it.pkg in priority }.thenByDescending { it.alertAt })
            .mapNotNull { e -> lightOf(e.pkg, p) }
            .distinct()
    }

    /** Show the screen-off light, unless the phone is in a pocket or face down: then wait. */
    private fun launchLed() {
        if (ledActivity != null) {
            render()
            return
        }
        val pk = pocket
        if (prefs.pocketGuard && pk != null && pk.available) {
            pk.check { covered ->
                if (covered) {
                    waitingForPocket = true // keeps the sensor on; lights up when taken out
                } else if (ledActivity == null && shouldGlow()) {
                    showLedNow()
                } else {
                    render()
                }
            }
            return
        }
        showLedNow()
    }

    private fun showLedNow() {
        if (ledActivity != null) {
            render()
            return
        }
        // Android only lets overlay apps start activities from the background while one of
        // their overlay windows is already visible, so put the dot overlay up first, then start
        // the page once it's on screen. Starting straight away loses the race: the overlay is
        // still being drawn and the start is blocked.
        // Screen off: let the system open the page, as alarm apps do (background starts are blocked then).
        if (!isInteractive() && ScreenOffLauncher.launch(app)) Log.d(TAG, "Asked the system to open the screen-off page")
        forceOverlay = true
        render()
        main.removeCallbacks(tryStartLed)
        startAttempts = 0
        main.postDelayed(tryStartLed, START_DELAYS_MS[0])
        main.removeCallbacks(endForceOverlay)
        main.postDelayed(endForceOverlay, START_DELAYS_MS.sum() + 2000)
    }

    /** Starts the screen-off page; if it hasn't opened a moment later, tries again a few times. */
    private val tryStartLed: Runnable = object : Runnable {
        override fun run() {
            if (ledActivity != null || !forceOverlay || !shouldGlow()) return
            try {
                app.startActivity(
                    Intent(app, LedActivity::class.java).addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
                    ),
                )
            } catch (e: Exception) {
                Log.w(TAG, "Screen-off page couldn't start", e)
            }
            startAttempts++
            if (startAttempts < START_DELAYS_MS.size) {
                main.postDelayed(this, START_DELAYS_MS[startAttempts])
            } else {
                main.postDelayed({
                    if (ledActivity == null && forceOverlay) Log.w(TAG, "Screen-off page blocked after $startAttempts tries")
                }, 1000)
            }
        }
    }
    private var startAttempts = 0

    private fun render() {
        if (!::app.isInitialized) return
        val p = prefs
        val colors = unseenColors()
        val offLights = screenOffLights(p)

        ledActivity?.let {
            when {
                offLights.isEmpty() -> it.finish()
                !screenOffAllowed(p) -> it.finishQuietly() // switched off, quiet hours or battery pause
                else -> it.show(offLights, p)
            }
        }
        // The pocket sensor only runs while the screen-off light shows or waits to.
        if (waitingForPocket && (offLights.isEmpty() || !screenOffAllowed(p))) waitingForPocket = false
        val pk = pocket
        if (pk != null && ledActivity == null && !waitingForPocket && !pk.checking) pk.stop()

        // While starting the screen-off page the overlay must show (Android requires it), with the same lights.
        val overlayColors = previewLights
            ?: (if (forceOverlay && ledActivity == null) offLights.takeIf { it.isNotEmpty() } else null)
            ?: colors.takeIf { it.isNotEmpty() && ledActivity == null && p.showWhileUsing }
        if (overlayColors.isNullOrEmpty()) removeOverlay() else showOverlay(overlayColors, p)
    }

    private fun showOverlay(colors: List<Light>, p: LedPrefs) {
        if (!Settings.canDrawOverlays(app)) return
        val wm = app.getSystemService(WindowManager::class.java)
        val density = app.resources.displayMetrics.density
        val radius = p.dotSizeDp * density / 2f
        val orbit = p.activeOrbitDp * density
        // Room for the glow (2.2 x radius) on every side of the circle the dot travels.
        val windowSize = ((radius * 2.2f + orbit) * 2 + 4 * density).toInt()

        // Camera ring mode: a window centred on the camera hole, with no orbit or side swap.
        val spot = if (p.ringMode) CameraRing.spot(app) else null
        if (spot != null) {
            showRing(colors, p, spot, wm, density)
            return
        }

        val lp = (overlay?.layoutParams as? WindowManager.LayoutParams) ?: WindowManager.LayoutParams(
            windowSize, windowSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            title = "NotificationDot"
        }
        lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        lp.width = windowSize
        lp.height = windowSize
        val offsetPx = (p.offsetXDp * density).toInt()
        fun sideX(other: Boolean) = if (other) -offsetPx else offsetPx
        lp.y = (p.offsetYDp * density - windowSize / 2f).toInt()

        val view = overlay
        try {
            if (view == null) {
                val v = DotView(app)
                v.ringRadius = 0f
                v.orbitRadius = orbit
                v.swapPeriodMs = p.activeSwapMs
                v.setDot(colors, radius)
                lp.x = sideX(v.onOtherSide)
                v.onSideChanged = { other -> moveOverlay(v, sideX(other)) }
                wm.addView(v, lp)
                overlay = v
            } else {
                view.ringRadius = 0f
                view.orbitRadius = orbit
                view.swapPeriodMs = p.activeSwapMs
                view.setDot(colors, radius)
                lp.x = sideX(view.onOtherSide)
                view.onSideChanged = { other -> moveOverlay(view, sideX(other)) }
                wm.updateViewLayout(view, lp)
            }
        } catch (_: Exception) {
            overlay = null
        }
    }

    private fun showRing(colors: List<Light>, p: LedPrefs, spot: RingSpot, wm: WindowManager, density: Float) {
        val thickness = CameraRing.thicknessDp(p) * density
        val ring = CameraRing.ringRadius(spot.holeR, thickness, density)
        val size = ((ring + thickness * 4f) * 2 + 8 * density).toInt()
        val lp = (overlay?.layoutParams as? WindowManager.LayoutParams) ?: WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            title = "NotificationDot"
        }
        lp.gravity = Gravity.TOP or Gravity.START
        lp.width = size
        lp.height = size
        lp.x = (spot.cx - size / 2f).toInt()
        lp.y = (spot.cy - size / 2f).toInt()
        val v = overlay ?: DotView(app)
        v.onSideChanged = null
        v.swapPeriodMs = 0L
        v.mirrorAxisX = null
        v.centerX = null
        v.centerY = null
        v.centerOnScreen = false
        v.orbitRadius = p.activeOrbitDp * density
        v.ringRadius = ring
        v.setDot(colors, thickness / 2f)
        try {
            if (overlay == null) {
                wm.addView(v, lp)
                overlay = v
            } else {
                wm.updateViewLayout(v, lp)
            }
        } catch (_: Exception) {
            overlay = null
        }
    }

    /** The overlay window is small, so a side hop moves the window itself. */
    private fun moveOverlay(view: DotView, x: Int) {
        if (overlay !== view) return
        val lp = view.layoutParams as? WindowManager.LayoutParams ?: return
        lp.x = x
        try {
            app.getSystemService(WindowManager::class.java).updateViewLayout(view, lp)
        } catch (_: Exception) {
        }
    }

    private fun removeOverlay() {
        val view = overlay ?: return
        overlay = null
        try {
            app.getSystemService(WindowManager::class.java).removeView(view)
        } catch (_: Exception) {
        }
    }
}
