/*
 * Dot Notification
 * Skins.kt: All the built-in themes and how they look.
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

import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** How a theme draws the app list. */
enum class RowStyle { Card, Line, Plain, Tile }

/** How a theme draws raised surfaces. */
enum class SurfaceStyle { Flat, Glass, Clay, Brutal, Console }

/**
 * One look for the app. The notification light colours never change with the theme;
 * only the app's own skin does.
 */
@Immutable
data class Skin(
    val id: String,
    val name: String,
    val tagline: String,
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val border: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val radius: Dp,
    val rows: RowStyle,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.Flat,
    /** Background of the live dot preview at the top of the Apps tab. */
    val stage: Color = Color(0xFF050506),
    val stageGrid: Boolean = false,
    val heading: FontFamily = FontFamily.Default,
    val headingWeight: FontWeight = FontWeight.Bold,
    val headingItalic: Boolean = false,
    /** Instrument tick marks along the bottom of the live preview (Carbon Instrument). */
    val stageTicks: Boolean = false,
    val label: FontFamily = FontFamily.Default,
    val upperHeadings: Boolean = false,
    val upperLabels: Boolean = false,
    val underlineTabs: Boolean = false,
    /** Rings around app icons and soft glows around light swatches. */
    val glow: Boolean = true,
    val borderWidth: Dp = 1.dp,
) {
    val shape: Shape get() = RoundedCornerShape(radius)
    /** Opaque surface for dialogs, even when the theme's surface is see-through. */
    val dialog: Color get() = when {
        surface.alpha >= 1f -> surface
        dark -> Color(0xFF15171D)
        else -> Color(0xFFF7FAFE)
    }
}

private val Condensed = FontFamily(Typeface.create("sans-serif-condensed", Typeface.BOLD))

