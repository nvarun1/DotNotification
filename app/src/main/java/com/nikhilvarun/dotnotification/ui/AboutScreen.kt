/*
 * Dot Notification
 * AboutScreen.kt: The About screen: language, backup, share, feedback, links and licences.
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

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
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
import com.nikhilvarun.dotnotification.R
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
@Composable
fun privacyPromises() = listOf(
    stringResource(R.string.promise_messages) to stringResource(R.string.promise_messages_about),
    stringResource(R.string.promise_local) to stringResource(R.string.promise_local_about),
    stringResource(R.string.promise_internet) to stringResource(R.string.promise_internet_about),
    stringResource(R.string.promise_ads) to stringResource(R.string.promise_ads_about),
)

/** About the app: who made it, privacy, permissions, help and legal notes. */
@Composable
fun AboutScreen(
    permissions: PermissionState,
    lights: List<Int>,
    onReplayWelcome: () -> Unit,
    onBack: () -> Unit,
    onWhatsNew: () -> Unit = {},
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
            title = { Text(s.headingText(stringResource(R.string.restore_confirm_title)), color = s.text) },
            text = {
                Text(
                    stringResource(R.string.restore_confirm_body),
                    color = s.muted, fontSize = 14.sp,
                )
            },
            confirmButton = {
                PrimaryButton(stringResource(R.string.restore)) {
                    restoreFrom = null
                    onRestore(uri) { backupNote = it }
                }
            },
            dismissButton = {
                HTextButton(onClick = { restoreFrom = null }) { Text(stringResource(R.string.cancel), color = s.text) }
            },
        )
    }

    Column(Modifier.fillMaxSize().background(s.bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = s.text)
            }
            Text(
                s.headingText(stringResource(R.string.about)),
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
                    s.headingText(stringResource(R.string.app_name)),
                    fontFamily = s.heading, fontWeight = s.headingWeight, fontStyle = s.headingStyle,
                    fontSize = 24.sp, color = s.text,
                )
                Text(s.labelText(stringResource(R.string.version, version)), style = labelStyle(), modifier = Modifier.padding(top = 4.dp))
                Text(
                    stringResource(R.string.app_tagline),
                    color = s.muted, fontSize = 14.sp, lineHeight = 20.sp,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            // 2. Made by
            if (AboutInfo.CREATOR.isNotBlank()) {
                Section(title = { MadeWithLoveTitle() }) {
                    CreatorRow(AboutInfo.CREATOR, stringResource(R.string.creator_role))
                }
            }

            // 3. Privacy
            Section(stringResource(R.string.language)) { LanguagePart() }
            Section(stringResource(R.string.your_privacy)) {
                privacyPromises().forEach { (title, detail) ->
                    Promise(title, detail)
                    Divider()
                }
                Expandable(stringResource(R.string.read_policy)) { PolicyText() }
            }

            // 4. Permissions
            Section(stringResource(R.string.permissions)) {
                PermissionLine(
                    stringResource(R.string.setup_access),
                    stringResource(R.string.perm_access_why),
                    permissions.notificationAccess,
                ) { Permissions.openNotificationAccess(ctx) }
                Divider()
                PermissionLine(
                    stringResource(R.string.setup_overlay),
                    stringResource(R.string.perm_overlay_why),
                    permissions.overlay,
                ) { Permissions.openOverlay(ctx) }
                Divider()
                PermissionLine(
                    stringResource(R.string.setup_battery),
                    stringResource(R.string.perm_battery_why),
                    permissions.batteryUnrestricted,
                ) { Permissions.openBattery(ctx) }
                Divider()
                PermissionLine(
                    stringResource(R.string.perm_location),
                    stringResource(R.string.perm_location_why),
                    permissions.location,
                ) { Permissions.openAppDetails(ctx) }
            }

            // Support
            Section(stringResource(R.string.backup_restore)) {
                ActionRow(
                    stringResource(R.string.backup_file),
                    stringResource(R.string.backup_file_about),
                ) { saveTo.launch(com.nikhilvarun.dotnotification.data.Backup.fileName()) }
                Divider()
                ActionRow(
                    stringResource(R.string.backup_share),
                    stringResource(R.string.backup_share_about),
                ) {
                    onShareBackup { intent, error ->
                        if (intent != null) ctx.startActivity(intent) else backupNote = error
                    }
                }
                Divider()
                ActionRow(stringResource(R.string.restore_file), stringResource(R.string.restore_file_about)) {
                    openFrom.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
                }
                backupNote?.let {
                    Divider()
                    Text(it, color = s.text, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(vertical = 12.dp))
                }
            }

            Section(stringResource(R.string.support_dev)) { SupportRow() }

            // 5. Help
            Section(stringResource(R.string.help_support)) {
                if (AboutInfo.CONTACT_EMAIL.isNotBlank()) {
                    ActionRow(stringResource(R.string.send_feedback), stringResource(R.string.send_feedback_about)) { sendFeedback(ctx, version) }
                    Divider()
                }
                ActionRow(stringResource(R.string.share_app), stringResource(R.string.share_app_about)) { share(ctx) }
                Divider()
                ActionRow(stringResource(R.string.whats_new), stringResource(R.string.whats_new_about)) { onWhatsNew() }
                Divider()
                ActionRow(stringResource(R.string.replay_tour), stringResource(R.string.replay_tour_about)) { confirmReplay = true }
            }

            // 6. Legal
            Section(stringResource(R.string.legal)) {
                Expandable(stringResource(R.string.licences)) {
                    Text(
                        stringResource(R.string.licences_text),
                        color = s.muted, fontSize = 13.sp, lineHeight = 19.sp,
                    )
                }
                Divider()
                Expandable(stringResource(R.string.disclaimer)) {
                    Text(
                        stringResource(R.string.disclaimer_text),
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
                        append(s.labelText(stringResource(R.string.made_with)))
                        withStyle(SpanStyle(color = Color(0xFFE53935))) { append("\u2764\uFE0F") }
                        append(s.labelText(stringResource(R.string.in_india)))
                        append("\uD83C\uDDEE\uD83C\uDDF3") // 🇮🇳 Indian flag
                    },
                    style = labelStyle(),
                )
                Text(
                    if (AboutInfo.CREATOR.isNotBlank()) "© 2026 ${AboutInfo.CREATOR}" else stringResource(R.string.app_name) + " · $version",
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
            title = { Text(stringResource(R.string.replay_confirm_title), color = s.text) },
            text = { Text(stringResource(R.string.replay_confirm_body), color = s.muted) },
            confirmButton = { PrimaryButton(stringResource(R.string.replay)) { confirmReplay = false; onReplayWelcome() } },
            dismissButton = { HTextButton(onClick = { confirmReplay = false }) { Text(stringResource(R.string.cancel), color = s.text) } },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val s = LocalSkin.current
    Section(title = { Text(s.labelText(title), style = labelStyle(), modifier = Modifier.semantics { heading() }) }, content = content)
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
            append(s.labelText(stringResource(R.string.made_with)))
            withStyle(SpanStyle(color = Color(0xFFE53935))) { append("\u2764\uFE0F") }
            append(s.labelText(stringResource(R.string.made_by)))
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
            contentDescription = stringResource(R.string.photo_of, name),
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
            s.labelText(if (granted) stringResource(R.string.allowed) else stringResource(R.string.not_allowed)),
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
            Text(stringResource(R.string.ps5), color = s.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(R.string.ps5_about),
                color = s.muted, fontSize = 13.sp, lineHeight = 18.sp,
            )
            if (url.isBlank()) {
                Text(stringResource(R.string.coming_soon), color = s.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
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
        Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).padding(vertical = 14.dp),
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
                contentDescription = if (open) stringResource(R.string.collapse) else stringResource(R.string.expand),
                tint = s.muted,
            )
        }
        AnimatedVisibility(open) { Box(Modifier.padding(bottom = 14.dp)) { content() } }
    }
}

