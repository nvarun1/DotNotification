/*
 * Dot Notification
 * SkinChoice.kt: The chosen theme, your own custom theme, and haptic feedback.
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
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import kotlin.math.abs
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject

/**
 * Which theme the app shows: [id] always, or with [auto] on, [lightId] while the phone is in
 * light mode and [darkId] in dark mode. Ids are a built-in theme's, [Skins.YOU] (wallpaper
 * colours) or [Skins.CUSTOM] (the theme maker's [custom]).
 */
data class SkinChoice(
    val id: String,
    val auto: Boolean,
    val lightId: String,
    val darkId: String,
    val custom: CustomSkin?,
) {
    companion object {
        const val DEFAULT_LIGHT = "porcelain"
        const val DEFAULT_DARK = "carbon"
    }
}

/** The theme in use right now, following the system's dark mode where the choice asks for it. */
@Composable
fun resolveSkin(choice: SkinChoice): Skin {
    val dark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val id = if (choice.auto) (if (dark) choice.darkId else choice.lightId) else choice.id
    return remember(id, dark, choice.custom) { Skins.resolve(ctx, id, dark, choice.custom) }
}

/** Built-in themes plus the two that are made on the phone. */
fun Skins.resolve(ctx: Context, id: String, systemDark: Boolean, custom: CustomSkin?): Skin = when (id) {
    Skins.YOU -> materialYou(ctx, systemDark) ?: default
    Skins.CUSTOM -> custom?.toSkin() ?: default
    else -> byId(id)
}

fun Skins.isDark(id: String) = all.firstOrNull { it.id == id }?.dark ?: false

/** Material You colours come from the wallpaper on Android 12 and later. */
val Skins.hasMaterialYou get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Material You: the phone's own colours, taken from the wallpaper, in light or dark to match the
 * system. Null before Android 12.
 */
fun Skins.materialYou(ctx: Context, dark: Boolean): Skin? {
    if (!hasMaterialYou) return null
    val c: ColorScheme = if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    return Skin(
        id = Skins.YOU, name = "Material You", tagline = "Your wallpaper colours", dark = dark,
        bg = c.surface, surface = c.surfaceContainer, border = c.outlineVariant,
        text = c.onSurface, muted = c.onSurfaceVariant,
        accent = c.primary, onAccent = c.onPrimary,
        radius = 24.dp, rows = RowStyle.Card,
        stage = if (dark) Color(0xFF050506) else lerp(Color(0xFF101114), c.primary, 0.12f),
    )
}

/**
 * The theme maker's theme: a dark or light base tinted with a colour, an accent, corner
 * roundness, how the app list looks and the heading font. Everything else is worked out so the
 * text stays readable.
 */