object Skins {
    val DotMatrix = Skin(
        id = "matrix", name = "Dot Matrix", tagline = "Dark · technical", dark = true,
        bg = Color(0xFF0A0A0A), surface = Color(0xFF0A0A0A), border = Color(0xFF262626),
        text = Color(0xFFEDEDED), muted = Color(0xFF9A9A9A),
        accent = Color(0xFFEDEDED), onAccent = Color(0xFF0A0A0A),
        radius = 12.dp, rows = RowStyle.Line, stage = Color(0xFF0A0A0A), stageGrid = true,
        label = FontFamily.Monospace, upperLabels = true, underlineTabs = true,
    )
    val Graphite = Skin(
        id = "graphite", name = "Graphite Signal", tagline = "Dark · bold orange", dark = true,
        bg = Color(0xFF131315), surface = Color(0xFF1E1E22), border = Color(0xFF2E2E34),
        text = Color(0xFFFFFFFF), muted = Color(0xFF9A9AA0),
        accent = Color(0xFFFF6B2C), onAccent = Color(0xFF1A0A02),
        radius = 22.dp, rows = RowStyle.Card, stage = Color(0xFF0A0A0B),
        headingWeight = FontWeight.ExtraBold,
    )
    val Frosted = Skin(
        id = "frosted", name = "Frosted Glass", tagline = "Dark · glass", dark = true,
        bg = Color(0xFF090A0E), surface = Color(0x8C101218), border = Color(0x24FFFFFF),
        text = Color(0xFFF2F4F8), muted = Color(0xFFA9ABB3),
        accent = Color(0xFFF2F4F8), onAccent = Color(0xFF090A0E),
        radius = 20.dp, rows = RowStyle.Card, surfaceStyle = SurfaceStyle.Glass, stage = Color(0x99050608),
    )
    val Paper = Skin(
        id = "paper", name = "Paper Editorial", tagline = "Light · editorial", dark = false,
        bg = Color(0xFFF4F0E8), surface = Color(0xFFF4F0E8), border = Color(0xFFCFC8B8),
        text = Color(0xFF1B1A17), muted = Color(0xFF5F5A50),
        accent = Color(0xFF1B1A17), onAccent = Color(0xFFF4F0E8),
        radius = 2.dp, rows = RowStyle.Line, stage = Color(0xFF1B1A17),
        heading = FontFamily.Serif, underlineTabs = true, glow = false,
    )
    val Bento = Skin(
        id = "bento", name = "Bento Tiles", tagline = "Dark · colour tiles", dark = true,
        bg = Color(0xFF0E0E10), surface = Color(0xFF1B1B1F), border = Color(0xFF1B1B1F),
        text = Color(0xFFF4F4F5), muted = Color(0xFFA1A1AA),
        accent = Color(0xFFF4F4F5), onAccent = Color(0xFF0E0E10),
        radius = 22.dp, rows = RowStyle.Tile, stage = Color(0xFF1B1B1F),
        headingWeight = FontWeight.ExtraBold,
    )
    val Clay = Skin(
        id = "clay", name = "Soft Clay", tagline = "Light · soft 3D", dark = false,
        bg = Color(0xFFE9ECF4), surface = Color(0xFFE9ECF4), border = Color(0xFFD3D8E5),
        text = Color(0xFF2B3042), muted = Color(0xFF5B6178),
        accent = Color(0xFF2B3042), onAccent = Color(0xFFFFFFFF),
        radius = 20.dp, rows = RowStyle.Card, surfaceStyle = SurfaceStyle.Clay, stage = Color(0xFF1B1E2A),
    )
    val Tonal = Skin(
        id = "tonal", name = "Material Tonal", tagline = "Light · Android native", dark = false,
        bg = Color(0xFFFEF7FF), surface = Color(0xFFF3EDF7), border = Color(0xFFCAC4D0),
        text = Color(0xFF1D1B20), muted = Color(0xFF49454F),
        accent = Color(0xFF6750A4), onAccent = Color(0xFFFFFFFF),
        radius = 16.dp, rows = RowStyle.Plain, stage = Color(0xFF21005D), glow = false,
    )
    val Brutal = Skin(
        id = "brutal", name = "Neo Brutal", tagline = "Light · bold outlines", dark = false,
        bg = Color(0xFFF3EFE4), surface = Color(0xFFFFFFFF), border = Color(0xFF111111),
        text = Color(0xFF111111), muted = Color(0xFF3A3A3A),
        accent = Color(0xFFFFD84A), onAccent = Color(0xFF111111),
        radius = 0.dp, rows = RowStyle.Card, surfaceStyle = SurfaceStyle.Brutal, stage = Color(0xFF111111),
        headingWeight = FontWeight.Black, upperLabels = true, glow = false, borderWidth = 2.dp,
    )
    val Gold = Skin(
        id = "gold", name = "Obsidian Gold", tagline = "Dark · luxury", dark = true,
        bg = Color(0xFF0B0A09), surface = Color(0xFF0B0A09), border = Color(0xFF2A2519),
        text = Color(0xFFF3EEE3), muted = Color(0xFFA39A86),
        accent = Color(0xFFD4AF6A), onAccent = Color(0xFF0B0A09),
        radius = 2.dp, rows = RowStyle.Line, stage = Color(0xFF070605),
        heading = FontFamily.Serif, headingWeight = FontWeight.Normal, upperLabels = true, underlineTabs = true,
    )
    val Console = Skin(
        id = "console", name = "Hardware Console", tagline = "Light · tactile", dark = false,
        bg = Color(0xFFDEDED8), surface = Color(0xFFE9E9E3), border = Color(0xFFBDBDB5),
        text = Color(0xFF1D1D1B), muted = Color(0xFF4A4A45),
        accent = Color(0xFF1D1D1B), onAccent = Color(0xFFFFFFFF),
        radius = 8.dp, rows = RowStyle.Card, surfaceStyle = SurfaceStyle.Console, stage = Color(0xFF121212),
        label = FontFamily.Monospace, upperLabels = true,
    )
    val Lime = Skin(
        id = "lime", name = "Lime Performance", tagline = "Dark · sporty", dark = true,
        bg = Color(0xFF0A0A0A), surface = Color(0xFF141414), border = Color(0xFF262626),
        text = Color(0xFFF5F5F5), muted = Color(0xFFA0A0A0),
        accent = Color(0xFFC6FF3D), onAccent = Color(0xFF0A0A0A),
        radius = 10.dp, rows = RowStyle.Card, stage = Color(0xFF000000),
        heading = Condensed, upperHeadings = true, upperLabels = true,
    )