@Composable
private fun PolicyText() {
    val s = LocalSkin.current
    val by = AboutInfo.CREATOR.ifBlank { stringResource(R.string.the_developer) }
    Text(
        stringResource(R.string.policy, AboutInfo.POLICY_DATE, by) +
            (if (AboutInfo.CONTACT_EMAIL.isNotBlank()) "\n\n" + stringResource(R.string.policy_contact) + "\n" + AboutInfo.CONTACT_EMAIL else ""),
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
        putExtra(Intent.EXTRA_SUBJECT, ctx.getString(R.string.feedback_subject))
        putExtra(Intent.EXTRA_TEXT, "\n\n—\n" + ctx.getString(R.string.version, version) + " · Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}")
    }
    try { ctx.startActivity(intent) } catch (_: ActivityNotFoundException) { }
}

private fun openLink(ctx: Context, url: String) {
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: ActivityNotFoundException) { }
}

/**
 * Shares Dot Notification: a line about it plus the app's own install file (APK), so a friend can
 * install it straight from WhatsApp, Nearby Share or Bluetooth.
 *
 * For now, while the app is not on the Play Store. Once it is, share a Play Store link instead:
 * a copy installed from Play is usually split into several files, and its base file alone won't install.
 * If this copy is split already, only the text is shared.
 */