data class CustomSkin(
    val dark: Boolean = true,
    val accent: Int = 0xFF7C5CFF.toInt(),
    /** Background tint; [NO_TINT] for neutral grey. */
    val tint: Int = NO_TINT,
    val radius: Int = 18,
    val rows: String = "card",
    val font: String = "default",
) {
    fun toSkin(): Skin {
        val t = if (tint == NO_TINT) null else Color(tint)
        fun mix(base: Long, amount: Float) = t?.let { lerp(Color(base), it, amount) } ?: Color(base)
        val a = Color(accent)
        val heading = when (font) {
            "serif" -> FontFamily.Serif
            "mono" -> FontFamily.Monospace
            "condensed" -> FontFamily(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD))
            else -> FontFamily.Default
        }
        return Skin(
            id = Skins.CUSTOM, name = "Your theme", tagline = if (dark) "Dark · made by you" else "Light · made by you",
            dark = dark,
            bg = if (dark) mix(0xFF0E0F12, 0.10f) else mix(0xFFF5F5F7, 0.12f),
            surface = if (dark) mix(0xFF1A1C21, 0.13f) else mix(0xFFFFFFFF, 0.05f),
            border = if (dark) mix(0xFF2D3038, 0.20f) else mix(0xFFDCDDE2, 0.22f),
            text = if (dark) Color(0xFFF2F3F5) else Color(0xFF15171B),
            muted = if (dark) Color(0xFFA0A5AF) else Color(0xFF5A5F68),
            accent = a,
            onAccent = if (a.luminance() > 0.45f) Color(0xFF111111) else Color.White,
            radius = radius.dp,
            rows = when (rows) { "line" -> RowStyle.Line; "plain" -> RowStyle.Plain; else -> RowStyle.Card },
            stage = if (dark) Color(0xFF060607) else Color(0xFF15171B),
            heading = heading,
            headingWeight = if (font == "serif") FontWeight.SemiBold else FontWeight.Bold,
            label = if (font == "mono") FontFamily.Monospace else FontFamily.Default,
            upperLabels = font == "mono" || font == "condensed",
        )
    }

    fun toJson(): String = JSONObject()
        .put("dark", dark).put("accent", accent).put("tint", tint)
        .put("radius", radius).put("rows", rows).put("font", font).toString()

    companion object {
        const val NO_TINT = 0

        fun fromJson(json: String?): CustomSkin? = try {
            json?.let {
                val o = JSONObject(it)
                CustomSkin(
                    dark = o.optBoolean("dark", true),
                    accent = o.optInt("accent", 0xFF7C5CFF.toInt()),
                    tint = o.optInt("tint", NO_TINT),
                    radius = o.optInt("radius", 18).coerceIn(0, 28),
                    rows = o.optString("rows", "card"),
                    font = o.optString("font", "default"),
                )
            }
        } catch (_: Exception) {
            null
        }

        /** A starting point that follows the theme in use: its base, and the preset accent nearest to its own. */
        fun from(skin: Skin, presets: List<Int>): CustomSkin {
            val own = skin.accent
            fun dist(c: Int): Float {
                val o = Color(c)
                return (o.red - own.red) * (o.red - own.red) + (o.green - own.green) * (o.green - own.green) +
                    (o.blue - own.blue) * (o.blue - own.blue)
            }
            return CustomSkin(dark = skin.dark, accent = presets.minBy { dist(it) })
        }
    }
}

// ---------------------------------------------------------------- Haptics

/** Whether the user wants haptics (Theme screen). The phone's own touch-feedback setting also applies. */
val LocalHaptics = staticCompositionLocalOf { true }

enum class Haptic { Tap, Tick, Toggle, Confirm, Edge }

/** A firm tap for switches, choices and buttons. */
@Composable
fun rememberHaptic(): (Haptic) -> Unit {
    val view = LocalView.current
    val on = LocalHaptics.current
    return remember(view, on) {
        { kind -> if (on) Haptics.play(view, kind) }
    }
}

/**
 * Plays the app's haptics on the vibration motor directly. Android's standard touch feedback
 * (View.performHapticFeedback) is scaled down to the phone's touch strength, which some phones
 * (OxygenOS among them) keep very soft; the predefined click effects are crisp and clearly felt.
 * Still off when the phone's own touch feedback is switched off.
 */
object Haptics {
    fun play(view: android.view.View, kind: Haptic) {
        val ctx = view.context
        if (!systemTouchFeedbackOn(ctx)) return
        val vibrator = vibrator(ctx)
        if (vibrator == null || !vibrator.hasVibrator() || Build.VERSION.SDK_INT < 29) {
            view.performHapticFeedback(fallback(kind))
            return
        }
        val light = kind == Haptic.Tick || kind == Haptic.Edge // repeats while sliding: kept lighter
        val effect = when (com.nikhilvarun.dotnotification.data.LedPrefs(ctx).hapticStrength) {
            0 -> android.os.VibrationEffect.createPredefined(
                if (light) android.os.VibrationEffect.EFFECT_TICK else android.os.VibrationEffect.EFFECT_CLICK,
            )
            1 -> android.os.VibrationEffect.createPredefined(
                if (light) android.os.VibrationEffect.EFFECT_CLICK else android.os.VibrationEffect.EFFECT_HEAVY_CLICK,
            )
            // Strong: a short full-power pulse. OxygenOS plays the built-in clicks quite short.
            else -> android.os.VibrationEffect.createOneShot(if (light) 18L else 40L, 255)
        }
        try {
            vibrator.vibrate(effect)
        } catch (_: Exception) {
            view.performHapticFeedback(fallback(kind))
        }
    }

    private fun systemTouchFeedbackOn(ctx: android.content.Context) =
        android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0

