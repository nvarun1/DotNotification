/*
 * Dot Notification
 * Blink.kt: The ways a light can blink, and one light's colour and blink.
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
import androidx.annotation.StringRes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/**
 * How an app's light blinks, so apps can be told apart without seeing the colour.
 * Every pattern lasts one [CYCLE_MS] beat; with several apps glowing, each gets one beat in turn.
 */
enum class Blink(val id: String, @StringRes val label: Int, @StringRes val about: Int) {
    Pulse("pulse", R.string.blink_pulse, R.string.blink_pulse_about),
    Steady("steady", R.string.blink_steady, R.string.blink_steady_about),
    Double("double", R.string.blink_double, R.string.blink_double_about),
    Heartbeat("heartbeat", R.string.blink_heartbeat, R.string.blink_heartbeat_about);

    /**
     * Brightness 0..1 at [phase] (0..1) through one beat. Every pattern is dim at the start and
     * end of its beat, so colours change hands in the dark. A steady light only dips when it
     * has to hand over to another colour ([handOver]).
     */
    fun level(phase: Float, handOver: Boolean): Float = when (this) {
        Pulse -> 0.15f + 0.85f * (0.5f - 0.5f * cos(2 * PI * phase).toFloat())
        Steady -> if (!handOver) 1f else {
            val edge = (minOf(phase, 1f - phase) / 0.12f).coerceIn(0f, 1f)
            0.15f + 0.85f * edge * edge * (3 - 2 * edge)
        }
        Double -> maxOf(bump(phase, 0.12f, 0.16f), bump(phase, 0.36f, 0.16f))
        Heartbeat -> maxOf(bump(phase, 0.14f, 0.18f), 0.7f * bump(phase, 0.36f, 0.2f))
    }

    companion object {
        /** One beat: the same length as the classic pulse (1.1 s up, 1.1 s down). */
        const val CYCLE_MS = 2200L

        fun byId(id: String?) = entries.firstOrNull { it.id == id } ?: Pulse

        /** A smooth flash of [width] centred at [centre]: 0 outside, 1 at the centre. */
        private fun bump(p: Float, centre: Float, width: Float): Float {
            val d = abs(p - centre) / (width / 2f)
            return if (d >= 1f) 0f else (0.5f + 0.5f * cos(PI * d).toFloat())
        }
    }
}

/** One app's light: its colour and how it blinks. */
data class Light(val color: Int, val blink: Blink = Blink.Pulse)
