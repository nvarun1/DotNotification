/*
 * Dot Notification
 * LoadingTips.kt: Tips shown while the app list loads.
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
import kotlin.math.abs
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private val TIPS = listOf(
    R.string.tip1, R.string.tip2, R.string.tip3, R.string.tip4, R.string.tip5,
    R.string.tip6, R.string.tip7, R.string.tip8, R.string.tip9, R.string.tip10, R.string.tip11,
    R.string.tip12, R.string.tip13, R.string.tip14, R.string.tip15, R.string.tip16, R.string.tip17,
)

/**
 * Shown on later launches while the app list loads: the pulsing dot and a tip that changes every
 * few seconds. Drawn in the user's chosen theme, so the app opens in that theme from the first frame.
 */
@Composable
fun LoadingTips(lights: List<Int> = emptyList()) {
    val s = LocalSkin.current
    // Start on a random tip so repeat visitors don't always read the same one first.
    var index by rememberSaveable { mutableIntStateOf(Random.nextInt(TIPS.size)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3200)
            index = (index + 1) % TIPS.size
        }
    }

    Box(Modifier.fillMaxSize().background(s.bg).systemBarsPadding()) {
        Column(
            // In the upper part of the screen, well clear of the tip card at the bottom.
            Modifier.align(Alignment.TopCenter).padding(top = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The rings spread to the edge of this box, so the text sits below it, never inside.
            PingDot(colors = lights.map { androidx.compose.ui.graphics.Color(it) }, size = 220.dp, onLight = !s.dark)
            Spacer(Modifier.size(12.dp))
            LoadingLabel()
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 48.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(s.surface)
                .border(1.dp, s.border, RoundedCornerShape(20.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = s.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.tip_label), color = s.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
            }
            AnimatedContent(
                targetState = index,
                transitionSpec = { (fadeIn() + slideInVertically { it / 6 }) togetherWith fadeOut() },
                label = "tip",
            ) { i ->
                Text(
                    stringResource(TIPS[i]),
                    color = s.text,
                    fontSize = 17.sp,
                    lineHeight = 24.sp,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp), // room for 4 lines, so the card keeps its size between tips
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TIPS.indices.forEach { k ->
                    Box(
                        Modifier
                            .size(width = if (k == index) 20.dp else 6.dp, height = 6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (k == index) s.text else s.border),
                    )
                }
            }
        }
    }
}

/** "Loading your apps" with three dots that light up one after another. */
@Composable
private fun LoadingLabel() {
    val s = LocalSkin.current
    val loadingText = stringResource(R.string.loading_apps)
    val t by androidx.compose.animation.core.rememberInfiniteTransition(label = "dots").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1200, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "dots",
    )
    Row(
        Modifier.semantics(mergeDescendants = true) { contentDescription = loadingText },
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(loadingText, color = s.muted, fontSize = 15.sp)
        repeat(3) { i ->
            // Each dot brightens in turn, a third of a beat after the one before, then fades.
            val phase = ((t - i / 3f) % 1f + 1f) % 1f
            val glow = if (phase < 0.5f) 1f - abs(phase - 0.25f) * 4f else 0f
            val g = glow.coerceIn(0f, 1f)
            Text(
                ".", fontSize = 15.sp, fontWeight = FontWeight.Bold,
                color = androidx.compose.ui.graphics.lerp(s.muted, s.text, g),
                modifier = Modifier.alpha(0.2f + 0.8f * g),
            )
        }
    }
}