    // From THEME_SPEC.md (N to T).
    val Titanium = Skin(
        id = "titanium", name = "Titanium Light", tagline = "Light · precise", dark = false,
        bg = Color(0xFFE9EAEC), surface = Color(0xFFF8F8F9), border = Color(0xFFD9DADE),
        text = Color(0xFF1C1C1E), muted = Color(0xFF5C5E66),
        accent = Color(0xFF3A5BA0), onAccent = Color(0xFFFFFFFF),
        radius = 14.dp, rows = RowStyle.Card, stage = Color(0xFF1C1C1E),
        headingWeight = FontWeight.SemiBold,
    )
    val Carbon = Skin(
        id = "carbon", name = "Carbon Instrument", tagline = "Dark · instrument", dark = true,
        bg = Color(0xFF0C0D0E), surface = Color(0xFF151618), border = Color(0xFF26282B),
        text = Color(0xFFEDEEEF), muted = Color(0xFF9A9DA3),
        accent = Color(0xFFFFB547), onAccent = Color(0xFF0C0D0E),
        radius = 8.dp, rows = RowStyle.Card, stage = Color(0xFF050606), stageTicks = true,
        heading = Condensed, upperLabels = true,
    )
    val Porcelain = Skin(
        id = "porcelain", name = "Porcelain", tagline = "Light · minimal", dark = false,
        bg = Color(0xFFFBFBFA), surface = Color(0xFFFBFBFA), border = Color(0xFFE6E6E1),
        text = Color(0xFF111111), muted = Color(0xFF6B6B66),
        accent = Color(0xFF111111), onAccent = Color(0xFFFBFBFA),
        radius = 0.dp, rows = RowStyle.Line, stage = Color(0xFF111111),
        headingWeight = FontWeight.Light, underlineTabs = true, glow = false,
    )
    val Plum = Skin(
        id = "plum", name = "Velvet Plum", tagline = "Dark · velvet", dark = true,
        bg = Color(0xFF140A12), surface = Color(0xFF1F1019), border = Color(0xFF3A2230),
        text = Color(0xFFF6ECF0), muted = Color(0xFFBBA3AF),
        accent = Color(0xFFF2A7C0), onAccent = Color(0xFF140A12),
        radius = 22.dp, rows = RowStyle.Card, stage = Color(0xFF0B0509),
        heading = FontFamily.Serif, headingWeight = FontWeight.SemiBold, headingItalic = true,
    )
    val Emerald = Skin(
        id = "emerald", name = "Emerald Reserve", tagline = "Dark · heritage", dark = true,
        bg = Color(0xFF04201A), surface = Color(0xFF0A2E26), border = Color(0xFF164A3E),
        text = Color(0xFFF2EEDF), muted = Color(0xFFA9C2B8),
        accent = Color(0xFFEDE6CF), onAccent = Color(0xFF04201A),
        radius = 22.dp, rows = RowStyle.Card, stage = Color(0xFF021511),
        heading = FontFamily.Serif, headingWeight = FontWeight.SemiBold,
    )
    val Terracotta = Skin(
        id = "terracotta", name = "Terracotta Sand", tagline = "Light · warm", dark = false,
        bg = Color(0xFFF3EBDD), surface = Color(0xFFFBF6EC), border = Color(0xFFE2D5BE),
        text = Color(0xFF2B2118), muted = Color(0xFF6E5E4D),
        accent = Color(0xFFB4553A), onAccent = Color(0xFFFFF4E6),
        radius = 24.dp, rows = RowStyle.Card, stage = Color(0xFF2B2118),
        headingWeight = FontWeight.ExtraBold,
    )
    val Arctic = Skin(
        id = "arctic", name = "Arctic Glass", tagline = "Light · glass", dark = false,
        bg = Color(0xFFEAF2FB), surface = Color(0xA8FFFFFF), border = Color(0xE6FFFFFF),
        text = Color(0xFF14212E), muted = Color(0xFF4A5B6C),
        accent = Color(0xFF2B6CFF), onAccent = Color(0xFFFFFFFF),
        radius = 26.dp, rows = RowStyle.Card, surfaceStyle = SurfaceStyle.Glass, stage = Color(0xFF14212E),
    )

