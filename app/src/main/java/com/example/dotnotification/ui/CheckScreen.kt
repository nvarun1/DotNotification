package com.example.dotnotification.ui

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
import com.example.dotnotification.data.LedPrefs
import com.example.dotnotification.led.LedController
import com.example.dotnotification.led.TestLight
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
    val brand = remember { BrandHelp.forThisPhone(ctx) }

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

    // The checks, worst first in the summary.
    val accessOk = permissions.notificationAccess && connected
    val checks = listOf(
        accessOk, permissions.overlay, permissions.batteryUnrestricted, settings.master, colors.isNotEmpty(),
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
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = s.text)
            }
            Text(
                s.headingText("Is everything working?"), color = s.text, fontFamily = s.heading,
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
                            testFailed -> "The test light didn't arrive"
                            problems == 0 -> "Everything looks good"
                            problems == 1 -> "1 thing needs attention"
                            else -> "$problems things need attention"
                        },
                        color = s.text, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    )
                    Text(
                        when {
                            testFailed -> "See the steps below to keep the app running."
                            problems > 0 -> "Fix it below, then send a test light."
                            testPassed -> "The test light came through."
                            else -> "Send a test light below to be sure."
                        },
                        color = s.muted, fontSize = 13.sp,
                    )
                }
            }

            // Checks
            Label("Checks")
            Column(Modifier.fillMaxWidth().skinSurface().padding(horizontal = 16.dp, vertical = 6.dp)) {
                CheckRow(
                    "Notification access",
                    when {
                        !permissions.notificationAccess -> "Needed to know when a notification arrives."
                        !connected -> "Turned on, but Android has paused it. Turn it off and on again."
                        else -> "On and listening."
                    },
                    if (accessOk) Status.Ok else Status.Problem,
                    if (permissions.notificationAccess) "Open" else "Turn on",
                ) { Permissions.openNotificationAccess(ctx) }
                RowDivider()
                CheckRow(
                    "Display over other apps",
                    if (permissions.overlay) "Can draw the light on screen." else "Needed to draw the light on screen.",
                    if (permissions.overlay) Status.Ok else Status.Problem, "Allow",
                ) { Permissions.openOverlay(ctx) }
                RowDivider()
                CheckRow(
                    "Unrestricted battery",
                    if (permissions.batteryUnrestricted) "Android won't stop the app to save battery."
                    else "Android may stop the app in the background to save battery.",
                    if (permissions.batteryUnrestricted) Status.Ok else Status.Problem, "Allow",
                ) { Permissions.openBattery(ctx) }
                RowDivider()
                CheckRow(
                    "Light switched on",
                    if (settings.master) "The main switch at the top is on." else "The main switch at the top is off.",
                    if (settings.master) Status.Ok else Status.Problem, "Turn on",
                ) { vm.update(settings.copy(master = true)) }
                RowDivider()
                CheckRow(
                    "Apps with a light",
                    if (colors.isEmpty()) "No app has a colour yet. Pick some on the Apps tab."
                    else "${colors.size} ${if (colors.size == 1) "app glows" else "apps glow"} when they notify.",
                    if (colors.isEmpty()) Status.Problem else Status.Ok, null,
                ) {}
                RowDivider()
                CheckRow(
                    "Last notification received",
                    if (lastHeard == 0L) "None yet since this check was added." else "${agoText(now - lastHeard)}. The app is listening in the background.",
                    Status.Info, null,
                ) {}
            }

            // Test light
            Label("Test light")
            Column(
                Modifier.fillMaxWidth().skinSurface().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Dot Notification sends itself a notification. If the light glows, the whole chain works: " +
                        "Android delivers notifications, the app is running, and it can draw.",
                    color = s.muted, fontSize = 13.sp, lineHeight = 19.sp,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("Send a test light") { test(screenOff = false) }
                    OutlineButton("Test screen-off light") { test(screenOff = true) }
                }
                val result = when {
                    blocked -> "Dot Notification isn't allowed to post notifications, so it can't send itself a test. " +
                        "Allow notifications for the app, then try again." to Status.Problem
                    r == null -> null
                    testPassed && r.screenOff -> "It arrived. If the screen woke up with the light, the screen-off light works." to Status.Ok
                    testPassed -> (
                        if (settings.showWhileUsing) "It arrived, and the light should be glowing at the top of your screen now."
                        else "It arrived. The light doesn't show while you use the phone, because that's turned off on the Light tab."
                        ) to Status.Ok
                    testFailed -> "The test didn't reach Dot Notification. Turn notification access off and on again, " +
                        "then follow the steps for your phone below." to Status.Problem
                    r.screenOff && waitedMs < 0 -> "Lock your phone now. In ${(-waitedMs + 999) / 1000} seconds the screen " +
                        "should wake with the light. Unlock to come back here." to Status.Info
                    else -> "Waiting for the test notification…" to Status.Info
                }
                if (result != null) {
                    Row(verticalAlignment = Alignment.Top) {
                        StatusBadge(result.second)
                        Spacer(Modifier.width(10.dp))
                        Text(result.first, color = s.text, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                }
                if (blocked) {
                    OutlineButton("Notification settings") {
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
                Label("For your ${brand.name} phone")
                Column(Modifier.fillMaxWidth().skinSurface().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(
                        (if (brand.software.isNotEmpty()) "${brand.software} " else "Your phone ") +
                            "can stop apps in the background to save battery, and then the light quietly stops. " +
                            "Android can't check these settings for us, so tick each step once it's done.",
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
                        "More help for ${brand.name} phones ›",
                        color = s.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
                            BrandHelp.open(ctx, listOf(Intent(Intent.ACTION_VIEW, Uri.parse("https://dontkillmyapp.com/" + brand.guide))))
                        }.padding(vertical = 14.dp),
                    )
                }
            }

            // Good to know
            Label("Good to know")
            Text(
                "• The light stops when you unlock the phone, tap the black screen, press power, or clear the notification.\n" +
                    "• Quiet hours keep the screen dark on purpose; the light comes back when they end.\n" +
                    "• After a phone update, check this page again: updates sometimes reset these settings.",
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
    Text(s.labelText(text), style = labelStyle(), modifier = Modifier.padding(top = 14.dp, start = 4.dp))
}

@Composable
private fun RowDivider() = HorizontalDivider(color = LocalSkin.current.border)

@Composable
private fun StatusBadge(status: Status) {
    val s = LocalSkin.current
    val (bg, fg, mark) = when (status) {
        Status.Ok -> Triple(s.accent, s.onAccent, "✓")
        Status.Problem -> Triple(Color(0xFFE5484D), Color.White, "!")
        Status.Info -> Triple(Color.Transparent, s.muted, "i")
    }
    Box(
        Modifier.size(24.dp).clip(CircleShape).background(bg)
            .then(if (status == Status.Info) Modifier.border(1.dp, s.border, CircleShape) else Modifier)
            .semantics { contentDescription = status.name },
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
    val s = LocalSkin.current
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.Top) {
        // The tick box: tap to mark the step done.
        Box(
            Modifier.size(26.dp).clip(RoundedCornerShape(8.dp))
                .background(if (done) s.accent else Color.Transparent)
                .border(1.5.dp, if (done) s.accent else s.muted, RoundedCornerShape(8.dp))
                .clickable(role = Role.Checkbox) { onDone(!done) }
                .semantics { contentDescription = if (done) "Done" else "Not done" },
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(Icons.Default.Check, null, tint = s.onAccent, modifier = Modifier.size(17.dp))
            else Text("$n", color = s.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(step.title, color = if (done) s.muted else s.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(step.how, color = s.muted, fontSize = 13.sp, lineHeight = 18.sp)
            if (step.pages.isNotEmpty()) OutlineButton("Open settings", onOpen)
        }
    }
}

@Composable
private fun OutlineButton(text: String, onClick: () -> Unit) {
    val s = LocalSkin.current
    val shape = if (s.radius < 6.dp) RoundedCornerShape(s.radius) else RoundedCornerShape(50)
    Box(
        Modifier.height(40.dp).clip(shape).border(1.dp, s.muted, shape)
            .clickable(onClick = onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(s.labelText(text), color = s.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, fontFamily = s.label)
    }
}

private fun agoText(ms: Long): String {
    val min = ms / 60_000L
    return when {
        min < 1 -> "Just now"
        min < 60 -> "$min min ago"
        min < 24 * 60 -> "${min / 60} h ago"
        else -> "${min / (24 * 60)} days ago"
    }
}
