package com.example.dotnotification.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.example.dotnotification.R
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Who made the app. Fill these in before publishing; anything left blank is hidden.
 */
object AboutInfo {
    const val CREATOR = "Nikhil Kumar Varun"
    const val CONTACT_EMAIL = "iamnikhilvarun@gmail.com"    // shown as "Send feedback"; leave blank to hide
    const val GITHUB_URL = "https://github.com/nvarun1"
    const val LINKEDIN_URL = "https://www.linkedin.com/in/nikhil-kumar-varun/"
    const val POLICY_DATE = "16 December 2026"
    /** Where "Buy me a PS5" leads, such as a page with a UPI QR code. Blank: the row shows the message only. */
    const val SUPPORT_URL = ""
}

/** The privacy promises, shown on the welcome tour and in About. Keep them true to the code. */
val PrivacyPromises = listOf(
    "Never reads your messages" to "It only sees which app a notification came from. Never the title, the text or who sent it.",
    "Your notifications never leave your phone" to "Which apps notify you, your colours and your settings stay on this phone and are removed when you uninstall.",
    "Internet only for live weather, if you turn it on" to "Off unless you choose Live weather in Theme. Then only your approximate area (about 10 km) is sent to Open-Meteo for the forecast.",
    "No ads, no tracking, no account" to "There is nothing to sign up for and nothing is collected about you.",
)