    val all = listOf(
        DotMatrix, Graphite, Frosted, Paper, Bento, Clay, Tonal, Brutal, Gold, Console, Lime,
        Titanium, Carbon, Porcelain, Plum, Emerald, Terracotta, Arctic,
    )
    val default = DotMatrix

    /** Material You: colours from the wallpaper (see materialYou). */
    const val YOU = "you"
    /** The theme maker's theme (see CustomSkin). */
    const val CUSTOM = "custom"

    fun byId(id: String?) = all.firstOrNull { it.id == id } ?: default
}

val LocalSkin = staticCompositionLocalOf { Skins.default }

/** Applies [skin] to Material components (switches, sliders, chips, dialogs) and to our own. */
@Composable
fun SkinTheme(skin: Skin, content: @Composable () -> Unit) {
    val base = if (skin.dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = skin.accent, onPrimary = skin.onAccent,
        primaryContainer = skin.dialog, onPrimaryContainer = skin.text,
        secondary = skin.accent, onSecondary = skin.onAccent,
        secondaryContainer = skin.accent.copy(alpha = if (skin.dark) 0.22f else 0.3f),
        onSecondaryContainer = skin.text,
        background = skin.bg, onBackground = skin.text,
        surface = skin.bg, onSurface = skin.text,
        surfaceVariant = skin.dialog, onSurfaceVariant = skin.muted,
        surfaceContainer = skin.dialog, surfaceContainerHigh = skin.dialog,
        surfaceContainerHighest = if (skin.dark) skin.border else skin.border.copy(alpha = 0.6f),
        surfaceContainerLow = skin.dialog, surfaceContainerLowest = skin.bg,
        outline = skin.border, outlineVariant = skin.border,
    )
    val t = Typography()
    val head = { s: TextStyle ->
        s.copy(
            fontFamily = skin.heading, fontWeight = skin.headingWeight,
            fontStyle = if (skin.headingItalic) FontStyle.Italic else FontStyle.Normal,
        )
    }
    val typography = t.copy(
        displaySmall = head(t.displaySmall), headlineLarge = head(t.headlineLarge),
        headlineMedium = head(t.headlineMedium), headlineSmall = head(t.headlineSmall),
        titleLarge = head(t.titleLarge),
    )
    CompositionLocalProvider(LocalSkin provides skin) {
        MaterialTheme(colorScheme = scheme, typography = typography) {
            // Every press in the app: the ripple plus a light tap (see HapticIndication).
            val indication = HapticIndication(androidx.compose.foundation.LocalIndication.current, LocalHaptics.current)
            CompositionLocalProvider(androidx.compose.foundation.LocalIndication provides indication, content = content)
        }
    }
}

/** Text style for small section labels: monospace or uppercase in some themes. */
@Composable
fun labelStyle(): TextStyle {
    val s = LocalSkin.current
    return TextStyle(
        fontFamily = s.label,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = if (s.upperLabels) 1.2.sp else 0.4.sp,
        color = s.muted,
    )
}

fun Skin.labelText(text: String) = if (upperLabels) text.uppercase() else text
fun Skin.headingText(text: String) = if (upperHeadings) text.uppercase() else text

/**
 * A raised surface in the theme's own manner: glass, soft clay, a hard black shadow,
 * a pressed hardware key, or a plain card.
 */
