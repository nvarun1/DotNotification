/*
 * Dot Notification
 * WelcomeScreen.kt: The welcome tour shown the first time.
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

import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.nikhilvarun.dotnotification.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.filled.Lock
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

private const val PAGES = 5

/** First-launch welcome: what the app does, the colour idea, the privacy promise, then the two permissions. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WelcomeScreen(vm: MainViewModel) {
    val pager = rememberPagerState(pageCount = { PAGES })
    val scope = rememberCoroutineScope()
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    fun go(page: Int) = scope.launch { pager.animateScrollToPage(page) }

    // System back steps to the previous page; on the first page it leaves the app as usual.
    BackHandler(enabled = pager.currentPage > 0) { go(pager.currentPage - 1) }

    Column(Modifier.fillMaxSize().background(Launch.Background).systemBarsPadding()) {
        // Top bar: Back on later pages, Skip before the last one.
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (pager.currentPage > 0) {
                HTextButton(onClick = { go(pager.currentPage - 1) }) { Text(stringResource(R.string.back), color = Launch.Muted, fontSize = 15.sp) }
            }
            Spacer(Modifier.weight(1f))
            if (pager.currentPage < PAGES - 1) {
                HTextButton(onClick = { go(PAGES - 1) }) { Text(stringResource(R.string.skip), color = Launch.Muted, fontSize = 15.sp) }
            }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            Column(Modifier.fillMaxSize().padding(horizontal = 28.dp)) {
                when (page) {
                    0 -> Page(
                        title = stringResource(R.string.welcome1_title),
                        body = stringResource(R.string.welcome1_body),
                    ) { PhoneWithDot() }
                    1 -> Page(
                        title = stringResource(R.string.welcome2_title),
                        body = stringResource(R.string.welcome2_body),
                    ) { SampleApps() }
                    2 -> ThemePage(vm)
                    3 -> PrivacyPage()
                    else -> PermissionsPage(permissions)
                }
            }
        }

        // Bottom bar: page dots and the main button.
        Row(
            Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 16.dp, bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(PAGES) { k ->
                    Box(
                        Modifier
                            .size(width = if (k == pager.currentPage) 20.dp else 6.dp, height = 6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (k == pager.currentPage) Launch.Text else Launch.Track),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            val last = pager.currentPage == PAGES - 1
            val nextHaptic = rememberHaptic()
            // The screen-off light opens through a silent notification, so Android 13+ must allow
            // notifications: ask once on the way in. The app starts whatever the answer.
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val askNotifications = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
            ) { vm.finishOnboarding() }
            fun finish() {
                if (android.os.Build.VERSION.SDK_INT >= 33 &&
                    androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    vm.finishOnboarding()
                }
            }
            Button(
                onClick = { nextHaptic(Haptic.Tap); if (last) finish() else go(pager.currentPage + 1) },
                colors = ButtonDefaults.buttonColors(containerColor = Launch.Accent, contentColor = Launch.OnAccent),
                modifier = Modifier.heightIn(min = 52.dp),
            ) {
                Text(if (last) stringResource(R.string.get_started) else stringResource(R.string.next), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun Page(title: String, body: String, art: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { art() }
        Heading(title)
        Spacer(Modifier.height(14.dp))
        Text(body, color = Launch.Muted, fontSize = 16.sp, lineHeight = 24.sp)
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun Heading(text: String) =
    Text(text, color = Launch.Text, fontSize = 30.sp, lineHeight = 35.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })

/** A phone outline with the notification dot glowing beside the camera. */
@Composable
private fun PhoneWithDot() {
    Box(Modifier.size(width = 180.dp, height = 300.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val r = CornerRadius(32.dp.toPx())
            drawRoundRect(Color(0xFF0A0A0A), cornerRadius = r)
            drawRoundRect(Color(0xFF333333), cornerRadius = r, style = Stroke(2.dp.toPx()))
            drawRoundRect(
                Color(0xFF1F1F1F),
                topLeft = Offset(70.dp.toPx(), 14.dp.toPx()),
                size = Size(40.dp.toPx(), 8.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
        }
        PulsingDot(size = 36.dp, modifier = Modifier.offset(x = 105.dp, y = 0.dp))
    }
}

/** Three example rows showing logo-matched and custom colours. */
@Composable
private fun SampleApps() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SampleRow(stringResource(R.string.sample_chat), stringResource(R.string.row_logo_colour), tile = Color(0xFF2FFF7D), light = Color(0xFF2FFF7D))
        SampleRow(stringResource(R.string.sample_photo), stringResource(R.string.row_logo_colour), tile = Color(0xFFFF139F), light = Color(0xFFFF139F))
        SampleRow(stringResource(R.string.sample_work), stringResource(R.string.colour_custom_hex, "#FFC400"), tile = Color(0xFF3D9BFF), light = Color(0xFFFFC400))
    }
}