/** About the app: who made it, privacy, permissions, help and legal notes. */
@Composable
fun AboutScreen(
    permissions: PermissionState,
    lights: List<Int>,
    onReplayWelcome: () -> Unit,
    onBack: () -> Unit,
    onBackup: (android.net.Uri, (String) -> Unit) -> Unit = { _, _ -> },
    onRestore: (android.net.Uri, (String) -> Unit) -> Unit = { _, _ -> },
    onShareBackup: ((android.content.Intent?, String?) -> Unit) -> Unit = {},
) {
    val s = LocalSkin.current
    val ctx = LocalContext.current
    // Backup and restore: the system file picker, so the user chooses where the file lives.
    var backupNote by remember { mutableStateOf<String?>(null) }
    var restoreFrom by remember { mutableStateOf<android.net.Uri?>(null) }
    val saveTo = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) onBackup(uri) { backupNote = it } }
    val openFrom = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) restoreFrom = uri }
    val version = remember { appVersion(ctx) }
    var confirmReplay by remember { mutableStateOf(false) }

    restoreFrom?.let { uri ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { restoreFrom = null },
            containerColor = s.dialog,
            title = { Text(s.headingText("Restore this backup?"), color = s.text) },
            text = {
                Text(
                    "Your current app colours and settings will be replaced by the ones in the file.",
                    color = s.muted, fontSize = 14.sp,
                )
            },
            confirmButton = {
                PrimaryButton("Restore") {
                    restoreFrom = null
                    onRestore(uri) { backupNote = it }
                }
            },
            dismissButton = {
                HTextButton(onClick = { restoreFrom = null }) { Text("Cancel", color = s.text) }
            },
        )
    }

    Column(Modifier.fillMaxSize().background(s.bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = s.text)
            }
            Text(
                s.headingText("About"),
                fontFamily = s.heading, fontWeight = s.headingWeight, fontStyle = s.headingStyle,
                fontSize = 26.sp, color = s.text,
            )
        }

        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            // 1. The app
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp).skinSurface().padding(vertical = 24.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // The same breathing, colour-cycling dot with ripples as the loading screen.
                PingDot(colors = lights.map { Color(it) }, size = 170.dp, onLight = !s.dark)
                Spacer(Modifier.height(0.dp))
                Text(
                    s.headingText("Dot Notification"),
                    fontFamily = s.heading, fontWeight = s.headingWeight, fontStyle = s.headingStyle,
                    fontSize = 24.sp, color = s.text,
                )
                Text(s.labelText("Version $version"), style = labelStyle(), modifier = Modifier.padding(top = 4.dp))
                Text(
                    "A notification light for phones that don't have one. " +
                        "Each app glows in its own colour, so you know who it is before you unlock.",
                    color = s.muted, fontSize = 14.sp, lineHeight = 20.sp,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            // 2. Made by
            if (AboutInfo.CREATOR.isNotBlank()) {
                Section(title = { MadeWithLoveTitle() }) {
                    CreatorRow(AboutInfo.CREATOR, "Designed and built Dot Notification")
                }
            }

            // 3. Privacy
            Section("Your privacy") {
                PrivacyPromises.forEach { (title, detail) ->
                    Promise(title, detail)
                    Divider()
                }
                Expandable("Read the full privacy policy") { PolicyText() }
            }

            // 4. Permissions
            Section("Permissions") {
                PermissionLine(
                    "Notification access",
                    "To know when an app posts a notification, so its light can glow.",
                    permissions.notificationAccess,
                ) { Permissions.openNotificationAccess(ctx) }
                Divider()
                PermissionLine(
                    "Display over other apps",
                    "To draw the small dot on top of whatever is on screen.",
                    permissions.overlay,
                ) { Permissions.openOverlay(ctx) }
                Divider()
                PermissionLine(
                    "Unrestricted battery",
                    "So Android doesn't stop the app in the background and miss a notification.",
                    permissions.batteryUnrestricted,
                ) { Permissions.openBattery(ctx) }
                Divider()
                PermissionLine(
                    "Approximate location",
                    "Only for Live weather in Theme, if you turn it on. Never needed for the light.",
                    permissions.location,
                ) { Permissions.openAppDetails(ctx) }
            }

            // Support
            Section("Backup and restore") {
                ActionRow(
                    "Back up to a file",
                    "Your app colours, blink patterns, light settings, quiet hours and theme",
                ) { saveTo.launch(com.example.dotnotification.data.Backup.fileName()) }
                Divider()
                ActionRow(
                    "Back up and share",
                    "Send it to yourself on WhatsApp, Gmail or Drive, or straight to your new phone",
                ) {
                    onShareBackup { intent, error ->
                        if (intent != null) ctx.startActivity(intent) else backupNote = error
                    }
                }
                Divider()
                ActionRow("Restore from a file", "For a new phone or after reinstalling") {
                    openFrom.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
                }
                backupNote?.let {
                    Divider()
                    Text(it, color = s.text, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(vertical = 12.dp))
                }
            }

            Section("Support the developer") { SupportRow() }

            // 5. Help
            Section("Help and support") {
                if (AboutInfo.CONTACT_EMAIL.isNotBlank()) {
                    ActionRow("Send feedback", "Report a problem or suggest an idea") { sendFeedback(ctx, version) }
                    Divider()
                }
                ActionRow("Share Dot Notification", "Tell a friend whose phone has no notification light") { share(ctx) }
                Divider()
                ActionRow("Replay the welcome tour", "See the introduction screens again") { confirmReplay = true }
            }

            // 6. Legal
            Section("Legal") {
                Expandable("Open-source licences") {
                    Text(
                        "Dot Notification is built with these open-source libraries, each under the Apache License 2.0:\n\n" +
                            "• Android Jetpack (AndroidX Core, Activity, Lifecycle, SplashScreen)\n" +
                            "• Jetpack Compose and Material 3\n" +
                            "• Kotlin and Kotlin Coroutines\n\n" +
                            "Apache License 2.0: www.apache.org/licenses/LICENSE-2.0\n\n" +
                            "Live weather data by Open-Meteo.com, licensed under CC BY 4.0 " +
                            "(creativecommons.org/licenses/by/4.0).",
                        color = s.muted, fontSize = 13.sp, lineHeight = 19.sp,
                    )
                }
                Divider()
                Expandable("Disclaimer") {
                    Text(
                        "Dot Notification is provided as is, without warranty. Burn-in protection moves the dot to spread " +
                            "wear across the screen; it reduces the risk of a permanent mark but cannot remove it entirely. " +
                            "Some phone makers stop background apps aggressively, which can delay or prevent the light.",
                        color = s.muted, fontSize = 13.sp, lineHeight = 19.sp,
                    )
                }
            }

            Column(
                Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    buildAnnotatedString {
                        append(s.labelText("Made with "))
                        withStyle(SpanStyle(color = Color(0xFFE53935))) { append("\u2764\uFE0F") }
                        append(s.labelText(" in India "))
                        append("\uD83C\uDDEE\uD83C\uDDF3") // 🇮🇳 Indian flag
                    },
                    style = labelStyle(),
                )
                Text(
                    if (AboutInfo.CREATOR.isNotBlank()) "© 2026 ${AboutInfo.CREATOR}" else "Dot Notification · $version",
                    style = labelStyle(),
                )
            }
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }

    if (confirmReplay) {
        AlertDialog(
            onDismissRequest = { confirmReplay = false },
            containerColor = s.dialog,
            title = { Text("Replay the welcome tour?", color = s.text) },
            text = { Text("Your colours and settings stay as they are.", color = s.muted) },
            confirmButton = { PrimaryButton("Replay") { confirmReplay = false; onReplayWelcome() } },
            dismissButton = { HTextButton(onClick = { confirmReplay = false }) { Text("Cancel", color = s.text) } },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val s = LocalSkin.current
    Section(title = { Text(s.labelText(title), style = labelStyle()) }, content = content)
}

@Composable
private fun Section(title: @Composable () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.padding(top = 22.dp, bottom = 10.dp, start = 4.dp)) { title() }
    Column(Modifier.fillMaxWidth().skinSurface().padding(horizontal = 16.dp, vertical = 4.dp)) { content() }
}

