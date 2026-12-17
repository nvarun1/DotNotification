/*
 * Dot Notification
 * ThemeScreen.kt: The Theme screen: themes, sky effects and festivals.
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
import androidx.compose.foundation.selection.selectable
import com.nikhilvarun.dotnotification.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Switch
import androidx.compose.material3.HorizontalDivider
import com.nikhilvarun.dotnotification.data.Festivals
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import com.nikhilvarun.dotnotification.data.SkyMode
import com.nikhilvarun.dotnotification.data.Sky
import com.nikhilvarun.dotnotification.data.LiveWeather
import androidx.compose.ui.platform.LocalContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.Manifest
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pick how the app looks: one theme, or one for light mode and one for dark mode following the
 * system. Each card is a small live picture of the app in that theme, using your own light
 * colours. Nothing changes until Apply, except the sky, the theme maker's save and haptics.
 */
@Composable
fun ThemeScreen(
    current: SkinChoice,
    lights: List<Color>,
    onApply: (SkinChoice) -> Unit,
    onBack: () -> Unit,
    onSaveCustom: (CustomSkin) -> Unit = {},
    skyMode: SkyMode = SkyMode.Off,
    sky: Sky? = null,
    weatherAt: Long = 0L,
    onSkyMode: (SkyMode) -> Unit = {},
    skyPick: Sky = Sky.Sunny,
    onSkyPick: (Sky) -> Unit = {},
    festivals: Boolean = true,
    onFestivals: (Boolean) -> Unit = {},
    onTryFestival: (Sky?) -> Unit = {},
    haptics: Boolean = true,
    onHaptics: (Boolean) -> Unit = {},
) {
    val s = LocalSkin.current
    val ctx = LocalContext.current
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    // A festival being tried out only lasts while this screen is open.
    DisposableEffect(Unit) { onDispose { onTryFestival(null) } }
    var auto by rememberSaveable { mutableStateOf(current.auto) }
    var oneId by rememberSaveable { mutableStateOf(current.id) }
    var lightId by rememberSaveable { mutableStateOf(current.lightId) }
    var darkId by rememberSaveable { mutableStateOf(current.darkId) }
    /** With dark mode followed: 0 picks the light-mode theme, 1 the dark-mode theme. */
    var slot by rememberSaveable { mutableIntStateOf(if (systemDark) 1 else 0) }
    var making by rememberSaveable { mutableStateOf(false) }
    val dots = (lights + listOf(Color(0xFF2FFF7D), Color(0xFFFF139F), Color(0xFF6E6BFF))).take(3)

    val choice = SkinChoice(oneId, auto, lightId, darkId, current.custom)
    val changed = choice.copy(custom = null) != current.copy(custom = null)
    val pickedId = if (auto) (if (slot == 0) lightId else darkId) else oneId
    /** Material You is shown in the mode it will be used in. */
    val previewDark = if (auto) slot == 1 else systemDark
    fun skinFor(id: String) = Skins.resolve(ctx, id, previewDark, current.custom)
    fun pick(id: String) {
        if (!auto) oneId = id else if (slot == 0) lightId = id else darkId = id
    }

    if (making) {
        BackHandler { making = false }
        ThemeMaker(
            start = current.custom ?: CustomSkin.from(s, ACCENTS),
            dots = dots,
            onSave = {
                onSaveCustom(it)
                pick(Skins.CUSTOM)
                making = false
            },
            onCancel = { making = false },
        )
        return
    }

    Box(Modifier.fillMaxSize().background(s.bg)) {
    // Today's sky (or a festival being tried) behind this screen too.
    if (sky != null) SkyEffects(sky, s.dark)
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = s.text)
            }
            Text(
                s.headingText(stringResource(R.string.theme)),
                fontFamily = s.heading, fontWeight = s.headingWeight, fontStyle = s.headingStyle, fontSize = 26.sp, color = s.text,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(if (changed) stringResource(R.string.apply) else stringResource(R.string.done)) { if (changed) onApply(choice) else onBack() }
        }
        val scroll = rememberScrollState()
        // Turning haptics on reveals the strength choice at the very bottom: glide down so it's seen.
        var hapticsWasOn by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(haptics) }
        androidx.compose.runtime.LaunchedEffect(haptics) {
            if (haptics && !hapticsWasOn) {
                // Follow the card as it opens, then settle at the bottom.
                repeat(12) { scroll.scrollTo(scroll.maxValue); kotlinx.coroutines.delay(25) }
                scroll.animateScrollTo(scroll.maxValue)
            }
            hapticsWasOn = haptics
        }
        Column(Modifier.verticalScroll(scroll).padding(horizontal = 20.dp)) {
            Text(
                stringResource(R.string.theme_intro),
                color = s.muted, fontSize = 14.sp, lineHeight = 20.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
            SkySection(skyMode, sky, weatherAt, onSkyMode, skyPick, onSkyPick, festivals, onFestivals, onTryFestival)

            Spacer(Modifier.height(16.dp))
            DarkModePart(
                auto = auto,
                onAuto = {
                    auto = it
                    if (it) {
                        // Start from the theme in use, in the slot it suits.
                        if (skinFor(oneId).dark) darkId = oneId else lightId = oneId
                        slot = if (systemDark) 1 else 0
                    } else {
                        oneId = if (systemDark) darkId else lightId
                    }
                },
                slot = slot,
                onSlot = { slot = it },
                lightName = skinName(skinFor(lightId)),
                darkName = skinName(Skins.resolve(ctx, darkId, true, current.custom)),
            )

            Text(
                s.labelText(if (auto) (if (slot == 0) stringResource(R.string.themes_light) else stringResource(R.string.themes_dark)) else stringResource(R.string.themes)),
                style = labelStyle(),
                modifier = Modifier.padding(top = 22.dp, bottom = 12.dp, start = 4.dp),
            )
            // Made on the phone: Material You (Android 12+) and the theme maker's theme.
            val own = buildList {
                if (Skins.hasMaterialYou) add(skinFor(Skins.YOU))
                current.custom?.let { add(it.toSkin()) }
            }
            (own + Skins.all).chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 18.dp)) {
                    pair.forEach { skin ->
                        ThemeCard(skin, dots, selected = skin.id == pickedId, modifier = Modifier.weight(1f)) {
                            pick(skin.id)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // Theme maker
            Column(Modifier.fillMaxWidth().skinSurface().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(s.headingText(stringResource(R.string.make_own)), color = s.text, fontFamily = s.heading, fontWeight = s.headingWeight, fontStyle = s.headingStyle, fontSize = 18.sp)
                Text(
                    stringResource(R.string.make_own_about),
                    color = s.muted, fontSize = 13.sp, lineHeight = 18.sp,
                )
                PrimaryButton(if (current.custom == null) stringResource(R.string.make_theme) else stringResource(R.string.edit_theme)) { making = true }
            }

            // Haptics
            Spacer(Modifier.height(16.dp))
            // One card: the switch, and the strength choice under it while haptics are on.
            Column(Modifier.fillMaxWidth().skinSurface()) {
            Row(
                Modifier.fillMaxWidth().clickable { onHaptics(!haptics) }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.haptics), color = s.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(
                        stringResource(R.string.haptics_about),
                        color = s.muted, fontSize = 12.sp, lineHeight = 17.sp,
                    )
                }
                Spacer(Modifier.width(12.dp))
                HSwitch(checked = haptics, onCheckedChange = {
                    onHaptics(it)
                    // Felt straight away when turned on.
                    if (it) (ctx as? android.app.Activity)?.window?.decorView?.let { v -> Haptics.play(v, Haptic.Confirm) }
                })
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = haptics,
                enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut(),
            ) { HapticStrengthPicker() }
            }
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars).height(24.dp))
        }
    }
    }
}