@Composable
private fun SampleRow(name: String, detail: String, tile: Color, light: Color) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Launch.Card).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(tile))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = Launch.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(detail, color = Launch.Muted, fontSize = 13.sp)
        }
        Box(
            Modifier.size(26.dp)
                .shadow(10.dp, CircleShape, ambientColor = light, spotColor = light)
                .clip(CircleShape)
                .background(light),
        )
    }
}

/** Before asking for notification access: what the app will and won't do with it. */
/**
 * Pick the app's look before first use. The choice is saved at once, and the app keeps opening in
 * it (loading screen included) until it is changed on the Theme screen.
 */
@Composable
private fun ThemePage(vm: MainViewModel) {
    val ctx = LocalContext.current
    val choice by vm.skinChoice.collectAsStateWithLifecycle()
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dots = listOf(Color(0xFF2FFF7D), Color(0xFFFF139F), Color(0xFF6E6BFF))
    val themes = buildList {
        if (Skins.hasMaterialYou) add(Skins.resolve(ctx, Skins.YOU, systemDark, null))
        addAll(Skins.all)
    }
    val picked = if (choice.auto) (if (systemDark) choice.darkId else choice.lightId) else choice.id
    val haptic = rememberHaptic()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(24.dp))
        Heading(stringResource(R.string.welcome_theme_title))
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.welcome_theme_body), color = Launch.Muted, fontSize = 16.sp, lineHeight = 24.sp)
        Spacer(Modifier.height(22.dp))
        // The cards label themselves in the host theme's colours: use a dark one to match this black page.
        androidx.compose.runtime.CompositionLocalProvider(LocalSkin provides Skins.default) {
            themes.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 18.dp)) {
                    pair.forEach { skin ->
                        ThemeCard(skin, dots, selected = skin.id == picked, modifier = Modifier.weight(1f)) {
                            haptic(Haptic.Tick)
                            // One theme from now on, also for the dark-mode slot it suits.
                            vm.setSkinChoice(
                                choice.copy(
                                    id = skin.id, auto = false,
                                    lightId = if (skin.dark) choice.lightId else skin.id,
                                    darkId = if (skin.dark) skin.id else choice.darkId,
                                ),
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PrivacyPage() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(24.dp))
        // A lock in a softly glowing circle.
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(Launch.Accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = Launch.Accent, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(20.dp))
        Heading(stringResource(R.string.welcome3_title))
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.welcome3_body),
            color = Launch.Muted,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        )
        Spacer(Modifier.height(22.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Launch.Card)
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            privacyPromises().forEachIndexed { i, (title, detail) ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Launch.Track.copy(alpha = 0.6f)))
                Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Launch.Accent,
                        modifier = Modifier.padding(top = 1.dp).size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(title, color = Launch.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(detail, color = Launch.Muted, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.welcome3_policy),
            color = Launch.Muted,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PermissionsPage(p: PermissionState) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(24.dp))
        Heading(stringResource(R.string.welcome4_title))
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.welcome4_body),
            color = Launch.Muted,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        )
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            PermissionRow(
                icon = { Icon(Icons.Outlined.Notifications, contentDescription = null, tint = Launch.Accent, modifier = Modifier.size(26.dp)) },
                title = stringResource(R.string.setup_access),
                detail = stringResource(R.string.welcome_access_why),
                granted = p.notificationAccess,
            ) { Permissions.openNotificationAccess(ctx) }
            PermissionRow(
                icon = { PhoneIcon() },
                title = stringResource(R.string.setup_overlay),
                detail = stringResource(R.string.welcome_overlay_why),
                granted = p.overlay,
            ) { Permissions.openOverlay(ctx) }
            if (!p.essentialsGranted) {
                Text(
                    stringResource(R.string.welcome_later),
                    color = Launch.Muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: @Composable () -> Unit,
    title: String,
    detail: String,
    granted: Boolean,
    onAllow: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Launch.Card).padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Launch.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(detail, color = Launch.Muted, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Spacer(Modifier.width(8.dp))
        if (granted) {
            Icon(Icons.Default.CheckCircle, contentDescription = stringResource(R.string.allowed), tint = Launch.Accent, modifier = Modifier.size(32.dp))
        } else {
            val allowHaptic = rememberHaptic()
            Button(
                onClick = { allowHaptic(Haptic.Tap); onAllow() },
                colors = ButtonDefaults.buttonColors(containerColor = Launch.Text, contentColor = Color.Black),
            ) { Text(stringResource(R.string.allow), fontWeight = FontWeight.SemiBold) }
        }
    }
}

/** A small phone with a dot, drawn to match the other icons' line style. */
@Composable
private fun PhoneIcon() {
    Canvas(Modifier.size(26.dp)) {
        val s = size.minDimension / 24f
        val stroke = Stroke(2f * s)
        drawRoundRect(
            Launch.Accent,
            topLeft = Offset(5f * s, 2f * s),
            size = Size(14f * s, 20f * s),
            cornerRadius = CornerRadius(2.5f * s),
            style = stroke,
        )
        drawCircle(Launch.Accent, radius = 1.8f * s, center = Offset(15f * s, 6f * s))
    }
}