/** "Made with ❤️ by": the words follow the theme's label style, the heart is always red. */
@Composable
private fun MadeWithLoveTitle() {
    val s = LocalSkin.current
    val style = labelStyle()
    Text(
        buildAnnotatedString {
            append(s.labelText("Made with "))
            withStyle(SpanStyle(color = Color(0xFFE53935))) { append("\u2764\uFE0F") }
            append(s.labelText(" by"))
        },
        style = style,
    )
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(LocalSkin.current.border))
}

@Composable
private fun InfoRow(title: String, detail: String) {
    val s = LocalSkin.current
    Column(Modifier.padding(vertical = 14.dp)) {
        Text(title, color = s.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(detail, color = s.muted, fontSize = 13.sp)
    }
}

/** The creator: a round photo with a thin accent ring, then the name and a line of detail. */
@Composable
private fun CreatorRow(name: String, detail: String) {
    val s = LocalSkin.current
    Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.creator_photo),
            contentDescription = "Photo of $name",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(80.dp)
                .border(2.dp, s.accent, CircleShape)
                .padding(3.dp)
                .clip(CircleShape),
        )
        Spacer(Modifier.width(16.dp))
        Column {
            Text(name, color = s.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = s.muted, fontSize = 13.sp)
            val links = listOf(
                Triple("GitHub", AboutInfo.GITHUB_URL, R.drawable.ic_github),
                Triple("LinkedIn", AboutInfo.LINKEDIN_URL, R.drawable.ic_linkedin),
            ).filter { it.second.isNotBlank() }
            if (links.isNotEmpty()) {
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    links.forEach { (label, url, logo) -> LinkChip(label, url, logo) }
                }
            }
        }
    }
}

/** A small outlined pill that opens a profile in the browser. */
@Composable
private fun LinkChip(label: String, url: String, logo: Int) {
    val s = LocalSkin.current
    val ctx = LocalContext.current
    val shape = if (s.radius < 6.dp) androidx.compose.foundation.shape.RoundedCornerShape(s.radius) else CircleShape
    Row(
        Modifier
            .clip(shape)
            .border(1.dp, s.border, shape)
            .clickable { openLink(ctx, url) }
            .padding(start = 10.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // GitHub's mark is one colour and follows the text; LinkedIn keeps its own blue.
        Icon(
            painterResource(logo),
            contentDescription = null,
            tint = if (logo == R.drawable.ic_github) s.text else Color.Unspecified,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(label, color = s.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = s.muted, modifier = Modifier.size(16.dp))
    }
}

/** One privacy promise: a check in the accent colour, a title and a line of detail. */
@Composable
private fun Promise(title: String, detail: String) {
    val s = LocalSkin.current
    Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(s.accent), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Check, contentDescription = null, tint = s.onAccent, modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = s.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = s.muted, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun PermissionLine(title: String, why: String, granted: Boolean, onOpen: () -> Unit) {
    val s = LocalSkin.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = s.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(why, color = s.muted, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            s.labelText(if (granted) "Allowed" else "Not allowed"),
            style = labelStyle().copy(color = if (granted) s.text else s.muted),
        )
    }
}

/** "Buy me a PS5": a friendly note, and a link once [AboutInfo.SUPPORT_URL] is set. */
@Composable
private fun SupportRow() {
    val s = LocalSkin.current
    val ctx = LocalContext.current
    val url = AboutInfo.SUPPORT_URL
    Row(
        Modifier.fillMaxWidth()
            .then(if (url.isNotBlank()) Modifier.clickable { openLink(ctx, url) } else Modifier)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(s.accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) { Text("🎮", fontSize = 22.sp) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Buy me a PS5", color = s.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Dot Notification is free, with no ads, and always will be. If it helps you never miss a " +
                    "message, you can chip in towards my PS5 fund. Every bit makes me smile. 😄",
                color = s.muted, fontSize = 13.sp, lineHeight = 18.sp,
            )
            if (url.isBlank()) {
                Text("Coming soon", color = s.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
            }
        }
        if (url.isNotBlank()) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = s.muted)
        }
    }
}

