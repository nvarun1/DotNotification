/*
 * Dot Notification
 * Pocket.kt: Notices when the phone is in a pocket or face down.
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

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper

/**
 * Pocket and face-down detection with the proximity sensor (the one that turns the screen off
 * during calls). In a pocket, a bag, or face down on a table, something is right against the
 * screen, so the sensor reads "near".
 *
 * It only listens while the screen-off light is showing or waiting to show, and uses the
 * phone's wake-up proximity sensor where there is one, so taking the phone out lights it up
 * even when the phone is asleep. Phones without a proximity sensor simply never count as covered.
 */
class Pocket(context: Context, private val onChange: (covered: Boolean) -> Unit) : SensorEventListener {

    private val sm = context.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sm?.getDefaultSensor(Sensor.TYPE_PROXIMITY, true)
        ?: sm?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    private val main = Handler(Looper.getMainLooper())
    private var listening = false
    private var known = false

    /** True while a [check] is waiting for its first reading. */
    val checking get() = pendingAnswer != null

    /** Covered right now, as far as the sensor last said. */
    var covered = false
        private set

    val available get() = sensor != null

    /**
     * Start listening and report the current state to [then] (the sensor sends it straight
     * away; after [WAIT_MS] without a reading, the phone counts as uncovered).
     */
    fun check(then: (Boolean) -> Unit) {
        if (sensor == null) return then(false)
        if (listening && known) return then(covered)
        start()
        var answered = false
        val giveUp = Runnable { if (!answered) { answered = true; then(covered) } }
        pendingAnswer = { c -> if (!answered) { answered = true; main.removeCallbacks(giveUp); then(c) } }
        main.postDelayed(giveUp, WAIT_MS)
    }

    private var pendingAnswer: ((Boolean) -> Unit)? = null

    fun start() {
        if (listening || sensor == null) return
        listening = true
        known = false
        sm?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL, main)
    }

    fun stop() {
        if (!listening) return
        listening = false
        known = false
        pendingAnswer = null
        sm?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val s = sensor ?: return
        // "Near" is anything closer than the sensor's maximum (many sensors only report 0 or max).
        val near = event.values.firstOrNull()?.let { it < s.maximumRange && it < NEAR_CM } ?: false
        val first = !known
        known = true
        val changed = near != covered
        covered = near
        pendingAnswer?.let { pendingAnswer = null; it(near) }
        if (changed && !first) onChange(near)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    companion object {
        private const val WAIT_MS = 600L
        private const val NEAR_CM = 3f
    }
}
