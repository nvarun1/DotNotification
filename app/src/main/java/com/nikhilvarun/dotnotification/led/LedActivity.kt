/*
 * Dot Notification
 * LedActivity.kt: The black page shown while the screen is off, with the light on it.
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

import com.nikhilvarun.dotnotification.R
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.nikhilvarun.dotnotification.data.LedPrefs

/**
 * The "screen-off" light: a pure black page shown over the lock screen with only the
 * pulsing dot. On OLED screens black pixels are off, so this behaves like an LED.
 * Tap once to peek at which apps are waiting (if turned on), tap again, press power or unlock
 * to dismiss it. The dot slowly circles its spot
 * (see [DotView.orbitRadius]) so the same pixels don't burn in.
 */
class LedActivity : Activity() {

    /** The app's own language before Android 13 (see AppLanguage). */
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.nikhilvarun.dotnotification.data.AppLanguage.wrap(newBase))
    }

    private lateinit var dot: DotView
    private lateinit var peekView: android.widget.LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private var createdAt = 0L
    /** Closed by the app (pocket, quiet hours, battery), not by the user: nothing counts as seen. */
    private var quietly = false
    private var peeking = false
    private val endPeek = Runnable { hidePeek() }

    /** Battery level and charging changes, while showing: they change the charging and low-battery lights. */
    private val batteryReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: android.content.Intent) = LedController.refresh()
    }

    /** Close without marking anything as seen; the light comes back when it may. */
    fun finishQuietly() {
        quietly = true
        finish()
    }

    private val timeout = Runnable {
        LedController.markSeen()
        finish()
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LedController.init(this)
        createdAt = SystemClock.elapsedRealtime()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply {
            // Reach into the camera area on every edge, so the camera ring can surround it.
            layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        dot = DotView(this).apply { setBackgroundColor(android.graphics.Color.BLACK) }
        peekView = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            alpha = 0f
            visibility = android.view.View.GONE
        }
        val root = android.widget.FrameLayout(this).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            addView(dot, android.widget.FrameLayout.LayoutParams(-1, -1))
            addView(peekView, android.widget.FrameLayout.LayoutParams(-1, -2, android.view.Gravity.CENTER))
            setOnClickListener { v ->
                if (LedPrefs(this@LedActivity).haptics) v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                // First tap peeks (when turned on), the next one dismisses.
                if (LedPrefs(this@LedActivity).peek && !peeking) {
                    showPeek()
                } else {
                    LedController.markSeen()
                    finish()
                }
            }
        }
        setContentView(root)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, root).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onStart() {
        super.onStart()
        handler.removeCallbacksAndMessages(null)
        val minutes = LedPrefs(this).timeoutMinutes
        if (minutes > 0) handler.postDelayed(timeout, minutes * 60_000L)
        androidx.core.content.ContextCompat.registerReceiver(
            this, batteryReceiver, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED),
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        LedController.ledStarted(this)
    }

    override fun onStop() {
        super.onStop()
        // Ignore the brief stop some devices do while waking the screen for us.
        if (SystemClock.elapsedRealtime() - createdAt < 1500 && !isFinishing) return
        handler.removeCallbacksAndMessages(null)
        try { unregisterReceiver(batteryReceiver) } catch (_: Exception) {}
        if (!quietly && !getSystemService(PowerManager::class.java).isInteractive) {
            LedController.markSeen() // power button pressed
        }
        LedController.ledStopped(this)
        if (!isFinishing) finish()
    }

    /** Called by [LedController] whenever the set of colours or settings changes. */
    fun show(colors: List<Light>, prefs: LedPrefs) {
        val d = resources.displayMetrics.density
        // Battery-aware: when the battery is low, the light dims to a third (and never above 5%).
        var brightness = prefs.screenOffBrightness
        if (prefs.lowBatteryMode == LedPrefs.LOW_DIM && BatteryState.read(this).low) {
            brightness = (brightness / 3).coerceIn(1, 5)
        }
        window.attributes = window.attributes.apply {
            screenBrightness = (brightness / 100f).coerceIn(0.01f, 1f)
        }
        val spot = if (prefs.ringMode) CameraRing.spot(this) else null
        if (spot != null) {
            // Camera ring: placed in screen pixels, whatever part of the screen this page covers.
            val thickness = CameraRing.thicknessDp(prefs) * d
            dot.centerOnScreen = true
            dot.centerX = spot.cx
            dot.centerY = spot.cy
            dot.mirrorAxisX = null
            dot.swapPeriodMs = 0L
            dot.orbitRadius = prefs.activeOrbitDp * d
            dot.ringRadius = CameraRing.ringRadius(spot.holeR, thickness, d)
            dot.setDot(colors, thickness / 2f)
            return
        }
        dot.ringRadius = 0f
        dot.centerOnScreen = false
        val width = if (dot.width > 0) dot.width else resources.displayMetrics.widthPixels
        dot.centerX = width / 2f + prefs.offsetXDp * d
        dot.centerY = prefs.offsetYDp * d
        // Burn-in protection: the dot circles this spot, and may alternate with the mirrored spot.
        dot.orbitRadius = prefs.activeOrbitDp * d
        dot.mirrorAxisX = width / 2f
        dot.swapPeriodMs = prefs.activeSwapMs
        dot.setDot(colors, prefs.dotSizeDp * d / 2f)
    }

    // ---- Tap to peek ----

    /** Show the icons and names of the apps waiting, and the battery, for a few seconds. */
    private fun showPeek() {
        val d = resources.displayMetrics.density
        val pm = packageManager
        peekView.removeAllViews()
        val apps = LedController.waitingApps()
        val row = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
        }
        apps.take(5).forEach { pkg ->
            val cell = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER_HORIZONTAL
                setPadding((10 * d).toInt(), 0, (10 * d).toInt(), 0)
            }
            val icon = android.widget.ImageView(this).apply {
                try { setImageDrawable(pm.getApplicationIcon(pkg)) } catch (_: Exception) {}
            }
            cell.addView(icon, android.widget.LinearLayout.LayoutParams((44 * d).toInt(), (44 * d).toInt()))
            val label = try { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() } catch (_: Exception) { pkg }
            cell.addView(peekText(label, 12f, 0.75f).apply {
                maxWidth = (72 * d).toInt()
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(0, (6 * d).toInt(), 0, 0)
            })
            row.addView(cell)
        }
        if (apps.size > 5) row.addView(peekText("+${apps.size - 5}", 16f, 0.75f))
        if (apps.isNotEmpty()) peekView.addView(row)
        val b = BatteryState.read(this)
        val battery = when {
            b.full -> getString(R.string.peek_full)
            b.charging -> getString(R.string.peek_charging, b.percent)
            b.low -> getString(R.string.peek_low, b.percent)
            else -> null
        }
        if (apps.isEmpty() && battery == null) peekView.addView(peekText(getString(R.string.peek_nothing), 15f, 0.75f))
        battery?.let { peekView.addView(peekText(it, 14f, 0.75f).apply { setPadding(0, (16 * d).toInt(), 0, 0) }) }
        peekView.addView(peekText(getString(R.string.peek_dismiss), 12f, 0.45f).apply { setPadding(0, (20 * d).toInt(), 0, 0) })

        peeking = true
        peekView.visibility = android.view.View.VISIBLE
        peekView.animate().alpha(1f).setDuration(200).start()
        handler.removeCallbacks(endPeek)
        handler.postDelayed(endPeek, PEEK_MS)
    }

    private fun hidePeek() {
        peekView.animate().alpha(0f).setDuration(300).withEndAction {
            peekView.visibility = android.view.View.GONE
            peeking = false
        }.start()
    }

    private fun peekText(text: String, sp: Float, alpha: Float) = android.widget.TextView(this).apply {
        this.text = text
        textSize = sp
        setTextColor(android.graphics.Color.WHITE)
        this.alpha = alpha
        gravity = android.view.Gravity.CENTER
    }

    private companion object {
        const val PEEK_MS = 4000L
    }
}