private fun share(ctx: Context) {
    val text = ctx.getString(R.string.share_text)
    val title = ctx.getString(R.string.share_app)
    val info = ctx.applicationInfo
    if (!info.splitSourceDirs.isNullOrEmpty()) {
        shareText(ctx, text, title)
        return
    }
    val activity = ctx as? android.app.Activity
    // Copying ~10 MB takes a moment, so do it off the main thread.
    kotlin.concurrent.thread(name = "share-apk") {
        val uri = try {
            val dir = java.io.File(ctx.cacheDir, "share").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
            val apk = java.io.File(dir, "DotNotification-${WhatsNew.versionName(ctx)}.apk")
            java.io.File(info.sourceDir).copyTo(apk, overwrite = true)
            androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", apk)
        } catch (_: Exception) {
            null
        }
        val go = Runnable {
            if (uri == null) { shareText(ctx, text, title); return@Runnable }
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, text + "\n\n" + ctx.getString(R.string.share_install_hint))
                clipData = android.content.ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try { ctx.startActivity(Intent.createChooser(send, title)) } catch (_: ActivityNotFoundException) { shareText(ctx, text, title) }
        }
        if (activity != null) activity.runOnUiThread(go) else android.os.Handler(android.os.Looper.getMainLooper()).post(go)
    }
}

private fun shareText(ctx: Context, text: String, title: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try { ctx.startActivity(Intent.createChooser(send, title)) } catch (_: ActivityNotFoundException) { }
}

/**
 * The app's language: one row showing the current choice, which opens a list of every language
 * the app is in. Android 13 and later also offer this in Settings → Apps → Dot Notification → Language.
 */
@Composable
private fun LanguagePart() {
    val s = LocalSkin.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var chosen by remember { mutableStateOf(com.nikhilvarun.dotnotification.data.AppLanguage.current(ctx)) }
    var picking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Read here so the row redraws when the language changes in place.
    androidx.compose.ui.platform.LocalConfiguration.current
    val current = com.nikhilvarun.dotnotification.data.AppLanguage.options.firstOrNull { it.tag == chosen }
    androidx.compose.foundation.layout.Column(Modifier.padding(top = 12.dp)) {
        Text(stringResource(R.string.language_about), color = s.muted, fontSize = 13.sp, lineHeight = 18.sp)
        Row(
            Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button) { picking = true }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.app_language), color = s.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (current == null) stringResource(R.string.language_phone)
                    else current.nativeName + (com.nikhilvarun.dotnotification.data.AppLanguage.detail(current, ctx)?.let { " · $it" } ?: ""),
                    color = s.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = s.muted)
        }
    }
    if (picking) {
        LanguageDialog(chosen, onDismiss = { picking = false }) { tag ->
            picking = false
            if (tag == chosen) return@LanguageDialog
            chosen = tag
            // Let the list window close fully first: if Android removes it (and its dark shade) while it is
            // redrawing the screen in the new language, the screen flashes dark.
            // Android 13+ then swaps the text in place (MainActivity handles the change itself); older versions reopen the screen.
            scope.launch {
                kotlinx.coroutines.delay(320)
                if (com.nikhilvarun.dotnotification.data.AppLanguage.set(ctx, tag)) (ctx as? android.app.Activity)?.recreate()
            }
        }
    }
}

/** One scrolling list: the phone's language and English first, then the Indian languages, then the others, each under a heading. */
@Composable
private fun LanguageDialog(chosen: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val s = LocalSkin.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val all = com.nikhilvarun.dotnotification.data.AppLanguage.options
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = s.dialog,
        title = { Text(s.headingText(stringResource(R.string.choose_language)), color = s.text) },
        text = {
            Column(
                Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())
                    .selectableGroup(),
            ) {
                LanguageRow(stringResource(R.string.language_phone), stringResource(R.string.language_phone_about), chosen == "") { onPick("") }
                LanguageRow("English", null, chosen == "en") { onPick("en") }
                LanguageGroup(R.string.indian_languages, all.filter { it.indian }, chosen, onPick)
                LanguageGroup(R.string.other_languages, all.filter { !it.indian && it.tag != "en" }, chosen, onPick)
            }
        },
        confirmButton = {},
        dismissButton = { HTextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = s.text) } },
    )
}

@Composable
private fun LanguageGroup(title: Int, langs: List<com.nikhilvarun.dotnotification.data.AppLanguage.Option>, chosen: String, onPick: (String) -> Unit) {
    val s = LocalSkin.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Text(
        s.labelText(stringResource(title)), style = labelStyle(),
        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp).semantics { heading() },
    )
    langs.forEach { o ->
        LanguageRow(o.nativeName, com.nikhilvarun.dotnotification.data.AppLanguage.detail(o, ctx), chosen == o.tag) { onPick(o.tag) }
    }
}

@Composable
private fun LanguageRow(name: String, detail: String?, selected: Boolean, onClick: () -> Unit) {
    val s = LocalSkin.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, color = s.text, fontSize = 17.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
            if (detail != null) Text(detail, color = s.muted, fontSize = 13.sp)
        }
        if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = s.accent)
    }
}
