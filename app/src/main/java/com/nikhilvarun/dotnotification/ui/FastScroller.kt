/*
 * Dot Notification
 * FastScroller.kt: The letter scroller beside the app list.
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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * A draggable scroll handle for a long [LazyColumn]. It appears while the list moves, can be
 * grabbed anywhere along the right edge, and shows [sectionOf] the row under the finger in a
 * bubble (for example the first letter of an app name).
 */
@Composable
fun FastScroller(
    state: LazyListState,
    itemCount: Int,
    sectionOf: (Int) -> String,
    modifier: Modifier = Modifier,
) {
    if (itemCount < 2) return

    var dragging by remember { mutableStateOf(false) }
    var target by remember { mutableIntStateOf(-1) }
    var visible by remember { mutableStateOf(false) }
    // A tick each time the bubble's letter changes, like a scroll wheel's detents.
    val haptic by androidx.compose.runtime.rememberUpdatedState(rememberHaptic())
    val section by androidx.compose.runtime.rememberUpdatedState(sectionOf)
    var lastSection by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(target) { if (target >= 0) state.scrollToItem(target) }

    // Show while scrolling or dragging; fade out a moment after.
    val active = state.isScrollInProgress || dragging
    LaunchedEffect(active) {
        if (active) visible = true else { delay(1200); visible = false }
    }
    val alpha by animateFloatAsState(if (visible) 1f else 0f, tween(200), label = "scroller")

    // Where the thumb sits, from 0 (top) to 1 (bottom).
    val progress by remember(itemCount) {
        derivedStateOf {
            val info = state.layoutInfo
            val shown = info.visibleItemsInfo.size.coerceAtLeast(1)
            val last = (itemCount - shown).coerceAtLeast(1)
            if (dragging && target >= 0) (target.toFloat() / (itemCount - 1)).coerceIn(0f, 1f)
            else (state.firstVisibleItemIndex.toFloat() / last).coerceIn(0f, 1f)
        }
    }

    BoxWithConstraints(modifier.fillMaxHeight().width(28.dp)) {
        val density = LocalDensity.current
        val thumbH = 48.dp
        val travel = with(density) { (maxHeight - thumbH).toPx() }
        val thumbY = (progress * travel).roundToInt()

        Box(
            Modifier.fillMaxHeight().width(28.dp).pointerInput(itemCount) {
                fun jump(y: Float) {
                    val f = (y / size.height).coerceIn(0f, 1f)
                    target = (f * (itemCount - 1)).roundToInt()
                    val now = section(target)
                    if (now != lastSection) {
                        // The grab itself gives a firmer tap; each new letter after it a tick.
                        haptic(if (lastSection == null) Haptic.Tap else Haptic.Tick)
                        lastSection = now
                    }
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    dragging = true
                    visible = true
                    jump(down.position.y)
                    down.consume()
                    drag(down.id) { jump(it.position.y); it.consume() }
                    dragging = false
                    lastSection = null
                }
            },
        )

        // Thumb. With gesture navigation the screen edge means "back", so tell the system to
        // leave the thumb's area to us (Android allows this for small areas like this one).
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(0, thumbY) }
                .size(width = 28.dp, height = thumbH)
                .systemGestureExclusion(),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                Modifier
                    .padding(end = 4.dp)
                    .size(width = 6.dp, height = thumbH)
                    .alpha(alpha)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (dragging) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    ),
            )
        }

        // Letter bubble beside the thumb while dragging
        if (dragging && target in 0 until itemCount) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(with(density) { -40.dp.roundToPx() }, thumbY) }
                    .requiredSize(56.dp) // wider than the 28dp strip it sits in
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    sectionOf(target),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}