@Composable
fun Modifier.skinSurface(selected: Boolean = false, fill: Color? = null, shape: Shape? = null): Modifier {
    val s = LocalSkin.current
    val shape = shape ?: s.shape
    val edge = if (selected) s.accent.takeIf { it != s.surface } ?: s.text else s.border
    return when (s.surfaceStyle) {
        SurfaceStyle.Brutal -> this
            .drawBehind {
                val o = 4.dp.toPx()
                translate(o, o) { drawOutline(shape.createOutline(size, layoutDirection, this), s.border) }
            }
            .background(fill ?: if (selected) s.accent else s.surface, shape)
            .border(s.borderWidth, s.border, shape)
        SurfaceStyle.Clay -> this
            .drawBehind {
                val outline = shape.createOutline(size, layoutDirection, this)
                val o = 5.dp.toPx()
                translate(o, o) { drawOutline(outline, Color(0xFFC9CEDD)) }
                translate(-o, -o) { drawOutline(outline, Color.White) }
            }
            .background(fill ?: s.surface, shape)
            .then(if (selected) Modifier.border(2.dp, s.text, shape) else Modifier)
        SurfaceStyle.Console -> this
            .drawBehind {
                translate(0f, 2.dp.toPx()) { drawOutline(shape.createOutline(size, layoutDirection, this), Color(0xFFB5B5AD)) }
            }
            .background(fill ?: s.surface, shape)
            .border(if (selected) 2.dp else 1.dp, edge, shape)
        else -> this
            .background(fill ?: s.surface, shape)
            .border(if (selected) 1.5.dp else s.borderWidth, edge, shape)
    }
}

/**
 * The screen background. Glass themes get soft blurred pools of the user's own light
 * colours behind the cards; the dotted themes get nothing extra.
 */
@Composable
fun SkinBackground(
    lights: List<Color>,
    modifier: Modifier = Modifier,
    sky: com.nikhilvarun.dotnotification.data.Sky? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val s = LocalSkin.current
    val settles = sky?.settles() == true
    val ledges = androidx.compose.runtime.remember { SkyLedges() }
    Box(modifier.fillMaxSize().background(s.bg).then(if (settles) Modifier.skyShake(ledges) else Modifier)) {
        if (s.surfaceStyle == SurfaceStyle.Glass) {
            val pools = (lights.ifEmpty { listOf(Color(0xFF2FFF7D), Color(0xFFFF139F), Color(0xFF6E6BFF)) }).take(3)
            Canvas(Modifier.fillMaxSize()) {
                val spots = listOf(Offset(0.1f, 0.25f), Offset(0.9f, 0.45f), Offset(0.3f, 0.8f))
                pools.forEachIndexed { i, c ->
                    val centre = Offset(size.width * spots[i].x, size.height * spots[i].y)
                    val r = size.width * 0.6f
                    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.32f), Color.Transparent), centre, r), r, centre)
                }
            }
        }
        // Weather or season, behind everything else.
        if (sky != null) SkyEffects(sky, dark = s.dark)
        // Snow and rain also settle on the cards, so the content reports where its surfaces are.
        CompositionLocalProvider(LocalSkyLedges provides ledges.takeIf { settles }) { content() }
        if (settles) SkyLedgeLayer(sky!!, dark = s.dark, reg = ledges)
    }
}

/** A dotted pixel grid, for the Dot Matrix stage. */
fun Modifier.dotGrid(color: Color, step: Dp = 10.dp): Modifier = drawBehind {
    val g = step.toPx()
    var y = g / 2
    while (y < size.height) {
        var x = g / 2
        while (x < size.width) {
            drawCircle(color, 1.2.dp.toPx(), Offset(x, y))
            x += g
        }
        y += g
    }
}

/** Small pill in the accent colour, used for headings' counters and badges. */
@Composable
fun AccentPill(content: @Composable BoxScope.() -> Unit) {
    val s = LocalSkin.current
    Box(
        Modifier.background(s.accent, if (s.radius == 0.dp) RoundedCornerShape(0.dp) else RoundedCornerShape(50))
            .then(if (s.surfaceStyle == SurfaceStyle.Brutal) Modifier.border(2.dp, s.border) else Modifier)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        content = content,
    )
}

/** Italic for themes with an italic display face (Velvet Plum). */
val Skin.headingStyle: FontStyle get() = if (headingItalic) FontStyle.Italic else FontStyle.Normal
