/*
 * Dot Notification
 * ThemeMaker.kt: The screen for making your own theme.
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

import androidx.compose.ui.semantics.selected
import com.nikhilvarun.dotnotification.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val ACCENTS = listOf(
    0xFF7C5CFF, 0xFF2B6CFF, 0xFF00A8E8, 0xFF00C2A8, 0xFF2FBF71, 0xFFA3E635,
    0xFFFFC93C, 0xFFFF9F1C, 0xFFFF5A36, 0xFFFF3D7F, 0xFFD946EF, 0xFFE8E8E8,
).map { it.toInt() }

private val TINTS = listOf(
    CustomSkin.NO_TINT.toLong(), 0xFF3B5BDB, 0xFF0C8599, 0xFF2B8A3E, 0xFFE67700, 0xFFC92A2A, 0xFFA61E4D, 0xFF7048E8, 0xFF8D6E63,
).map { it.toInt() }

/**
 * Build your own theme. The preview at the top updates with every choice; nothing is kept
 * until Save, and the new theme still needs Apply on the theme screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeMaker(start: CustomSkin, dots: List<Color>, onSave: (CustomSkin) -> Unit, onCancel: () -> Unit) {
    val s = LocalSkin.current
    var d by remember { mutableStateOf(start) }
    var customAccent by remember { mutableStateOf(start.accent !in ACCENTS) }
    val draft = d.toSkin()
    fun set(n: CustomSkin) { d = n }

    Column(Modifier.fillMaxSize().background(s.bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HIconButton(onClick = onCancel) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cancel), tint = s.text)
            }
            Text(
                s.headingText(stringResource(R.string.theme_custom_name)),
                fontFamily = s.heading, fontWeight = s.headingWeight, fontStyle = s.headingStyle, fontSize = 26.sp, color = s.text,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(stringResource(R.string.save)) { onSave(d) }
        }
        // Live preview, in the theme being made.
        Box(
            Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().height(230.dp)
                .clip(RoundedCornerShape(18.dp)).border(1.dp, s.border, RoundedCornerShape(18.dp)),
        ) {
            SkinTheme(draft) { MiniApp(dots) }
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            Part(stringResource(R.string.maker_base)) {
                Choices(listOf(true to stringResource(R.string.dark), false to stringResource(R.string.light)), d.dark) { set(d.copy(dark = it)) }
            }
            Part(stringResource(R.string.maker_accent), stringResource(R.string.maker_accent_about)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ACCENTS.forEach { c ->
                        Swatch(Color(c), selected = !customAccent && d.accent == c) {
                            customAccent = false
                            set(d.copy(accent = c))
                        }
                    }
                    Swatch(null, selected = customAccent, label = stringResource(R.string.custom_colour)) { customAccent = true }
                }
                if (customAccent) {
                    Spacer(Modifier.height(10.dp))
                    CustomColorPicker(d.accent) { d = d.copy(accent = it) }
                }
            }
            Part(stringResource(R.string.maker_tint), stringResource(R.string.maker_tint_about)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TINTS.forEach { c ->
                        Swatch(
                            if (c == CustomSkin.NO_TINT) Color(if (d.dark) 0xFF2A2C31 else 0xFFE6E6E9) else Color(c),
                            selected = d.tint == c,
                            label = if (c == CustomSkin.NO_TINT) stringResource(R.string.maker_no_tint) else null,
                            crossed = c == CustomSkin.NO_TINT,
                        ) { set(d.copy(tint = c)) }
                    }
                }
            }
            Part(stringResource(R.string.maker_corners)) {
                Choices(listOf(2 to stringResource(R.string.corner_sharp), 10 to stringResource(R.string.corner_soft), 18 to stringResource(R.string.corner_round), 26 to stringResource(R.string.corner_extra)), closest(d.radius)) { set(d.copy(radius = it)) }
            }
            Part(stringResource(R.string.maker_list)) {
                Choices(listOf("card" to stringResource(R.string.list_cards), "line" to stringResource(R.string.list_lines), "plain" to stringResource(R.string.list_plain)), d.rows) { set(d.copy(rows = it)) }
            }
            Part(stringResource(R.string.maker_headings)) {
                Choices(
                    listOf("default" to stringResource(R.string.font_modern), "serif" to stringResource(R.string.font_serif), "mono" to stringResource(R.string.font_mono), "condensed" to stringResource(R.string.font_condensed)),
                    d.font,
                ) { set(d.copy(font = it)) }
            }
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars).height(24.dp))
        }
    }
}

private fun closest(r: Int) = listOf(2, 10, 18, 26).minBy { kotlin.math.abs(it - r) }

@Composable
private fun Part(title: String, detail: String? = null, content: @Composable () -> Unit) {
    val s = LocalSkin.current
    Column(Modifier.fillMaxWidth().skinSurface().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, color = s.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        detail?.let { Text(it, color = s.muted, fontSize = 12.sp, lineHeight = 17.sp) }
        content()
    }
}

/** A colour to pick; null draws a rainbow for "custom". */
@Composable
private fun Swatch(color: Color?, selected: Boolean, label: String? = null, crossed: Boolean = false, onClick: () -> Unit) {
    val s = LocalSkin.current
    Box(
        Modifier.size(40.dp)
            .semantics {
                contentDescription = label ?: "#%06X".format((color?.toArgb() ?: 0) and 0xFFFFFF)
                this.selected = selected
            }
            .clip(CircleShape)
            .then(
                if (color != null) Modifier.background(color)
                else Modifier.background(
                    androidx.compose.ui.graphics.Brush.sweepGradient(
                        listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red),
                    ),
                ),
            )
            .border(if (selected) 3.dp else 1.dp, if (selected) s.text else s.border, CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (crossed && !selected) Box(Modifier.width(22.dp).height(2.dp).background(s.muted))
        if (selected) {
            val onIt = if ((color?.luminance() ?: 0.5f) > 0.5f) Color.Black else Color.White
            Icon(Icons.Default.Check, contentDescription = null, tint = onIt, modifier = Modifier.size(18.dp))
        }
    }
}