/** Follow the system's dark mode, with a theme for each: the two slots choose which one the list picks. */
@Composable
private fun DarkModePart(
    auto: Boolean,
    onAuto: (Boolean) -> Unit,
    slot: Int,
    onSlot: (Int) -> Unit,
    lightName: String,
    darkName: String,
) {
    val s = LocalSkin.current
    Column(Modifier.fillMaxWidth().skinSurface().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.clickable { onAuto(!auto) }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.headingText(stringResource(R.string.follow_dark)), color = s.text, fontFamily = s.heading, fontWeight = s.headingWeight, fontStyle = s.headingStyle, fontSize = 18.sp)
                Text(
                    stringResource(R.string.follow_dark_about),
                    color = s.muted, fontSize = 13.sp, lineHeight = 18.sp,
                )
            }
            Spacer(Modifier.width(12.dp))
            HSwitch(checked = auto, onCheckedChange = onAuto)
        }
        if (auto) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("☀️  " + stringResource(R.string.light_mode) to lightName, "🌙  " + stringResource(R.string.dark_mode) to darkName).forEachIndexed { i, (label, name) ->
                    val on = slot == i
                    val shape = RoundedCornerShape(if (s.radius < 6.dp) s.radius else 14.dp)
                    Column(
                        Modifier.weight(1f).clip(shape)
                            .background(if (on) s.accent.copy(alpha = if (s.dark) 0.18f else 0.14f) else Color.Transparent)
                            .border(if (on) 2.dp else 1.dp, if (on) s.accent else s.border, shape)
                            .clickable(role = Role.RadioButton) { onSlot(i) }
                            .padding(12.dp),
                    ) {
                        Text(label, color = s.muted, fontSize = 12.sp)
                        Text(name, color = s.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
            Text(
                stringResource(R.string.slots_hint),
                color = s.muted, fontSize = 12.sp,
            )
        }
    }
}