    private fun vibrator(ctx: android.content.Context): android.os.Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(android.os.VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") ctx.getSystemService(android.os.Vibrator::class.java)

    private fun fallback(kind: Haptic) = when (kind) {
        Haptic.Tap -> HapticFeedbackConstants.VIRTUAL_KEY
        Haptic.Edge -> HapticFeedbackConstants.CONTEXT_CLICK
        Haptic.Tick -> HapticFeedbackConstants.CLOCK_TICK
        Haptic.Toggle -> if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.CONTEXT_CLICK
        Haptic.Confirm -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK
    }
}

/** The tap feedback the whole app uses for a finished press. */
private fun View_tap(view: android.view.View) = Haptics.play(view, Haptic.Tap)

/**
 * The app's press indication: the usual ripple plus a light tap when a press completes. Every
 * `clickable` in the app uses it, so all rows, chips, cards and buttons get haptics. A press
 * that turns into a scroll is cancelled, not released, so scrolling never buzzes.
 */
@Suppress("DEPRECATION") // the older Indication API: this Compose version predates IndicationNodeFactory
class HapticIndication(
    private val base: androidx.compose.foundation.Indication,
    private val enabled: Boolean,
) : androidx.compose.foundation.Indication {
    @Composable
    override fun rememberUpdatedInstance(
        interactionSource: androidx.compose.foundation.interaction.InteractionSource,
    ): androidx.compose.foundation.IndicationInstance {
        val inner = base.rememberUpdatedInstance(interactionSource)
        val view = LocalView.current
        if (enabled) {
            androidx.compose.runtime.LaunchedEffect(interactionSource, view) {
                interactionSource.interactions.collect {
                    if (it is androidx.compose.foundation.interaction.PressInteraction.Release) View_tap(view)
                }
            }
        }
        return inner
    }

    override fun equals(other: Any?) = other is HapticIndication && other.base == base && other.enabled == enabled
    override fun hashCode() = base.hashCode() * 31 + enabled.hashCode()
}

/** Material's switch, with a toggle tap. */
@Composable
fun HSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, enabled: Boolean = true) {
    val haptic = rememberHaptic()
    androidx.compose.material3.Switch(
        checked = checked,
        onCheckedChange = onCheckedChange?.let { f -> { v: Boolean -> haptic(Haptic.Toggle); f(v) } },
        modifier = modifier,
        enabled = enabled,
    )
}

/** Material's text button, with a tap. */
@Composable
fun HTextButton(onClick: () -> Unit, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val haptic = rememberHaptic()
    androidx.compose.material3.TextButton(onClick = { haptic(Haptic.Tap); onClick() }, modifier = modifier, content = content)
}

/** Material's icon button, with a tap. */
@Composable
fun HIconButton(onClick: () -> Unit, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, content: @Composable () -> Unit) {
    val haptic = rememberHaptic()
    androidx.compose.material3.IconButton(onClick = { haptic(Haptic.Tap); onClick() }, modifier = modifier, content = content)
}

/**
 * A tick each time [value] moves into a new notch: about [notches] across the whole range, so a
 * slider or dial feels like it has detents without buzzing on every pixel.
 */
@Composable
fun rememberNotches(range: ClosedFloatingPointRange<Float>, notches: Int = 20): (Float) -> Unit {
    val haptic = rememberHaptic()
    val last = remember(range) { intArrayOf(Int.MIN_VALUE) }
    return { v ->
        val n = ((v - range.start) / (range.endInclusive - range.start) * notches).let { kotlin.math.round(it).toInt() }
        if (last[0] != Int.MIN_VALUE && n != last[0]) haptic(Haptic.Tick)
        last[0] = n
    }
}

/**
 * A bump when a scroll reaches the top or bottom: scrolling or flinging into an edge, or a
 * fresh pull against one. Put on a screen's root, it catches every vertical list and scrolling
 * page inside (they pass what they can't scroll up to their parents). Once per swipe or fling.
 */
@Composable
fun Modifier.edgeHaptics(): Modifier {
    val haptic by androidx.compose.runtime.rememberUpdatedState(rememberHaptic())
    val connection = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            /** Ready to bump: cleared after a bump, set again once the list moves or a fling ends. */
            var armed = true

            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (abs(available.y) > 0.5f && abs(available.y) > abs(available.x)) {
                    if (armed) {
                        haptic(Haptic.Edge)
                        armed = false
                    }
                } else if (consumed.y != 0f) {
                    armed = true
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity,
            ): androidx.compose.ui.unit.Velocity {
                armed = true
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }
    return this.then(androidx.compose.ui.Modifier.nestedScroll(connection))
}
