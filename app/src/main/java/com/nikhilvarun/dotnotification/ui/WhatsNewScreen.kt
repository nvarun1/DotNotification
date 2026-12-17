/*
 * Dot Notification
 * WhatsNewScreen.kt: The "What's new" screen after an update.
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

import android.content.Context
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikhilvarun.dotnotification.R

/**
 * Every version's changes, newest first: a running record of how far the app has come. Opens by
 * itself once after an update (never on a fresh install: the welcome tour covers that), and any
 * time from About.
 *
 * To announce a new version: raise versionCode and versionName in app/build.gradle.kts and add a
 * [Version] at the top of [VERSIONS], with its strings. Never remove the older ones.
 */
object WhatsNew {
    data class Item(val emoji: String, @StringRes val title: Int, @StringRes val detail: Int)
    data class Version(val name: String, val items: List<Item>)

    val VERSIONS = listOf(
        Version(
            "1.2",
            listOf(
                Item("🌙", R.string.new12_sleep, R.string.new12_sleep_about),
                Item("👆", R.string.new12_tap, R.string.new12_tap_about),
                Item("📳", R.string.new12_haptics, R.string.new12_haptics_about),
                Item("✅", R.string.new12_check, R.string.new12_check_about),
                Item("📦", R.string.new12_share, R.string.new12_share_about),
            ),
        ),
        Version(
            "1.1",
            listOf(
                Item("🇮🇳", R.string.new_hindi, R.string.new_hindi_about),
                Item("🌍", R.string.new_world, R.string.new_world_about),
                Item("♿", R.string.new_a11y, R.string.new_a11y_about),
                Item("✨", R.string.new_whats_new, R.string.new_whats_new_about),
            ),
        ),
        Version(
            "1.0",
            listOf(Item("🚀", R.string.new10_start, R.string.new10_start_about)),
        ),
    )

    fun versionCode(ctx: Context): Long = try {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()
    } catch (_: Exception) {
        0L
    }

    fun versionName(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName.orEmpty()
    } catch (_: Exception) {
        ""
    }
}

@Composable
fun WhatsNewScreen(onDone: () -> Unit) {
    val s = LocalSkin.current
    Column(Modifier.fillMaxSize().background(s.bg).statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HIconButton(onClick = onDone) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = s.text)
            }
            Text(
                s.headingText(stringResource(R.string.whats_new)),
                fontFamily = s.heading, fontWeight = s.headingWeight, fontStyle = s.headingStyle,
                fontSize = 26.sp, color = s.text,
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        ) {
            WhatsNew.VERSIONS.forEachIndexed { v, version ->
            Text(
                s.labelText(
                    stringResource(R.string.whats_new_version, version.name) +
                        if (v == 0) " · " + stringResource(R.string.whats_new_latest) else "",
                ),
                style = labelStyle(),
                modifier = Modifier.padding(top = if (v == 0) 12.dp else 24.dp, bottom = 10.dp, start = 4.dp),
            )
            Column(
                Modifier.fillMaxWidth().skinSurface().padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                version.items.forEachIndexed { i, item ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(s.border))
                    val title = stringResource(item.title)
                    val detail = stringResource(item.detail)
                    Row(
                        // Read as one item: "Hindi. The app now speaks Hindi…"
                        Modifier.fillMaxWidth().padding(vertical = 14.dp).semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(s.accent.copy(alpha = if (s.dark) 0.22f else 0.14f))
                                .clearAndSetSemantics { },
                            contentAlignment = Alignment.Center,
                        ) { Text(item.emoji, fontSize = 20.sp) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, color = s.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text(detail, color = s.muted, fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    }
                }
            }
            }
            Spacer(Modifier.height(16.dp))
        }
        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            PrimaryButton(stringResource(R.string.got_it), onDone)
        }
    }
}
