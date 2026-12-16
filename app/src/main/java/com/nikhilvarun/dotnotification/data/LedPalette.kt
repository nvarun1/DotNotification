/*
 * Dot Notification
 * LedPalette.kt: The colours a light can be, and suggested colours for well-known apps.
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

data class LedColor(val name: String, val argb: Int)

object LedPalette {
    val colors = listOf(
        LedColor("Red", 0xFFFF1744.toInt()),
        LedColor("Orange", 0xFFFF9100.toInt()),
        LedColor("Amber", 0xFFFFC400.toInt()),
        LedColor("Yellow", 0xFFFFEA00.toInt()),
        LedColor("Lime", 0xFF76FF03.toInt()),
        LedColor("Green", 0xFF00E676.toInt()),
        LedColor("Teal", 0xFF1DE9B6.toInt()),
        LedColor("Cyan", 0xFF00E5FF.toInt()),
        LedColor("Blue", 0xFF2979FF.toInt()),
        LedColor("Indigo", 0xFF3D5AFE.toInt()),
        LedColor("Purple", 0xFFD500F9.toInt()),
        LedColor("Pink", 0xFFF50057.toInt()),
        LedColor("White", 0xFFFFFFFF.toInt()),
    )

    private fun named(name: String) = colors.first { it.name == name }.argb

    val default: Int get() = named("Green")

    private val suggestions = mapOf(
        "com.whatsapp" to "Green",
        "com.whatsapp.w4b" to "Green",
        "com.google.android.gm" to "Red",
        "org.telegram.messenger" to "Cyan",
        "com.instagram.android" to "Pink",
        "com.facebook.orca" to "Blue",
        "com.facebook.katana" to "Blue",
        "com.google.android.apps.messaging" to "Blue",
        "com.samsung.android.messaging" to "Blue",
        "com.snapchat.android" to "Yellow",
        "com.linkedin.android" to "Blue",
        "com.Slack" to "Purple",
        "com.discord" to "Indigo",
        "com.google.android.dialer" to "Green",
        "com.google.android.calendar" to "Blue",
        "com.microsoft.teams" to "Indigo",
        "com.twitter.android" to "White",
    )

    /** A sensible first colour for an app (its brand colour when we know it). */
    fun suggestedFor(pkg: String): Int = suggestions[pkg]?.let(::named) ?: default
}