@Composable
private fun ActionRow(title: String, detail: String, onClick: () -> Unit) {
    val s = LocalSkin.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = s.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = s.muted, fontSize = 13.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = s.muted)
    }
}

@Composable
private fun Expandable(title: String, content: @Composable () -> Unit) {
    val s = LocalSkin.current
    var open by rememberSaveable(title) { mutableStateOf(false) }
    Column {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, color = s.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Icon(
                if (open) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (open) "Collapse" else "Expand",
                tint = s.muted,
            )
        }
        AnimatedVisibility(open) { Box(Modifier.padding(bottom = 14.dp)) { content() } }
    }
}

@Composable
private fun PolicyText() {
    val s = LocalSkin.current
    val by = AboutInfo.CREATOR.ifBlank { "the developer" }
    Text(
        "Privacy policy · last updated ${AboutInfo.POLICY_DATE}\n\n" +
            "Dot Notification is made by $by. This policy explains what the app accesses and why.\n\n" +
            "What the app accesses\n" +
            "• Notifications: with your permission, the app is told when a notification is posted or removed. " +
            "It uses only the name of the app that posted it, to decide which colour to glow. It does not read, " +
            "store or show the title, text, images or sender of any notification.\n" +
            "• Installed apps: the app lists the apps on your phone so you can choose a colour for each. " +
            "The list stays on your phone.\n" +
            "• Display over other apps: used only to draw the light on screen.\n" +
            "• Proximity sensor (if Pocket and face-down is on): only to tell whether something covers the screen " +
            "while the screen-off light is waiting. Nothing is recorded.\n" +
            "• Battery level: read on the phone to show the charging and low-battery lights.\n" +
            "• Posting notifications (optional): only to send a test light when you tap Send a test light. " +
            "The test says only that it is a test, and is removed after two minutes.\n" +
            "• Approximate location (optional): only if you choose Live weather under Theme › Sky effects. " +
            "The app asks for approximate location, never precise.\n\n" +
            "What the app stores\n" +
            "Your chosen colours, theme and light settings, saved on your phone. Notification details are kept in " +
            "memory only while a light is showing, and are never written to storage. The app saves only the time " +
            "the last notification arrived (nothing about it), so the check screen can tell it's still running. " +
            "A backup file is made only when you tap Back up to a file, and is saved where you choose. It holds your " +
            "colours and settings, never anything about your notifications.\n\n" +
            "What the app shares\n" +
            "By default, nothing. The app contains no advertising or analytics, and never sends anything about " +
            "your notifications, your apps or your settings.\n\n" +
            "Live weather (optional, off by default)\n" +
            "If you choose Live weather, the app uses the internet for that alone. About every 45 minutes while " +
            "the app is open, it rounds your approximate position to about 10 km and sends only that to " +
            "Open-Meteo (open-meteo.com) to get the current weather. As with any internet request, Open-Meteo " +
            "also sees your IP address. The answer (for example \"rain\") and the time it was fetched are kept on " +
            "your phone. Open-Meteo's own terms and privacy policy apply to that request. Choose Seasons or Off " +
            "and no further requests are made.\n\n" +
            "Your choices\n" +
            "You can turn off notification access, or location, at any time in Android's settings, and switch " +
            "Live weather off under Theme. Uninstalling the app " +
            "removes everything it stored.\n\n" +
            "Children\n" +
            "The app collects no personal information from anyone, including children.\n\n" +
            "Changes\n" +
            "If this policy changes, the new version will be shown here with a new date." +
            (if (AboutInfo.CONTACT_EMAIL.isNotBlank()) "\n\nContact\n${AboutInfo.CONTACT_EMAIL}" else ""),
        color = s.muted, fontSize = 13.sp, lineHeight = 19.sp,
    )
}

private fun appVersion(ctx: Context): String = try {
    val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
    val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else {
        @Suppress("DEPRECATION") info.versionCode.toLong()
    }
    "${info.versionName} ($code)"
} catch (_: Exception) {
    "1.0"
}

private fun sendFeedback(ctx: Context, version: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(AboutInfo.CONTACT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, "Dot Notification feedback")
        putExtra(Intent.EXTRA_TEXT, "\n\n—\nApp version $version · Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}")
    }
    try { ctx.startActivity(intent) } catch (_: ActivityNotFoundException) { }
}

private fun openLink(ctx: Context, url: String) {
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: ActivityNotFoundException) { }
}

private fun share(ctx: Context) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            "Dot Notification brings back the notification light: a small glowing dot in each app's own colour.",
        )
    }
    ctx.startActivity(Intent.createChooser(send, "Share Dot Notification"))
}