/**
 * Off, Seasons (on the phone, no internet), Live weather (opt-in: asks for approximate
 * location and uses the internet) or Pick one (the same sky all the time). Applies at once,
 * separately from the theme.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SkySection(
    mode: SkyMode,
    sky: Sky?,
    weatherAt: Long,
    onMode: (SkyMode) -> Unit,
    pickSky: Sky,
    onPickSky: (Sky) -> Unit,
    festivals: Boolean,
    onFestivals: (Boolean) -> Unit,
    onTry: (Sky?) -> Unit,
) {
    val s = LocalSkin.current
    val ctx = LocalContext.current
    var denied by remember { mutableStateOf(false) }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        onMode(if (granted) SkyMode.Weather else SkyMode.Seasons)
    }
    val shape = if (s.radius < 6.dp) RoundedCornerShape(s.radius) else RoundedCornerShape(50)
    Column(Modifier.fillMaxWidth().skinSurface().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(s.headingText(stringResource(R.string.sky_effects)), color = s.text, fontFamily = s.heading, fontWeight = s.headingWeight, fontStyle = s.headingStyle, fontSize = 18.sp)
        Text(
            stringResource(R.string.sky_effects_about),
            color = s.muted, fontSize = 13.sp, lineHeight = 18.sp,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkyMode.entries.forEach { m ->
                val on = m == mode
                Box(
                    Modifier.heightIn(min = 38.dp).clip(shape)
                        .background(if (on) s.accent else Color.Transparent)
                        .border(1.dp, if (on) s.accent else s.border, shape)
                        .selectable(selected = on, role = Role.RadioButton) {
                            denied = false
                            if (m == SkyMode.Weather && !LiveWeather.hasLocationPermission(ctx)) {
                                askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            } else {
                                onMode(m)
                            }
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(s.labelText(stringResource(m.label)), color = if (on) s.onAccent else s.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = s.label)
                }
            }
        }
        if (mode == SkyMode.Pick) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Sky.entries.filter { !it.festival }.forEach { k ->
                    val on = k == pickSky
                    Box(
                        Modifier.heightIn(min = 36.dp).clip(shape)
                            .background(if (on) s.accent.copy(alpha = if (s.dark) 0.25f else 0.18f) else Color.Transparent)
                            .border(if (on) 2.dp else 1.dp, if (on) s.accent else s.border, shape)
                            .selectable(selected = on, role = Role.RadioButton) { onPickSky(k) }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${SKY_EMOJI[k] ?: ""} ${stringResource(k.label)}", color = s.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        val skyName = sky?.let { stringResource(it.label) } ?: "—"
        val status = when {
            sky?.festival == true -> stringResource(R.string.sky_now_festival, stringResource(sky.label))
            denied -> stringResource(R.string.sky_denied)
            mode == SkyMode.Off -> stringResource(if (festivals) R.string.sky_off_festivals else R.string.sky_off)
            mode == SkyMode.Pick -> stringResource(if (festivals) R.string.sky_pick_festivals else R.string.sky_pick, stringResource(pickSky.label))
            mode == SkyMode.Seasons -> stringResource(R.string.sky_seasons_now, skyName)
            weatherAt == 0L -> stringResource(R.string.sky_weather_waiting, skyName)
            else -> stringResource(R.string.sky_weather_now, skyName, ago(weatherAt))
        }
        Text(status, color = s.text, fontSize = 13.sp, lineHeight = 18.sp)
        if (mode == SkyMode.Weather) {
            Text(
                stringResource(R.string.weather_privacy),
                color = s.muted, fontSize = 12.sp, lineHeight = 17.sp,
            )
        }
        FestivalPart(sky, festivals, onFestivals, onTry)
    }
}

private val SKY_EMOJI = mapOf(
    Sky.Sunny to "☀️", Sky.Cloudy to "☁️", Sky.Rain to "🌧️", Sky.Thunder to "⛈️", Sky.Snow to "❄️",
    Sky.Fog to "🌫️", Sky.Spring to "🌸", Sky.Autumn to "🍂", Sky.Night to "🌙", Sky.Aurora to "🌌",
    Sky.Monsoon to "☔", Sky.Meteors to "🌠",
)

/**
 * Festival skies: on their days Diwali, Holi, Navratri, Eid and Christmas take over the sky.
 * The dates are worked out on the phone. Each festival can be tried out here for a moment.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun FestivalPart(sky: Sky?, on: Boolean, onFestivals: (Boolean) -> Unit, onTry: (Sky?) -> Unit) {
    val s = LocalSkin.current
    var trying by remember { mutableStateOf<Sky?>(null) }
    val next = remember { Festivals.next() }
    HorizontalDivider(color = s.border)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.festival_skies), color = s.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                stringResource(R.string.festival_skies_about),
                color = s.muted, fontSize = 12.sp, lineHeight = 17.sp,
            )
        }
        Spacer(Modifier.width(12.dp))
        HSwitch(checked = on, onCheckedChange = onFestivals)
    }
    if (on && next != null) {
        val (fest, date) = next
        val today = sky == fest && trying == null
        val fmt = java.text.SimpleDateFormat("d MMMM", java.util.Locale.getDefault())
        Text(
            if (today) stringResource(R.string.festival_happy, stringResource(fest.label)) else stringResource(R.string.festival_next, stringResource(fest.label), fmt.format(date.time)),
            color = s.text, fontSize = 13.sp,
        )
    }
    Text(s.labelText(stringResource(R.string.try_one)), style = labelStyle())
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val shape = if (s.radius < 6.dp) RoundedCornerShape(s.radius) else RoundedCornerShape(50)
        Sky.entries.filter { it.festival }.forEach { f ->
            val sel = trying == f
            Box(
                Modifier.heightIn(min = 36.dp).clip(shape)
                    .background(if (sel) s.accent else Color.Transparent)
                    .border(1.dp, if (sel) s.accent else s.border, shape)
                    .clickable(role = Role.Button) {
                        trying = if (sel) null else f
                        onTry(trying)
                    }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${FESTIVAL_EMOJI[f] ?: ""} ${stringResource(f.label)}", color = if (sel) s.onAccent else s.text,
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
    if (trying != null) {
        Text(stringResource(R.string.festival_trying, stringResource(trying!!.label)), color = s.muted, fontSize = 12.sp)
    }
}

private val FESTIVAL_EMOJI = mapOf(
    Sky.Diwali to "🪔", Sky.Holi to "🎨", Sky.Navratri to "🌼", Sky.Eid to "🌙", Sky.Christmas to "🎄",
)

@Composable
private fun ago(at: Long): String {
    val min = ((System.currentTimeMillis() - at) / 60_000L).coerceAtLeast(0).toInt()
    return when {
        min < 1 -> stringResource(R.string.just_now)
        min < 60 -> stringResource(R.string.min_ago, min)
        else -> stringResource(R.string.hours_ago, min / 60)
    }
}

@Composable
internal fun ThemeCard(skin: Skin, dots: List<Color>, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val host = LocalSkin.current
    val name = skinName(skin)
    val tagline = skinTagline(skin)
    val outer = RoundedCornerShape(18.dp)
    Column(
        modifier
            .semantics {
                contentDescription = "$name, $tagline"
                this.selected = selected
            }
            .clickable(role = Role.RadioButton, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(210.dp)
                .border(if (selected) 3.dp else 1.dp, if (selected) host.text else host.border, outer)
                .padding(if (selected) 5.dp else 0.dp)
                .clip(RoundedCornerShape(if (selected) 13.dp else 18.dp)),
        ) {
            // Draw the preview in the card's own theme.
            SkinTheme(skin) { MiniApp(dots) }
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(8.dp).size(24.dp).clip(CircleShape).background(skin.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = skin.onAccent, modifier = Modifier.size(15.dp))
                }
            }
        }
        Column(Modifier.padding(horizontal = 2.dp)) {
            Text(name, color = host.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(tagline, color = host.muted, fontSize = 12.sp)
        }
    }
}

/** The Apps screen in miniature: heading, the dot stage, three glowing apps and the tabs. */
@Composable
internal fun MiniApp(dots: List<Color>) {
    val s = LocalSkin.current
    SkinBackground(lights = dots) {
        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Bar(s.muted, 44.dp, 4.dp)
            Bar(s.text, 84.dp, 9.dp)
            // Stage with the dot
            Box(
                Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape((s.radius / 3)))
                    .background(s.stage)
                    .then(if (s.stageGrid) Modifier.dotGrid(Color(0xFF2A2A2A), 6.dp) else Modifier),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val c = androidx.compose.ui.geometry.Offset(size.width * 0.68f, size.height * 0.4f)
                    drawCircle(Brush.radialGradient(listOf(dots[0].copy(alpha = 0.6f), Color.Transparent), c, 12.dp.toPx()), 12.dp.toPx(), c)
                    drawCircle(dots[0], 3.5.dp.toPx(), c)
                    drawCircle(Color(0xFF1A1A1C), 4.dp.toPx(), androidx.compose.ui.geometry.Offset(size.width / 2, size.height * 0.4f))
                }
            }
            if (s.rows == RowStyle.Tile) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    dots.take(2).forEach { Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(9.dp)).background(it)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(9.dp)).background(dots[2]))
                    Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(9.dp)).background(s.surface))
                }
            } else {
                dots.forEach { MiniRow(it) }
            }
            Spacer(Modifier.weight(1f))
            // Tabs
            Row(
                Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(if (s.radius < 6.dp) s.radius else 8.dp))
                    .background(if (s.underlineTabs) Color.Transparent else s.surface),
            ) {
                Box(Modifier.weight(1f).fillMaxSize().background(if (s.underlineTabs) Color.Transparent else s.accent)) {
                    if (s.underlineTabs) Box(Modifier.align(Alignment.BottomStart).width(26.dp).height(2.dp).background(s.accent))
                }
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniRow(dot: Color) {
    val s = LocalSkin.current
    val content: @Composable RowScope.() -> Unit = {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(if (s.radius < 6.dp) s.radius else 4.dp)).background(s.muted.copy(alpha = 0.6f)))
        Spacer(Modifier.width(6.dp))
        Bar(s.muted, 38.dp, 4.dp)
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.size(8.dp).clip(CircleShape).background(dot)
                .then(if (!s.glow) Modifier.border(1.dp, s.text, CircleShape) else Modifier),
        )
    }
    when (s.rows) {
        RowStyle.Line, RowStyle.Plain -> Row(
            Modifier.fillMaxWidth().height(24.dp).then(
                if (s.rows == RowStyle.Line) Modifier.border(0.dp, Color.Transparent) else Modifier,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
        else -> Row(
            Modifier.fillMaxWidth().height(24.dp).miniSurface(s).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    }
    if (s.rows == RowStyle.Line) Box(Modifier.fillMaxWidth().height(1.dp).background(s.border))
}

/** A smaller version of the theme's raised surface, scaled for the preview. */
@Composable
private fun Modifier.miniSurface(s: Skin): Modifier {
    val shape = RoundedCornerShape(s.radius / 2)
    return when (s.surfaceStyle) {
        SurfaceStyle.Brutal -> this.background(s.surface).border(1.5.dp, s.border)
        SurfaceStyle.Clay -> this.background(s.surface, shape).border(1.dp, Color.White, shape)
        else -> this.background(s.surface, shape).border(1.dp, s.border, shape)
    }
}

@Composable
private fun Bar(color: Color, width: Dp, height: Dp) {
    Box(Modifier.width(width).height(height).clip(RoundedCornerShape(2.dp)).background(color))
}

/** A theme's name in the app's language. Built-in theme names are names, like app names, so they stay as they are. */
@Composable
fun skinName(skin: Skin): String = when (skin.id) {
    Skins.CUSTOM -> stringResource(R.string.theme_custom_name)
    else -> skin.name
}

/** A theme's short description, in the app's language. */
@Composable
fun skinTagline(skin: Skin): String = when (skin.id) {
    Skins.CUSTOM -> stringResource(if (skin.dark) R.string.theme_custom_dark else R.string.theme_custom_light)
    Skins.YOU -> stringResource(R.string.theme_you_tagline)
    else -> TAGLINES[skin.id]?.let { stringResource(it) } ?: skin.tagline
}

private val TAGLINES = mapOf(
    "matrix" to R.string.tagline_matrix,
    "graphite" to R.string.tagline_graphite,
    "frosted" to R.string.tagline_frosted,
    "paper" to R.string.tagline_paper,
    "bento" to R.string.tagline_bento,
    "clay" to R.string.tagline_clay,
    "tonal" to R.string.tagline_tonal,
    "brutal" to R.string.tagline_brutal,
    "gold" to R.string.tagline_gold,
    "console" to R.string.tagline_console,
    "lime" to R.string.tagline_lime,
    "titanium" to R.string.tagline_titanium,
    "carbon" to R.string.tagline_carbon,
    "porcelain" to R.string.tagline_porcelain,
    "plum" to R.string.tagline_plum,
    "emerald" to R.string.tagline_emerald,
    "terracotta" to R.string.tagline_terracotta,
    "arctic" to R.string.tagline_arctic,
)

/** Light · Medium · Strong. Each choice plays its own tap, so you feel it straight away. */
@Composable
private fun HapticStrengthPicker() {
    val s = LocalSkin.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    val prefs = androidx.compose.runtime.remember { com.nikhilvarun.dotnotification.data.LedPrefs(ctx) }
    var strength by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(prefs.hapticStrength) }
    val labels = listOf(R.string.haptic_light, R.string.haptic_medium, R.string.haptic_strong)
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(1.dp).background(s.border))
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.haptic_strength), color = s.muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            labels.forEachIndexed { i, label ->
                val on = strength == i
                androidx.compose.foundation.layout.Box(
                    Modifier.weight(1f)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                        .background(if (on) s.accent else Color.Transparent)
                        .border(1.dp, if (on) s.accent else s.border, androidx.compose.foundation.shape.RoundedCornerShape(50))
                        .clickable(
                            interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null, // no extra tap: the sample below is the feedback
                        ) {
                            strength = i
                            prefs.hapticStrength = i
                            Haptics.play(view, Haptic.Tap)
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(label), color = if (on) s.onAccent else s.text,
                        fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1,
                    )
                }
            }
        }
    }
}
