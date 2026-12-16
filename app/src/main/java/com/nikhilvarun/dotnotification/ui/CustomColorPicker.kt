/*
 * Dot Notification
 * CustomColorPicker.kt: The picker for choosing any colour.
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

import com.nikhilvarun.dotnotification.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import android.graphics.Color as AColor

/**
 * A free colour picker: a shade square (saturation across, brightness down), a hue bar and a
 * hex field. Reports every change through [onColorChange] as an opaque ARGB int.
 */
@Composable
fun CustomColorPicker(initial: Int, onColorChange: (Int) -> Unit) {
    val start = remember(initial) { FloatArray(3).also { AColor.colorToHSV(initial, it) } }
    var hue by remember(initial) { mutableFloatStateOf(start[0]) }
    var sat by remember(initial) { mutableFloatStateOf(start[1]) }
    var value by remember(initial) { mutableFloatStateOf(start[2]) }
    var hex by remember(initial) { mutableStateOf(toHex(initial)) }

    // Ticks as the shade and hue move, like detents on a dial.
    val haptic = rememberHaptic()
    val lastNotch = remember { intArrayOf(Int.MIN_VALUE) }

    fun publish(fromHex: Boolean = false) {
        if (!fromHex) {
            val n = (hue / 15f).toInt() * 1000 + (sat * 10).toInt() * 20 + (value * 10).toInt()
            if (lastNotch[0] != Int.MIN_VALUE && n != lastNotch[0]) haptic(Haptic.Tick)
            lastNotch[0] = n
        }
        val argb = AColor.HSVToColor(floatArrayOf(hue, sat, value))
        if (!fromHex) hex = toHex(argb)
        onColorChange(argb)
    }

    val hueColor = Color(AColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
    val current = Color(AColor.HSVToColor(floatArrayOf(hue, sat, value)))

    Column {
        // Shade square
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(1.6f).pointerInput(Unit) {
                fun set(o: Offset) {
                    sat = (o.x / size.width).coerceIn(0f, 1f)
                    value = 1f - (o.y / size.height).coerceIn(0f, 1f)
                    publish()
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    set(down.position)
                    drag(down.id) { set(it.position); it.consume() }
                }
            },
        ) {
            val r = CornerRadius(12.dp.toPx())
            drawRoundRect(Brush.horizontalGradient(listOf(Color.White, hueColor)), cornerRadius = r)
            drawRoundRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)), cornerRadius = r)
            val c = Offset(sat * size.width, (1f - value) * size.height)
            drawCircle(current, radius = 10.dp.toPx(), center = c)
            drawCircle(Color.White, radius = 11.dp.toPx(), center = c, style = Stroke(3.dp.toPx()))
        }

        Spacer(Modifier.height(16.dp))

        // Hue bar
        Canvas(
            Modifier.fillMaxWidth().height(28.dp).pointerInput(Unit) {
                fun set(o: Offset) {
                    hue = (o.x / size.width).coerceIn(0f, 1f) * 359.9f
                    publish()
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    set(down.position)
                    drag(down.id) { set(it.position); it.consume() }
                }
            },
        ) {
            val rainbow = (0..6).map { Color(AColor.HSVToColor(floatArrayOf(it * 60f % 360f, 1f, 1f))) }
            drawRoundRect(Brush.horizontalGradient(rainbow), cornerRadius = CornerRadius(size.height / 2))
            val c = Offset(hue / 360f * size.width, size.height / 2)
            drawCircle(hueColor, radius = size.height / 2, center = c)
            drawCircle(Color.White, radius = size.height / 2, center = c, style = Stroke(3.dp.toPx()))
        }

        Spacer(Modifier.height(16.dp))

        // Preview and hex code
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(44.dp)) { drawCircle(current) }
            Spacer(Modifier.width(12.dp))
            OutlinedTextField(
                value = hex,
                onValueChange = { text ->
                    hex = text.uppercase().filter { it == '#' || it.isLetterOrDigit() }.take(7)
                    parseHex(hex)?.let { argb ->
                        val hsv = FloatArray(3).also { AColor.colorToHSV(argb, it) }
                        hue = hsv[0]; sat = hsv[1]; value = hsv[2]
                        publish(fromHex = true)
                    }
                },
                label = { Text(stringResource(R.string.hex_code)) },
                singleLine = true,
                isError = parseHex(hex) == null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                ),
            )
        }

        if (value < 0.4f) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.dark_colour_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

fun toHex(argb: Int) = "#%06X".format(argb and 0xFFFFFF)

private fun parseHex(text: String): Int? {
    val digits = text.removePrefix("#")
    if (digits.length != 6 || digits.any { it !in "0123456789ABCDEF" }) return null
    return (0xFF000000 or digits.toLong(16)).toInt()
}
