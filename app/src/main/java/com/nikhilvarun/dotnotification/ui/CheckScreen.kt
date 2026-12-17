/*
 * Dot Notification
 * CheckScreen.kt: The "Is everything working?" screen with checks and fixes.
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

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.heading
import com.nikhilvarun.dotnotification.R
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nikhilvarun.dotnotification.data.LedPrefs
import com.nikhilvarun.dotnotification.led.LedController
import com.nikhilvarun.dotnotification.led.TestLight
import kotlinx.coroutines.delay

private enum class Status { Ok, Problem, Info }

/** A test in progress or finished: [screenOff] tests wait for the phone to be locked. */
private data class TestRun(val screenOff: Boolean, val startedAt: Long)

private const val SCREEN_OFF_DELAY_MS = 10_000L

/**
 * "Is everything working?": checks what the app can check by itself, sends a real test
 * notification through the whole chain, and lists the extra steps this phone's maker needs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CheckScreen(vm: MainViewModel, onBack: () -> Unit) {
    val s = LocalSkin.current
    val ctx = LocalContext.current
    val prefs = remember { LedPrefs(ctx) }
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val colors by vm.colors.collectAsStateWithLifecycle()
    val heardAt by TestLight.heardAt.collectAsStateWithLifecycle()
    val brand = remember(androidx.compose.ui.platform.LocalConfiguration.current.locales) { BrandHelp.forThisPhone(ctx) }

    // Things Android doesn't announce (the listener connecting, settings changed elsewhere):
    // look again whenever the screen comes back, and every second while it's open.
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshPermissions(); tick++ }
    LaunchedEffect(Unit) { while (true) { delay(1000); tick++ } }
    val connected = remember(tick) { LedController.isListenerConnected }
    val lastHeard = remember(tick) { prefs.lastHeardAt }
    val now = remember(tick) { System.currentTimeMillis() }

    var run by remember { mutableStateOf<TestRun?>(null) }
    var blocked by remember { mutableStateOf(false) }
    var stepsDone by remember { mutableStateOf(brand?.steps.orEmpty().filter { prefs.stepDone(it.id) }.map { it.id }.toSet()) }

    fun startTest(screenOff: Boolean) {
        val delayMs = if (screenOff) SCREEN_OFF_DELAY_MS else 0L
        if (TestLight.send(ctx, delayMs)) {
            blocked = false
            run = TestRun(screenOff, System.currentTimeMillis())
        } else {
            blocked = true
        }
    }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startTest(screenOff = false) else blocked = true
    }
    fun test(screenOff: Boolean) {
        if (!TestLight.canPost(ctx) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !blocked) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startTest(screenOff)
        }
    }

    // Asking for notifications for the screen-off light: if Android won't ask again, open settings instead.
    val askForLight = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) com.nikhilvarun.dotnotification.led.ScreenOffLauncher.openFix(ctx, com.nikhilvarun.dotnotification.led.ScreenOffLauncher.Block.Notifications)
        vm.refreshPermissions()
    }

    // The checks, worst first in the summary.
    val accessOk = permissions.notificationAccess && connected
    val lightBlock = permissions.screenOffBlock
    val screenOffOk = !settings.screenOffLight || lightBlock == com.nikhilvarun.dotnotification.led.ScreenOffLauncher.Block.None
    val checks = listOf(
        accessOk, permissions.overlay, permissions.batteryUnrestricted, screenOffOk, settings.master, colors.isNotEmpty(),
    )
    val problems = checks.count { !it }
    val r = run
    val testPassed = r != null && heardAt >= r.startedAt
    val waitedMs = if (r == null) 0L else now - r.startedAt - (if (r.screenOff) SCREEN_OFF_DELAY_MS else 0L)
    val testFailed = r != null && !testPassed && waitedMs > 8_000L

    Column(Modifier.fillMaxSize().background(s.bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = s.text)
            }
            Text(
                s.headingText(stringResource(R.string.is_working)), color = s.text, fontFamily = s.heading,
                fontWeight = s.headingWeight, fontStyle = s.headingStyle, fontSize = 24.sp,
            )
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Summary
            val good = problems == 0 && !testFailed
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).skinSurface(selected = !good).padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (good) "✅" else "⚠️", fontSize = 30.sp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        when {
                            testFailed -> stringResource(R.string.check_test_failed)
                            problems == 0 -> stringResource(R.string.check_all_good)
                            else -> plural(R.plurals.check_problems, problems, problems)
                        },
                        color = s.text, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    )
                    Text(
                        when {
                            testFailed -> stringResource(R.string.check_sub_failed)
                            problems > 0 -> stringResource(R.string.check_sub_fix)
                            testPassed -> stringResource(R.string.check_sub_passed)
                            else -> stringResource(R.string.check_sub_send)
                        },
                        color = s.muted, fontSize = 13.sp,
                    )
                }
            }

            // Checks
            Label(stringResource(R.string.checks))
            Column(Modifier.fillMaxWidth().skinSurface().padding(horizontal = 16.dp, vertical = 6.dp)) {
                CheckRow(
                    stringResource(R.string.setup_access),
                    when {
                        !permissions.notificationAccess -> stringResource(R.string.setup_access_why)
                        !connected -> stringResource(R.string.check_access_paused)
                        else -> stringResource(R.string.check_access_ok)
                    },
                    if (accessOk) Status.Ok else Status.Problem,
                    if (permissions.notificationAccess) stringResource(R.string.open) else stringResource(R.string.turn_on),
                ) { Permissions.openNotificationAccess(ctx) }
                RowDivider()
                CheckRow(
                    stringResource(R.string.setup_overlay),
                    if (permissions.overlay) stringResource(R.string.check_overlay_ok) else stringResource(R.string.setup_overlay_why),
                    if (permissions.overlay) Status.Ok else Status.Problem, stringResource(R.string.allow),
                ) { Permissions.openOverlay(ctx) }
                RowDivider()
                CheckRow(
                    stringResource(R.string.setup_battery),
                    if (permissions.batteryUnrestricted) stringResource(R.string.check_battery_ok)
                    else stringResource(R.string.check_battery_bad),
                    if (permissions.batteryUnrestricted) Status.Ok else Status.Problem, stringResource(R.string.allow),
                ) { Permissions.openBattery(ctx) }
                RowDivider()
                // The screen-off light opens through a silent notification, so it needs notifications allowed.
                CheckRow(
                    stringResource(R.string.screen_off_channel),
                    when {
                        !settings.screenOffLight -> stringResource(R.string.check_screen_off_disabled)
                        lightBlock == com.nikhilvarun.dotnotification.led.ScreenOffLauncher.Block.Notifications -> stringResource(R.string.check_screen_off_notifications)
                        lightBlock == com.nikhilvarun.dotnotification.led.ScreenOffLauncher.Block.Channel -> stringResource(R.string.check_screen_off_channel)
                        lightBlock == com.nikhilvarun.dotnotification.led.ScreenOffLauncher.Block.FullScreen -> stringResource(R.string.check_screen_off_fullscreen)
                        else -> stringResource(R.string.check_screen_off_ok)
                    },
                    when {
                        !settings.screenOffLight -> Status.Info
                        screenOffOk -> Status.Ok
                        else -> Status.Problem
                    },
                    if (screenOffOk) null else stringResource(R.string.allow),
                ) {
                    if (lightBlock == com.nikhilvarun.dotnotification.led.ScreenOffLauncher.Block.Notifications &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !TestLight.canPost(ctx) &&
                        androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        askForLight.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        com.nikhilvarun.dotnotification.led.ScreenOffLauncher.openFix(ctx, lightBlock)
                    }
                }
                RowDivider()
                CheckRow(
                    stringResource(R.string.check_master),
                    if (settings.master) stringResource(R.string.check_master_on) else stringResource(R.string.check_master_off),
                    if (settings.master) Status.Ok else Status.Problem, stringResource(R.string.turn_on),
                ) { vm.update(settings.copy(master = true)) }
                RowDivider()
                CheckRow(
                    stringResource(R.string.check_apps),
                    if (colors.isEmpty()) stringResource(R.string.check_apps_none)
                    else plural(R.plurals.check_apps_glow, colors.size, colors.size),
                    if (colors.isEmpty()) Status.Problem else Status.Ok, null,
                ) {}
                RowDivider()
                CheckRow(
                    stringResource(R.string.check_last),
                    if (lastHeard == 0L) stringResource(R.string.check_last_none) else stringResource(R.string.check_last_ago, agoText(now - lastHeard)),
                    Status.Info, null,
                ) {}
            }

            // Test light
            Label(stringResource(R.string.test_light))
            Column(
                Modifier.fillMaxWidth().skinSurface().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.test_light_about),
                    color = s.muted, fontSize = 13.sp, lineHeight = 19.sp,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(stringResource(R.string.test_send)) { test(screenOff = false) }
                    OutlineButton(stringResource(R.string.test_screen_off)) { test(screenOff = true) }
                }
                val result = when {
                    blocked -> stringResource(R.string.test_blocked) to Status.Problem
                    r == null -> null
                    testPassed && r.screenOff -> stringResource(R.string.test_ok_screen_off) to Status.Ok
                    testPassed -> (
                        if (settings.showWhileUsing) stringResource(R.string.test_ok)
                        else stringResource(R.string.test_ok_hidden)
                        ) to Status.Ok
                    testFailed -> stringResource(R.string.test_failed) to Status.Problem
                    r.screenOff && waitedMs < 0 -> plural(R.plurals.test_lock_now, ((-waitedMs + 999) / 1000).toInt(), ((-waitedMs + 999) / 1000).toInt()) to Status.Info
                    else -> stringResource(R.string.test_waiting) to Status.Info
                }
                if (result != null) {
                    Row(verticalAlignment = Alignment.Top) {
                        StatusBadge(result.second)
                        Spacer(Modifier.width(10.dp))
                        Text(result.first, color = s.text, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                }
                if (blocked) {
                    OutlineButton(stringResource(R.string.notification_settings)) {
                        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                        } else {
                            BrandHelp.appDetails(ctx)
                        }
                        BrandHelp.open(ctx, listOf(intent, BrandHelp.appDetails(ctx)))
                    }
                }
            }

            // Steps for this phone's maker
            if (brand != null) {
                Label(stringResource(R.string.for_your_phone, brand.name))
                Column(Modifier.fillMaxWidth().skinSurface().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(
                        (if (brand.software.isNotEmpty()) stringResource(R.string.brand_intro, brand.software) else stringResource(R.string.brand_intro_generic)),
                        color = s.muted, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(vertical = 10.dp),
                    )
                    brand.steps.forEachIndexed { i, step ->
                        RowDivider()
                        StepRow(i + 1, step, step.id in stepsDone, onOpen = { BrandHelp.open(ctx, step.pages) }) { done ->
                            prefs.setStepDone(step.id, done)
                            stepsDone = if (done) stepsDone + step.id else stepsDone - step.id
                        }
                    }
                    RowDivider()
                    Text(
                        stringResource(R.string.more_help, brand.name),
                        color = s.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
                            BrandHelp.open(ctx, listOf(Intent(Intent.ACTION_VIEW, Uri.parse("https://dontkillmyapp.com/" + brand.guide))))
                        }.padding(vertical = 14.dp),
                    )
                }
            }

            // Good to know
            Label(stringResource(R.string.good_to_know))
            Text(
                stringResource(R.string.good_to_know_text),
                color = s.muted, fontSize = 13.sp, lineHeight = 20.sp,
                modifier = Modifier.fillMaxWidth().skinSurface().padding(16.dp),
            )
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars).height(28.dp))
        }
    }
}

@Composable
private fun Label(text: String) {
    val s = LocalSkin.current
    Text(s.labelText(text), style = labelStyle(), modifier = Modifier.padding(top = 14.dp, start = 4.dp).semantics { heading() })
}

@Composable
private fun RowDivider() = HorizontalDivider(color = LocalSkin.current.border)

@Composable
private fun StatusBadge(status: Status) {
    val statusText = stringResource(
        when (status) { Status.Ok -> R.string.status_ok; Status.Problem -> R.string.status_problem; Status.Info -> R.string.status_info },
    )
    val s = LocalSkin.current
    val (bg, fg, mark) = when (status) {
        Status.Ok -> Triple(s.accent, s.onAccent, "✓")
        Status.Problem -> Triple(Color(0xFFE5484D), Color.White, "!")
        Status.Info -> Triple(Color.Transparent, s.muted, "i")
    }
    Box(
        Modifier.size(24.dp).clip(CircleShape).background(bg)
            .then(if (status == Status.Info) Modifier.border(1.dp, s.border, CircleShape) else Modifier)
            .semantics { contentDescription = statusText },
        contentAlignment = Alignment.Center,
    ) {
        if (status == Status.Ok) Icon(Icons.Default.Check, null, tint = fg, modifier = Modifier.size(15.dp))
        else Text(mark, color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
private fun CheckRow(title: String, detail: String, status: Status, action: String?, onAction: () -> Unit) {
    val s = LocalSkin.current
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        StatusBadge(status)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = s.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(detail, color = s.muted, fontSize = 13.sp, lineHeight = 18.sp)
        }
        if (status == Status.Problem && action != null) {
            Spacer(Modifier.width(10.dp))
            PrimaryButton(action, onAction)
        }
    }
}

@Composable
private fun StepRow(n: Int, step: BrandStep, done: Boolean, onOpen: () -> Unit, onDone: (Boolean) -> Unit) {
    val doneText = stringResource(R.string.done)
    val notDoneText = stringResource(R.string.not_done)
    val s = LocalSkin.current
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.Top) {
        // The tick box: tap to mark the step done.
        Box(
            Modifier.size(26.dp).clip(RoundedCornerShape(8.dp))
                .background(if (done) s.accent else Color.Transparent)
                .border(1.5.dp, if (done) s.accent else s.muted, RoundedCornerShape(8.dp))
                .clickable(role = Role.Checkbox) { onDone(!done) }
                .semantics { contentDescription = if (done) doneText else notDoneText },
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(Icons.Default.Check, null, tint = s.onAccent, modifier = Modifier.size(17.dp))
            else Text("$n", color = s.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(step.title, color = if (done) s.muted else s.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(step.how, color = s.muted, fontSize = 13.sp, lineHeight = 18.sp)
            if (step.pages.isNotEmpty()) OutlineButton(stringResource(R.string.open_settings), onOpen)
        }
    }
}

@Composable
private fun OutlineButton(text: String, onClick: () -> Unit) {
    val s = LocalSkin.current
    val shape = if (s.radius < 6.dp) RoundedCornerShape(s.radius) else RoundedCornerShape(50)
    Box(
        Modifier.heightIn(min = 40.dp).clip(shape).border(1.dp, s.muted, shape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(s.labelText(text), color = s.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, fontFamily = s.label)
    }
}

@Composable
private fun agoText(ms: Long): String {
    val min = (ms / 60_000L).toInt()
    return when {
        min < 1 -> stringResource(R.string.just_now_cap)
        min < 60 -> stringResource(R.string.min_ago, min)
        min < 24 * 60 -> stringResource(R.string.hours_ago, min / 60)
        else -> plural(R.plurals.days_ago, min / (24 * 60), min / (24 * 60))
    }
}
