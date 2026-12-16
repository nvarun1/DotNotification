/*
 * Dot Notification
 * MainScreen.kt: The main screen: the app list and the Light tab.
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

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import com.nikhilvarun.dotnotification.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.draggable
import com.nikhilvarun.dotnotification.data.LedPrefs
import kotlin.math.floor
import com.nikhilvarun.dotnotification.led.Light
import com.nikhilvarun.dotnotification.led.Blink
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import com.nikhilvarun.dotnotification.led.CameraRing
import kotlin.math.abs
import androidx.compose.ui.layout.positionInParent
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import kotlinx.coroutines.delay
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nikhilvarun.dotnotification.data.LedPalette
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainScreen(vm: MainViewModel) {
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val colors by vm.colors.collectAsStateWithLifecycle()
    val skinChoice by vm.skinChoice.collectAsStateWithLifecycle()
    // 0 = the app, 1 = theme chooser, 2 = about, 3 = is everything working?, 4 = what's new
    var page by rememberSaveable { mutableIntStateOf(if (vm.whatsNewDue) 4 else 0) }
    // Where "What's new" returns to: About when opened from there, otherwise the app.
    var whatsNewBack by rememberSaveable { mutableIntStateOf(0) }

    AnimatedContent(page, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "page") { shown ->
        if (shown == 1) {
            BackHandler { page = 0 }
            val skyMode by vm.skyMode.collectAsStateWithLifecycle()
            val sky by vm.sky.collectAsStateWithLifecycle()
            val weatherAt by vm.weatherAt.collectAsStateWithLifecycle()
            val festivals by vm.festivals.collectAsStateWithLifecycle()
            val skyPick by vm.skyPick.collectAsStateWithLifecycle()
            val haptics by vm.haptics.collectAsStateWithLifecycle()
            ThemeScreen(
                current = skinChoice,
                lights = colors.values.distinct().map { Color(it) },
                onApply = { vm.setSkinChoice(it); page = 0 },
                onSaveCustom = { vm.setCustomSkin(it) },
                skyPick = skyPick,
                onSkyPick = { vm.setSkyPick(it) },
                haptics = haptics,
                onHaptics = { vm.setHaptics(it) },
                onBack = { page = 0 },
                skyMode = skyMode,
                sky = sky,
                weatherAt = weatherAt,
                onSkyMode = { vm.setSkyMode(it) },
                festivals = festivals,
                onFestivals = { vm.setFestivals(it) },
                onTryFestival = { vm.tryFestival(it) },
            )
            return@AnimatedContent
        }
        if (shown == 4) {
            val close = { vm.markWhatsNewSeen(); page = whatsNewBack }
            BackHandler { close() }
            WhatsNewScreen(onDone = close)
            return@AnimatedContent
        }
        if (shown == 3) {
            BackHandler { page = 0 }
            CheckScreen(vm, onBack = { page = 0 })
            return@AnimatedContent
        }
        if (shown == 2) {
            BackHandler { page = 0 }
            AboutScreen(
                permissions = permissions,
                lights = colors.values.distinct(),
                onReplayWelcome = { page = 0; vm.replayWelcome() },
                onWhatsNew = { whatsNewBack = 2; page = 4 },
                onBack = { page = 0 },
                onBackup = { uri, done -> vm.backup(uri, done) },
                onRestore = { uri, done -> vm.restore(uri, done) },
                onShareBackup = { done -> vm.shareBackup(done) },
            )
            return@AnimatedContent
        }
        // The two tabs are pages: swipe sideways to switch, or tap a tab.
        val pager = rememberPagerState(pageCount = { 2 })
        val scope = rememberCoroutineScope()
        // A light tap each time the tab changes, by swipe or tap.
        val tabHaptic = rememberHaptic()
        var lastTab by remember { mutableIntStateOf(pager.currentPage) }
        /** A tab was tapped: the tap already gave feedback, so the page settling doesn't tick again. */
        var tabTapped by remember { mutableStateOf(false) }
        LaunchedEffect(pager) {
            androidx.compose.runtime.snapshotFlow { pager.settledPage }.collect {
                if (it != lastTab && !tabTapped) tabHaptic(Haptic.Tick)
                tabTapped = false
                lastTab = it
            }
        }
        val openCheck = { page = 3 }
        // A setting to scroll to on the Light tab, set by tapping a stat on the preview card.
        var jumpTo by remember { mutableStateOf<String?>(null) }
        val sky by vm.sky.collectAsStateWithLifecycle()
        SkinBackground(lights = colors.values.distinct().map { Color(it) }, sky = sky) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Header(
                    lit = colors.size,
                    master = settings.master,
                    onMaster = { vm.update(settings.copy(master = it)) },
                    onTheme = { page = 1 },
                    onAbout = { page = 2 },
                )
                if (!permissions.essentialsGranted || !permissions.batteryUnrestricted) {
                    SetupCard(permissions)
                } else if (settings.master && colors.isNotEmpty()) {
                    ListeningWarning(onFix = { page = 3 })
                }
                // Swiping on the tab bar moves the pages too: the highlight follows the finger.
                var barWidth by remember { mutableIntStateOf(0) }
                val barDrag = androidx.compose.foundation.gestures.rememberDraggableState { dx ->
                    val tab = (barWidth / 2f).coerceAtLeast(1f)
                    pager.dispatchRawDelta(-dx * pager.layoutInfo.pageSize / tab)
                }
                Column(
                    Modifier.onSizeChanged { barWidth = it.width }.draggable(
                        state = barDrag,
                        orientation = androidx.compose.foundation.gestures.Orientation.Horizontal,
                        onDragStopped = { v ->
                            val pos = pager.currentPage + pager.currentPageOffsetFraction
                            val target = when {
                                v < -300f -> kotlin.math.ceil(pos).toInt()
                                v > 300f -> kotlin.math.floor(pos).toInt()
                                else -> pos.roundToInt()
                            }.coerceIn(0, 1)
                            pager.animateScrollToPage(target)
                        },
                    ),
                ) {
                    Tabs({ pager.currentPage + pager.currentPageOffsetFraction }) {
                        if (it != pager.currentPage) tabTapped = true
                        scope.launch { pager.animateScrollToPage(it) }
                    }
                }
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.weight(1f),
                    beyondBoundsPageCount = 1, // keep both tabs ready so the swipe is smooth
                ) { page ->
                    when (page) {
                        0 -> AppsTab(vm, settings) { target ->
                            jumpTo = target
                            scope.launch { pager.animateScrollToPage(1) }
                        }
                        else -> LightTab(vm, settings, jumpTo, onCheck = openCheck) { jumpTo = null }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Header and tabs

@Composable
private fun Header(lit: Int, master: Boolean, onMaster: (Boolean) -> Unit, onTheme: () -> Unit, onAbout: () -> Unit) {
    val s = LocalSkin.current
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(s.labelText(stringResource(R.string.app_name)), style = labelStyle())
            Text(
                s.headingText(plural(R.plurals.lights_ready, lit, lit)),
                fontFamily = s.heading,
                fontWeight = s.headingWeight,
                fontStyle = s.headingStyle,
                fontSize = 30.sp,
                lineHeight = 34.sp,
                letterSpacing = (-0.5).sp,
                color = s.text,
            )
        }
        HIconButton(onClick = onAbout) {
            Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.about), tint = s.muted)
        }
        val themeLabel = stringResource(R.string.theme)
        HIconButton(onClick = onTheme, modifier = Modifier.semantics { contentDescription = themeLabel }) { ThemeIcon() }
        HSwitch(checked = master, onCheckedChange = onMaster)
        Spacer(Modifier.width(8.dp))
    }
}

/** Four little lights in a ring: opens the theme chooser. */
@Composable
private fun ThemeIcon() {
    val s = LocalSkin.current
    Box(
        Modifier.size(40.dp).clip(CircleShape).border(1.dp, s.border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val cs = listOf(Color(0xFFFF6B2C), Color(0xFF2FFF7D), Color(0xFF6E6BFF), Color(0xFFFF139F))
            val r = size.minDimension * 0.32f
            cs.forEachIndexed { i, c ->
                val a = Math.toRadians(45.0 + 90.0 * i)
                drawCircle(c, size.minDimension * 0.17f, center + Offset((r * cos(a)).toFloat(), (r * sin(a)).toFloat()))
            }
        }
    }
}

@Composable
private fun Tabs(position: () -> Float, onSelect: (Int) -> Unit) {
    val s = LocalSkin.current
    val labels = listOf(stringResource(R.string.tab_apps), stringResource(R.string.tab_light))
    // 0 = Apps, 1 = Light, and anything in between while a swipe is under way.
    val pos = position().coerceIn(0f, (labels.size - 1).toFloat())
    /** How selected tab [i] looks right now: 1 fully, 0 not at all. */
    fun on(i: Int) = (1f - abs(pos - i)).coerceIn(0f, 1f)
    if (s.underlineTabs) {
        // Where each label sits, so the underline can glide from one to the other.
        val spots = remember { mutableStateListOf(0f to 0f, 0f to 0f) }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .bottomRule(s.border)
                .drawBehind {
                    val i = pos.toInt().coerceAtMost(labels.size - 2)
                    val f = pos - i
                    val (x0, w0) = spots[i]
                    val (x1, w1) = spots[i + 1]
                    val w = 36.dp.toPx()
                    val centre = lerp(x0 + w0 / 2f, x1 + w1 / 2f, f)
                    val h = 2.dp.toPx()
                    drawRect(s.accent, Offset(centre - w / 2f, size.height - h - 1.dp.toPx()), androidx.compose.ui.geometry.Size(w, h))
                },
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            labels.forEachIndexed { i, label ->
                Column(
                    Modifier.clickable { onSelect(i) }.padding(top = 8.dp)
                        .onGloballyPositioned { c -> spots[i] = c.positionInParent().x to c.size.width.toFloat() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        s.labelText(label),
                        style = labelStyle().copy(fontSize = 14.sp, color = androidx.compose.ui.graphics.lerp(s.muted, s.text, on(i))),
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    } else {
        val pill = if (s.radius < 6.dp) RoundedCornerShape(s.radius) else RoundedCornerShape(50)
        BoxWithConstraints(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .skyLedge(if (s.surfaceStyle == SurfaceStyle.Brutal) 0.dp else if (s.radius < 6.dp) s.radius else null)
                .then(
                    if (s.surfaceStyle == SurfaceStyle.Brutal) Modifier.border(2.dp, s.border).background(s.surface)
                    else Modifier.background(s.surface, pill).border(1.dp, s.border, pill),
                )
                .padding(4.dp),
        ) {
            val tabWidth = maxWidth / labels.size
            // The highlight follows the finger during a swipe, instead of jumping at the halfway point.
            Box(
                Modifier.width(tabWidth).height(40.dp)
                    .offset { IntOffset((tabWidth.toPx() * position().coerceIn(0f, (labels.size - 1).toFloat())).roundToInt(), 0) }
                    .clip(pill).background(s.accent),
            )
            Row(Modifier.fillMaxWidth()) {
                labels.forEachIndexed { i, label ->
                    Box(
                        Modifier.weight(1f).height(40.dp).clip(pill).selectable(selected = on(i) > 0.5f, role = Role.Tab) { onSelect(i) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            s.labelText(label),
                            fontFamily = s.label,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = androidx.compose.ui.graphics.lerp(s.muted, s.onAccent, on(i)),
                        )
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
}

/** A single hairline along the bottom edge. */
private fun Modifier.bottomRule(color: Color, width: Dp = 1.dp) = drawBehind {
    val y = size.height - width.toPx() / 2
    drawLine(color, Offset(0f, y), Offset(size.width, y), width.toPx())
}

// ---------------------------------------------------------------- Setup

@Composable
private fun SetupCard(p: PermissionState) {
    val ctx = LocalContext.current
    val s = LocalSkin.current
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)
            .skyLedge(s.radius).skinSurface(selected = true).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(s.headingText(stringResource(R.string.setup_title)), fontFamily = s.heading, fontWeight = s.headingWeight, fontSize = 18.sp, color = s.text)
        SetupRow(stringResource(R.string.setup_access), stringResource(R.string.setup_access_why), p.notificationAccess) {
            Permissions.openNotificationAccess(ctx)
        }
        SetupRow(stringResource(R.string.setup_overlay), stringResource(R.string.setup_overlay_why), p.overlay) {
            Permissions.openOverlay(ctx)
        }
        SetupRow(stringResource(R.string.setup_battery), stringResource(R.string.setup_battery_why), p.batteryUnrestricted) {
            Permissions.openBattery(ctx)
        }
    }
}

/**
 * Shown when everything is allowed but the notification listener isn't running: some phones
 * stop it in the background. Waits a few seconds first, as it takes a moment to connect.
 */
@Composable
private fun ListeningWarning(onFix: () -> Unit) {
    val s = LocalSkin.current
    var stopped by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(4000)
            stopped = !com.nikhilvarun.dotnotification.led.LedController.isListenerConnected
        }
    }
    if (!stopped) return
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)
            .skinSurface(selected = true).clickable(onClick = onFix).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.listening_title), color = s.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(stringResource(R.string.listening_body), color = s.muted, fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        PrimaryButton(stringResource(R.string.fix), onFix)
    }
}

@Composable
private fun SetupRow(title: String, detail: String, granted: Boolean, onAllow: () -> Unit) {
    val s = LocalSkin.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = s.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(detail, color = s.muted, fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        if (granted) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(s.accent), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Check, contentDescription = stringResource(R.string.granted), tint = s.onAccent, modifier = Modifier.size(18.dp))
            }
        } else {
            PrimaryButton(stringResource(R.string.allow), onAllow)
        }
    }
}

// ---------------------------------------------------------------- Apps tab

/** One line of the app list: a heading, the live preview, one app, or (Bento) a pair of tiles. */
private sealed interface Entry {
    val key: String
    val section: String
}
private data class StageEntry(override val section: String = "★") : Entry { override val key = "stage" }
private data class HeadEntry(val title: String, override val section: String) : Entry { override val key = "h:$title" }
private data class AppEntry(val app: AppItem, override val section: String, val number: Int? = null) : Entry { override val key = app.pkg }
/** The heading of one alphabet group of apps without a light: "A", "B", ... and "#" for the rest. */
private data class LetterEntry(val letter: String, val count: Int) : Entry {
    override val key = "l:$letter"
    override val section = letter
}

/** The group an app is filed under: its first letter, or "#" when it starts with a digit or symbol. */
private fun letterOf(label: String): String {
    val c = label.trimStart().firstOrNull() ?: return "#"
    return if (c.isLetter()) c.uppercaseChar().toString() else "#"
}
private data class TileEntry(val apps: List<AppItem>) : Entry {
    override val key = "t:" + apps.joinToString { it.pkg }
    override val section = "★"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppsTab(vm: MainViewModel, settings: LightSettings, onOpenSetting: (String) -> Unit) {
    val s = LocalSkin.current
    val apps by vm.apps.collectAsStateWithLifecycle()
    val colors by vm.colors.collectAsStateWithLifecycle()
    val logoApps by vm.logoApps.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<AppItem?>(null) }
    val all = apps ?: return

    val priority by vm.priority.collectAsStateWithLifecycle()
    val blinks by vm.blinks.collectAsStateWithLifecycle()
    val glowingTitle = stringResource(R.string.list_glowing)
    val appsTitle = stringResource(R.string.list_apps)
    val noLightTitle = stringResource(R.string.list_no_light)
    val entries = remember(all, colors, query, s.rows, priority, glowingTitle) {
        val match = all.filter {
            query.isBlank() || it.label.contains(query, ignoreCase = true) || it.pkg.contains(query, ignoreCase = true)
        }.sortedBy { it.label.lowercase() }
        // Priority apps lead the glowing list, in the same order the dot shows them.
        val lit = match.filter { colors.containsKey(it.pkg) }.sortedBy { it.pkg !in priority }
        val rest = match.filterNot { colors.containsKey(it.pkg) }
        buildList {
            if (query.isBlank()) add(StageEntry())
            if (lit.isNotEmpty()) {
                add(HeadEntry(glowingTitle.format(lit.size), "★"))
                if (s.rows == RowStyle.Tile) lit.chunked(2).forEach { add(TileEntry(it)) }
                else lit.forEachIndexed { i, app -> add(AppEntry(app, "★", number = i + 1)) }
            }
            if (rest.isNotEmpty()) {
                // Apps without a light, clubbed by first letter: A to Z, then "#" for digits and symbols.
                val groups = rest.groupBy { letterOf(it.label) }
                    .toSortedMap(compareBy<String> { it == "#" }.thenBy { it })
                add(HeadEntry((if (lit.isEmpty()) appsTitle else noLightTitle).format(rest.size), groups.firstKey()))
                groups.forEach { (letter, apps) ->
                    add(LetterEntry(letter, apps.size))
                    apps.forEach { add(AppEntry(it, letter)) }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        SearchField(query, onChange = { query = it }, placeholder = stringResource(R.string.search_apps, all.size))
        val listState = rememberLazyListState()
        Box(Modifier.fillMaxSize()) {
            androidx.compose.runtime.CompositionLocalProvider(LocalPriority provides priority) {
            LazyColumn(Modifier.fillMaxSize(), state = listState) {
                entries.forEach { e ->
                    if (e is LetterEntry) {
                        // The letter stays pinned at the top while you scroll through its apps.
                        stickyHeader(key = e.key) { LetterHeader(e.letter, e.count) }
                        return@forEach
                    }
                    item(key = e.key) {
                        when (e) {
                            is StageEntry -> LightStage(
                                settings,
                                colors.map { (pkg, c) -> Light(c, blinks[pkg] ?: Blink.Pulse) }.distinct(),
                                onOpenSetting,
                            )
                            is HeadEntry -> Text(
                                s.labelText(e.title),
                                style = labelStyle(),
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp),
                            )
                            is TileEntry -> TileRow(e.apps, colors, logoApps) { editing = it }
                            is AppEntry -> AppRow(
                                app = e.app,
                                color = colors[e.app.pkg],
                                matchesLogo = e.app.pkg in logoApps,
                                number = e.number,
                            ) { editing = e.app }
                            is LetterEntry -> Unit
                        }
                    }
                }
                item { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars).height(24.dp)) }
            }
            }
            FastScroller(
                state = listState,
                itemCount = entries.size,
                sectionOf = { i -> entries.getOrNull(i)?.section ?: "#" },
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }

    editing?.let { app ->
        ColorDialog(
            app = app,
            current = colors[app.pkg],
            matchesLogo = app.pkg in logoApps,
            settings = settings,
            onPick = { vm.setColor(app.pkg, it); editing = null },
            onUseLogo = { vm.useLogoColor(app); editing = null },
            onDismiss = { editing = null },
            priority = app.pkg in priority,
            onPriority = { vm.setPriority(app.pkg, it) },
            blink = blinks[app.pkg] ?: Blink.Pulse,
            onBlink = { b, c -> vm.setBlink(app.pkg, b, c) },
        )
    }
}

/**
 * A pinned alphabet heading: a pill as wide as the app cards, with the letter in an accent
 * badge on the left and the number of apps on the right. Only the pill is drawn, so the
 * list stays visible on both sides of it while it is pinned.
 */
@Composable
private fun LetterHeader(letter: String, count: Int) {
    val s = LocalSkin.current
    val square = s.radius < 6.dp
    val pill = if (square) RoundedCornerShape(s.radius) else RoundedCornerShape(50)
    Row(
        Modifier.fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .height(44.dp)
            .skyLedge(if (square) s.radius else null)
            // Opaque, so rows scrolling underneath don't show through the pill.
            .skinSurface(fill = s.dialog, shape = pill)
            .padding(start = 7.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(30.dp).clip(if (square) pill else CircleShape).background(s.accent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                letter,
                fontFamily = s.heading, fontWeight = FontWeight.Bold, fontStyle = s.headingStyle,
                fontSize = 15.sp, color = s.onAccent,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            s.labelText(if (letter == "#") stringResource(R.string.list_symbols) else stringResource(R.string.list_starting_with, letter)),
            color = s.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = s.label,
            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(s.labelText(plural(R.plurals.apps_count, count, count)), style = labelStyle())
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String) {
    val s = LocalSkin.current
    val pill = if (s.radius < 6.dp) RoundedCornerShape(s.radius) else RoundedCornerShape(50)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(50.dp)
            .skyLedge(if (s.radius < 6.dp) s.radius else null)
            .then(
                when {
                    s.surfaceStyle == SurfaceStyle.Brutal || s.surfaceStyle == SurfaceStyle.Clay -> Modifier.skinSurface()
                    s.rows == RowStyle.Line -> Modifier.border(1.dp, s.border, pill)
                    else -> Modifier.background(s.surface, pill).border(1.dp, s.border, pill)
                },
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = s.muted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, color = s.muted, fontSize = 15.sp, fontFamily = s.label)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = s.text, fontSize = 15.sp, fontFamily = s.label),
                cursorBrush = SolidColor(s.text),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            HIconButton(onClick = { onChange("") }) { Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.clear), tint = s.muted) }
        }
    }
    Spacer(Modifier.height(4.dp))
}

/**
 * The top of your screen in miniature: the camera, and your dot circling beside it,
 * cycling through the colours you've chosen. Below it, how the light is set up.
 */
@Composable
private fun LightStage(settings: LightSettings, lights: List<Light>, onOpenSetting: (String) -> Unit) {
    val s = LocalSkin.current
    val device = rememberDeviceTop()
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        // The card's top is the top of this phone's screen, so it takes the phone's corners.
        val top = deviceCorner(device, maxWidth)
        val bottom = minOf(s.radius, 28.dp)
        Column(
            Modifier.fillMaxWidth().skyLedge(top).skinSurface(shape = RoundedCornerShape(top, top, bottom, bottom)),
        ) {
            DotStage(settings, lights, flush = true)
            Row(Modifier.fillMaxWidth().padding(14.dp)) {
                val shades = lights.map { it.color }.distinct().size
                Stat("$shades", plural(R.plurals.colours_word, shades), Modifier.weight(1f))
            Stat(
                if (!settings.rotate) stringResource(R.string.off) else when (settings.orbitDp) {
                    3 -> stringResource(R.string.size_small); 6 -> stringResource(R.string.size_medium); else -> stringResource(R.string.size_large)
                },
                stringResource(R.string.stat_rotation),
                Modifier.weight(1f),
                onClick = { onOpenSetting(JUMP_ROTATE) },
            )
            Stat(
                if (settings.rotate && settings.autoSwap && settings.offsetXDp != 0) stringResource(R.string.minutes_short, settings.swapMinutes) else stringResource(R.string.off),
                stringResource(R.string.stat_side_swap),
                Modifier.weight(1f),
                onClick = { onOpenSetting(JUMP_SWAP) },
            )
            }
        }
    }
}

/**
 * The top of your screen, drawn to scale: the front camera where your phone really has it,
 * and the dot at your size, side and distance, circling if rotation is on and cycling
 * through [lights]. Used on the Apps tab and in the colour picker.
 */
@Composable
private fun DotStage(settings: LightSettings, lights: List<Light>, label: String? = null, flush: Boolean = false) {
    val s = LocalSkin.current
    val device = rememberDeviceTop()
    val t = rememberInfiniteTransition(label = "stage")
    val turn by t.animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "turn")
    // Each light gets one beat in turn, blinking in its own pattern, as on the real light.
    val n = maxOf(1, lights.size)
    val beats by t.animateFloat(
        0f, n.toFloat(), infiniteRepeatable(tween((Blink.CYCLE_MS * n).toInt(), easing = LinearEasing)), label = "beats",
    )
    val now = lights.getOrNull(beats.toInt().coerceIn(0, n - 1)) ?: Light(LedPalette.default)
    val colour = Color(now.color)
    val pulse = now.blink.level(beats - floor(beats), handOver = lights.size > 1)
    val density = LocalDensity.current
    val screenWidthPx = device.screenWidth
    val ctx = LocalContext.current
    // The camera as the phone describes it, for drawing the camera and the ring.
    val ringSpot = remember(settings.ringFit, settings.ringMode) { CameraRing.naturalSpot(ctx) }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Top corners exactly as this phone's screen; inside a card the card already rounds the bottom.
        val top = deviceCorner(device, maxWidth)
        val bottom = if (flush) 0.dp else minOf(s.radius, 16.dp)
        val stageShape = RoundedCornerShape(top, top, bottom, bottom)
        // Phone pixels to preview pixels: the preview is the full width of the screen, shrunk.
        val k = with(density) { maxWidth.toPx() } / screenWidthPx
        // The circle is drawn twice its real size so the slow turn is easy to see.
        val orbitDp = if (settings.rotate) settings.orbitDp * 2 else 0
        val lowest = maxOf(settings.offsetYDp + orbitDp + settings.dotSizeDp * 2, 0)
        Box(
            Modifier.fillMaxWidth().height(maxOf(88.dp, (lowest * k).dp + 36.dp))
                .clip(stageShape).background(s.stage)
                .then(if (s.stageGrid) Modifier.dotGrid(Color(0xFF262626)) else Modifier)
                .then(if (flush || !s.dark) Modifier else Modifier.border(1.dp, s.border, stageShape)),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCutout(device, k, ringSpot)
                if (s.stageTicks) {
                    val step = 8.dp.toPx()
                    var x = step
                    var i = 1
                    while (x < size.width) {
                        val long = i % 5 == 0
                        val h = (if (long) 10.dp else 5.dp).toPx()
                        drawLine(
                            if (long) s.accent else Color(0xFF3A3D42),
                            Offset(x, size.height), Offset(x, size.height - h), 1.dp.toPx(),
                        )
                        x += step; i++
                    }
                }
                if (settings.ringMode && ringSpot != null) {
                    // Camera ring: exactly where it glows on the phone, breathing when burn-in protection is on.
                    val (spot, upright) = ringSpot
                    val kk = size.width / upright
                    val thickPx = CameraRing.thicknessDp(settings.dotSizeDp).dp.toPx()
                    val thick = (thickPx * kk).coerceAtLeast(1.5f)
                    val c = Offset(spot.cx * kk, spot.cy * kk)
                    val r = CameraRing.ringRadius(spot.holeR, thickPx, 1.dp.toPx()) * kk +
                        (if (settings.rotate) sin(turn * 2 * Math.PI).toFloat() * thick * 0.5f else 0f)
                    drawCircle(colour.copy(alpha = 0.45f * pulse), r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(thick * 4f))
                    drawCircle(colour.copy(alpha = pulse), r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(thick))
                    return@Canvas
                }
                // The dot: its centre is offsetX from the middle of the screen and offsetY from the top.
                val orbit = orbitDp.dp.toPx() * k
                val a = turn * 2 * Math.PI
                val c = Offset(
                    (screenWidthPx / 2 + settings.offsetXDp.dp.toPx()) * k + orbit * cos(a).toFloat(),
                    settings.offsetYDp.dp.toPx() * k + orbit * sin(a).toFloat(),
                )
                val r = (settings.dotSizeDp.dp.toPx() / 2 * k).coerceAtLeast(2.5.dp.toPx())
                drawCircle(
                    Brush.radialGradient(listOf(colour.copy(alpha = 0.6f * pulse), Color.Transparent), c, r * 4f),
                    r * 4f, c,
                )
                drawCircle(colour.copy(alpha = pulse), r, c)
            }
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(s.labelText(label ?: stringResource(R.string.live_preview)), style = labelStyle().copy(color = Color(0xFF9A9AA0)))
                Spacer(Modifier.weight(1f).widthIn(min = 12.dp))
                // Which phone the preview is drawn for: its camera and screen shape are this phone's.
                Text(
                    s.labelText(deviceName()),
                    style = labelStyle().copy(color = Color(0xFF9A9AA0)),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * This phone's name as people know it: the device name in Settings (like "OnePlus Nord 5"),
 * otherwise the brand and model Android reports.
 */
@Composable
private fun deviceName(): String {
    val ctx = LocalContext.current
    return remember {
        val set = try {
            android.provider.Settings.Global.getString(ctx.contentResolver, android.provider.Settings.Global.DEVICE_NAME)
        } catch (_: Exception) {
            null
        }
        set?.trim()?.takeIf { it.isNotEmpty() } ?: run {
            val brand = android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
            val model = android.os.Build.MODEL
            if (model.startsWith(brand, ignoreCase = true)) model else "$brand $model"
        }
    }
}

/**
 * This phone's front camera, shrunk by [k]: the exact cutout outline when
 * the phone declares one, otherwise a hole or notch fitted to the box Android reports.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCutout(
    device: DeviceTop,
    k: Float,
    ringSpot: Pair<com.nikhilvarun.dotnotification.led.RingSpot, Float>? = null,
) {
    val cameraBody = Color(0xFF1A1A1C)
    val lens = Color(0xFF2C2C31)
    // A punch-hole camera is drawn exactly where the phone says it is (the same place the ring uses).
    if (ringSpot != null && (ringSpot.first.exact || device.boxes.any { it.isHoleLike() })) {
        val (spot, upright) = ringSpot
        val kk = size.width / upright
        val c = Offset(spot.cx * kk, spot.cy * kk)
        drawCircle(cameraBody, spot.holeR * kk, c)
        drawCircle(lens, spot.holeR * kk * 0.45f, c)
        return
    }
    val exact = device.shape
    if (exact != null) {
        val scaled = android.graphics.Path(exact).apply {
            transform(android.graphics.Matrix().apply { setScale(k, k) })
        }
        drawPath(scaled.asComposePath(), cameraBody)
        // The lens sits in the top cutout. (The shape can also hold a cutout at the bottom edge.)
        device.boxes.forEach { box ->
            val b = android.graphics.RectF(box.left * k, box.top * k, box.right * k, box.bottom * k)
            val holeR = minOf(b.width(), b.height()) / 2
            drawCircle(lens, holeR * 0.45f, Offset(b.centerX(), b.bottom - holeR))
        }
        return
    }
    device.boxes.forEach { box ->
        val b = android.graphics.RectF(box.left * k, box.top * k, box.right * k, box.bottom * k)
        if (box.isHoleLike()) {
            val r = minOf(b.width(), b.height()) / 2
            val c = Offset(b.centerX(), b.centerY())
            drawCircle(cameraBody, r, c)
            drawCircle(lens, r * 0.45f, c)
        } else {
            // A notch: hangs from the top edge with rounded lower corners.
            val r = b.height() * 0.45f
            drawRoundRect(cameraBody, Offset(b.left, -r), androidx.compose.ui.geometry.Size(b.width(), b.height() + r), androidx.compose.ui.geometry.CornerRadius(r))
            drawCircle(lens, b.height() * 0.22f, Offset(b.centerX() + b.width() * 0.2f, b.centerY()))
        }
    }
}

/** This phone's top screen-corner radius, scaled to a preview [width] wide. 0 if the phone doesn't say. */
@Composable
private fun deviceCorner(device: DeviceTop, width: Dp): Dp {
    val density = LocalDensity.current
    if (device.cornerRadius <= 0f || device.screenWidth <= 0f) return 0.dp
    return with(density) { (device.cornerRadius * (width.toPx() / device.screenWidth)).toDp() }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier, onClick: (() -> Unit)? = null) {
    val s = LocalSkin.current
    Column(
        modifier
            .clip(RoundedCornerShape(minOf(s.radius, 10.dp)))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 2.dp),
    ) {
        Text(s.headingText(value), fontFamily = s.heading, fontWeight = s.headingWeight, fontStyle = s.headingStyle, fontSize = 20.sp, color = s.text)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(s.labelText(label), style = labelStyle())
            // A small arrow says "tap to open this setting".
            if (onClick != null) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.open_setting, label),
                    tint = s.muted,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

private const val JUMP_ROTATE = "rotate"
private const val JUMP_SWAP = "swap"

/** Records where a setting sits, and glows in the accent colour while it's the one just jumped to. */
@Composable
private fun Modifier.jumpTarget(key: String, flash: String?, places: MutableMap<String, LayoutCoordinates>): Modifier {
    val s = LocalSkin.current
    val glow by animateFloatAsState(if (flash == key) 0.16f else 0f, tween(450), label = "flash")
    val corner = minOf(s.radius, 12.dp)
    return this
        .onGloballyPositioned { places[key] = it }
        // Drawn a little wider than the row, so the glow doesn't touch the text.
        .drawBehind {
            if (glow > 0f) {
                val pad = 10.dp.toPx()
                drawRoundRect(
                    color = s.accent.copy(alpha = glow),
                    topLeft = Offset(-pad, 0f),
                    size = androidx.compose.ui.geometry.Size(size.width + pad * 2, size.height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner.toPx()),
                )
            }
        }
}

@Composable
private fun AppIcon(app: AppItem, size: Dp = 42.dp) {
    val s = LocalSkin.current
    val shape = RoundedCornerShape(if (s.radius < 6.dp) s.radius else 12.dp)
    if (app.icon != null) {
        Image(app.icon, contentDescription = null, modifier = Modifier.size(size).clip(shape))
    } else {
        Box(Modifier.size(size).clip(shape).background(s.border))
    }
}

/** The light an app will glow in: a soft glowing dot, or a flat outlined one in paper-like themes. */
@Composable
private fun LightDot(color: Int?, size: Dp = 16.dp) {
    val s = LocalSkin.current
    if (color == null) {
        // An empty ring for "no light". Where the theme's outline is near white, use the muted text colour.
        val ring = if (!s.dark && s.border.luminance() > 0.8f) s.muted.copy(alpha = 0.5f) else s.border
        Box(Modifier.size(size).clip(CircleShape).border(1.5.dp, ring, CircleShape))
        return
    }
    val c = Color(color)
    // A pale light on a light theme gets a thin dark ring, or it disappears into the page.
    val ring = !s.glow || (!s.dark && c.luminance() > 0.7f)
    Canvas(Modifier.size(size * 2)) {
        val r = size.toPx() / 2
        if (s.glow) drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.55f), Color.Transparent), center, r * 2), r * 2)
        drawCircle(c, r)
        if (ring) drawCircle(if (s.glow) Color(0x59111111) else s.text, r, style = androidx.compose.ui.graphics.drawscope.Stroke(if (s.glow) 1.dp.toPx() else 1.5.dp.toPx()))
    }
}

@Composable
private fun describe(color: Int?, matchesLogo: Boolean, priority: Boolean = false) = when {
    color == null -> stringResource(R.string.row_no_light)
    matchesLogo -> stringResource(R.string.row_logo_colour)
    else -> colorName(color)
} + if (priority && color != null) stringResource(R.string.row_priority_suffix) else ""

/** Apps marked as priority, for the rows to label. */
private val LocalPriority = androidx.compose.runtime.compositionLocalOf { emptySet<String>() }

@Composable
private fun AppRow(app: AppItem, color: Int?, matchesLogo: Boolean, number: Int?, onClick: () -> Unit) {
    val s = LocalSkin.current
    val content: @Composable RowScope.() -> Unit = {
        if (s.rows == RowStyle.Line && s.label == androidx.compose.ui.text.font.FontFamily.Monospace) {
            Text(number?.let { "%02d".format(it) } ?: "--", style = labelStyle(), modifier = Modifier.width(28.dp))
        }
        AppIcon(app)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                app.label, color = if (color == null && s.rows == RowStyle.Line) s.muted else s.text,
                fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                fontFamily = if (s.heading == androidx.compose.ui.text.font.FontFamily.Serif) s.heading else null,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                describe(color, matchesLogo, app.pkg in LocalPriority.current).let {
                    if (s.label == androidx.compose.ui.text.font.FontFamily.Monospace) it.uppercase() else it
                },
                color = s.muted,
                fontSize = if (s.label == androidx.compose.ui.text.font.FontFamily.Monospace) 11.sp else 13.sp,
                fontFamily = s.label,
            )
        }
        Spacer(Modifier.width(8.dp))
        LightDot(color)
        Spacer(Modifier.width(12.dp)) // leave room for the fast scroller
    }
    when (s.rows) {
        RowStyle.Line -> Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp)
                .bottomRule(s.border).padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
        RowStyle.Plain -> Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp).clip(s.shape).clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
        else -> Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
                .skyLedge(s.radius)
                .skinSurface(fill = if (color == null && s.surfaceStyle == SurfaceStyle.Flat) s.surface.copy(alpha = s.surface.alpha * 0.55f) else null)
                .clip(s.shape).clickable(onClick = onClick)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    }
}

/** Bento: two glowing apps side by side, each a tile filled with its light colour. */
@Composable
private fun TileRow(apps: List<AppItem>, colors: Map<String, Int>, logoApps: Set<String>, onClick: (AppItem) -> Unit) {
    val s = LocalSkin.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        apps.forEach { app ->
            val c = Color(colors[app.pkg] ?: LedPalette.default)
            val ink = if (c.luminance() > 0.4f) Color(0xFF0E0E10) else Color.White
            Column(
                Modifier.weight(1f).height(128.dp).clip(s.shape).background(c).clickable { onClick(app) }.padding(14.dp),
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x33000000)), contentAlignment = Alignment.Center) {
                    AppIcon(app, 34.dp)
                }
                Spacer(Modifier.weight(1f))
                Text(app.label, color = ink, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(describe(colors[app.pkg], app.pkg in logoApps, app.pkg in LocalPriority.current), color = ink.copy(alpha = 0.75f), fontSize = 12.sp, maxLines = 1)
            }
        }
        if (apps.size == 1) Spacer(Modifier.weight(1f))
    }
}

// ---------------------------------------------------------------- Colour dialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorDialog(
    app: AppItem,
    current: Int?,
    matchesLogo: Boolean,
    settings: LightSettings,
    onPick: (Int?) -> Unit,
    onUseLogo: () -> Unit,
    onDismiss: () -> Unit,
    priority: Boolean = false,
    onPriority: (Boolean) -> Unit = {},
    blink: Blink = Blink.Pulse,
    onBlink: (Blink, Int) -> Unit = { _, _ -> },
) {
    val s = LocalSkin.current
    val suggested = remember(app.pkg) { LedPalette.suggestedFor(app.pkg) }
    var useLogo by remember(app.pkg) { mutableStateOf(matchesLogo) }
    // A colour the user mixed themselves (not a preset, not the logo colour).
    val currentCustom = current?.takeIf { c -> !matchesLogo && LedPalette.colors.none { it.argb == c } }
    var customizing by remember(app.pkg) { mutableStateOf(false) }
    var custom by remember(app.pkg) { mutableIntStateOf(currentCustom ?: current ?: suggested) }
    val dialogShape = RoundedCornerShape(if (s.radius < 6.dp) s.radius else 28.dp)

    if (customizing) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = s.dialog,
            shape = dialogShape,
            title = { Text(s.headingText(stringResource(R.string.custom_colour)), color = s.text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DotStage(settings, listOf(Light(custom, blink)))
                    CustomColorPicker(initial = currentCustom ?: current ?: suggested) { custom = it }
                }
            },
            confirmButton = { PrimaryButton(stringResource(R.string.save)) { onPick(custom) } },
            dismissButton = { HTextButton(onClick = { customizing = false }) { Text(stringResource(R.string.back), color = s.text) } },
        )
        return
    }

    val shown = when {
        useLogo -> app.logoColor
        else -> current ?: suggested
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = s.dialog,
        shape = dialogShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(app, 40.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(app.label, color = s.text, fontFamily = s.heading, fontWeight = s.headingWeight, fontStyle = s.headingStyle, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.colour_dialog_sub), color = s.muted, fontSize = 13.sp)
                }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                DotStage(settings, listOf(Light(shown, blink)))
                Row(
                    Modifier.fillMaxWidth().skinSurface(selected = useLogo).clip(s.shape)
                        .clickable { useLogo = !useLogo }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LightDot(app.logoColor, 14.dp)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.match_logo), color = s.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(stringResource(R.string.match_logo_sub), color = s.muted, fontSize = 12.sp)
                    }
                    HSwitch(checked = useLogo, onCheckedChange = { useLogo = it })
                }
                // Only an app that already has a light can be put first.
                if (current != null) {
                    Row(
                        Modifier.fillMaxWidth().skinSurface(selected = priority).clip(s.shape)
                            .clickable { onPriority(!priority) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(14.dp), contentAlignment = Alignment.Center) {
                            Text("★", color = if (priority) s.accent else s.muted, fontSize = 16.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.priority), color = s.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(stringResource(R.string.priority_sub), color = s.muted, fontSize = 12.sp)
                        }
                        HSwitch(checked = priority, onCheckedChange = onPriority)
                    }
                }
                // How it blinks: tell apps apart without even seeing the colour.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.labelText(stringResource(R.string.blink_pattern)), style = labelStyle())
                    Choices(Blink.entries.map { it to stringResource(it.label) }, blink) { onBlink(it, shown) }
                    Text(stringResource(blink.about), color = s.muted, fontSize = 12.sp)
                }
                Text(
                    s.labelText(if (useLogo) stringResource(R.string.turn_off_to_choose) else stringResource(R.string.or_choose)),
                    style = labelStyle(),
                )
                FlowRow(
                    modifier = Modifier.alpha(if (useLogo) 0.35f else 1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LedPalette.colors.forEach { c ->
                        val isCurrent = !useLogo && !matchesLogo && c.argb == current
                        Swatch(
                            Color(c.argb),
                            selected = isCurrent || (!useLogo && current == null && c.argb == suggested),
                            checked = isCurrent,
                            modifier = Modifier.clickable(enabled = !useLogo) { onPick(c.argb) },
                        )
                    }
                    CustomSwatch(color = currentCustom.takeIf { !useLogo }, enabled = !useLogo) { customizing = true }
                }
            }
        },
        confirmButton = {
            if (useLogo) PrimaryButton(stringResource(R.string.save), onUseLogo)
        },
        dismissButton = {
            Row {
                if (current != null) HTextButton(onClick = { onPick(null) }) { Text(stringResource(R.string.turn_off), color = s.text) }
                HTextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = s.muted) }
            }
        },
    )
}

/** Opens the free colour picker. Shows the app's own mixed colour when it has one, else a rainbow. */
@Composable
private fun CustomSwatch(color: Int?, enabled: Boolean, onClick: () -> Unit) {
    val s = LocalSkin.current
    val rainbow = remember {
        Brush.sweepGradient((0..6).map { Color(android.graphics.Color.HSVToColor(floatArrayOf(it * 60f % 360f, 1f, 1f))) })
    }
    val shape = swatchShape(s)
    Box(
        Modifier.size(42.dp).clip(shape)
            .then(if (color != null) Modifier.background(Color(color)) else Modifier.background(rainbow))
            .border(if (color != null) 3.dp else 1.dp, if (color != null) s.text else s.border, shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (color != null) {
            val tint = if (Color(color).luminance() > 0.5f) Color.Black else Color.White
            Icon(Icons.Default.Check, contentDescription = stringResource(R.string.custom_colour_selected), tint = tint)
        } else {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.custom_colour), tint = Color.White)
        }
    }
}

private fun swatchShape(s: Skin) = if (s.radius < 6.dp) RoundedCornerShape(s.radius) else CircleShape

@Composable
private fun Swatch(color: Color, selected: Boolean, checked: Boolean, modifier: Modifier = Modifier) {
    val s = LocalSkin.current
    val shape = swatchShape(s)
    Box(
        modifier.size(42.dp).clip(shape).background(color)
            .border(if (selected) 3.dp else 1.dp, if (selected) s.text else s.border, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(Icons.Default.Check, contentDescription = stringResource(R.string.selected), tint = if (color.luminance() > 0.5f) Color.Black else Color.White)
        }
    }
}

/** "30 dp right", "30 dp left" or "In the middle", for a distance from the middle of the screen. */
@Composable
private fun sideLabel(dp: Int) = when {
    dp > 0 -> stringResource(R.string.side_right, dp)
    dp < 0 -> stringResource(R.string.side_left, -dp)
    else -> stringResource(R.string.side_middle)
}

@Composable
private fun colorName(argb: Int): String {
    val named = LedPalette.colors.firstOrNull { it.argb == argb } ?: return stringResource(R.string.colour_custom_hex, toHex(argb))
    return COLOUR_NAMES[named.name]?.let { stringResource(it) } ?: named.name
}

/** The palette's colours in the app's language. */
private val COLOUR_NAMES = mapOf(
    "Red" to R.string.colour_red, "Orange" to R.string.colour_orange, "Amber" to R.string.colour_amber,
    "Yellow" to R.string.colour_yellow, "Lime" to R.string.colour_lime, "Green" to R.string.colour_green,
    "Teal" to R.string.colour_teal, "Cyan" to R.string.colour_cyan, "Blue" to R.string.colour_blue,
    "Indigo" to R.string.colour_indigo, "Purple" to R.string.colour_purple, "Pink" to R.string.colour_pink,
    "White" to R.string.colour_white,
)

// ---------------------------------------------------------------- Buttons and chips

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit) {
    val s = LocalSkin.current
    val shape = if (s.radius < 6.dp) RoundedCornerShape(s.radius) else RoundedCornerShape(50)
    Box(
        Modifier.heightIn(min = 44.dp)
            .then(if (s.surfaceStyle == SurfaceStyle.Brutal) Modifier.skinSurface(selected = true) else Modifier.clip(shape).background(s.accent))
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(s.labelText(text), color = s.onAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = s.label)
    }
}

@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit) {
    val s = LocalSkin.current
    val shape = if (s.radius < 6.dp) RoundedCornerShape(s.radius) else RoundedCornerShape(50)
    Box(
        Modifier.heightIn(min = 44.dp).clip(shape).border(if (s.surfaceStyle == SurfaceStyle.Brutal) 2.dp else 1.dp, if (s.surfaceStyle == SurfaceStyle.Brutal) s.border else s.muted, shape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(s.labelText(text), color = s.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, fontFamily = s.label)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> Choices(options: List<Pair<T, String>>, selected: T, onPick: (T) -> Unit) {
    val s = LocalSkin.current
    val shape = if (s.radius < 6.dp) RoundedCornerShape(s.radius) else RoundedCornerShape(50)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            val on = value == selected
            Box(
                Modifier.heightIn(min = 38.dp).clip(shape)
                    .background(if (on) s.accent else Color.Transparent)
                    .border(if (s.surfaceStyle == SurfaceStyle.Brutal) 2.dp else 1.dp, if (on && s.surfaceStyle != SurfaceStyle.Brutal) s.accent else s.border, shape)
                    .selectable(selected = on, role = Role.RadioButton) { onPick(value) }.padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(s.labelText(label), color = if (on) s.onAccent else s.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = s.label)
            }
        }
    }
}

// ---------------------------------------------------------------- Light tab

@Composable
private fun LightTab(vm: MainViewModel, s: LightSettings, jumpTo: String?, onCheck: () -> Unit, onJumped: () -> Unit) {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    // Plain holders, not state: they change on every scroll and nothing needs to redraw for them.
    val content = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val places = remember { HashMap<String, LayoutCoordinates>() }
    var flash by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(jumpTo) {
        // Side swap only exists while rotation is on; otherwise show the rotation switch.
        val target = when {
            jumpTo == null -> return@LaunchedEffect
            jumpTo == JUMP_SWAP && !s.rotate -> JUMP_ROTATE
            else -> jumpTo
        }
        delay(320) // let the page slide in first
        val c = content[0]
        val t = places[target]
        if (c != null && t != null && c.isAttached && t.isAttached) {
            val y = c.localPositionOf(t, Offset.Zero).y - with(density) { 72.dp.toPx() }
            scroll.animateScrollTo(y.roundToInt().coerceIn(0, scroll.maxValue))
        }
        flash = target
        onJumped()
    }
    LaunchedEffect(flash) {
        if (flash != null) { delay(1600); flash = null }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(scroll)
            .onGloballyPositioned { content[0] = it }
            .padding(horizontal = 20.dp),
    ) {
        val ctx = LocalContext.current
        val spot = remember(s.ringFit) { CameraRing.spot(ctx) }
        val ring = s.ringMode && spot != null
        Group(stringResource(R.string.light_style)) {
            Field(
                stringResource(R.string.light_looks),
                when {
                    spot == null -> stringResource(R.string.light_looks_no_camera)
                    ring -> stringResource(R.string.light_looks_ring)
                    else -> stringResource(R.string.light_looks_dot)
                },
            ) {
                Choices(
                    if (spot == null) listOf(false to stringResource(R.string.style_dot)) else listOf(false to stringResource(R.string.style_dot), true to stringResource(R.string.style_ring)),
                    ring,
                ) { on -> vm.update(s.copy(ringMode = on), preview = true) }
            }
        }

        if (ring) Group(stringResource(R.string.ring_size)) {
            Text(
                stringResource(R.string.ring_size_about),
                color = LocalSkin.current.muted, fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            LabeledSlider(
                stringResource(R.string.ring_thickness), stringResource(R.string.dp_decimal, CameraRing.thicknessDp(s.dotSizeDp)),
                s.dotSizeDp.coerceIn(6, 16).toFloat(), 6f..16f,
            ) {
                vm.update(s.copy(dotSizeDp = it.roundToInt()), preview = true)
            }
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(stringResource(R.string.preview_light)) { vm.preview() }
                SecondaryButton(stringResource(R.string.reset)) { vm.update(s.copy(dotSizeDp = LedPrefs.DEFAULT_SIZE_DP), preview = true) }
            }
        } else Group(stringResource(R.string.size_position)) {
            Text(
                stringResource(R.string.size_position_about),
                color = LocalSkin.current.muted, fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            LabeledSlider(stringResource(R.string.dot_size), stringResource(R.string.dp_value, s.dotSizeDp), s.dotSizeDp.toFloat(), 4f..32f) {
                vm.update(s.copy(dotSizeDp = it.roundToInt()), preview = true)
            }
            LabeledSlider(stringResource(R.string.left_right), sideLabel(s.offsetXDp), s.offsetXDp.toFloat(), -200f..200f) {
                vm.update(s.copy(offsetXDp = it.roundToInt()), preview = true)
            }
            LabeledSlider(stringResource(R.string.distance_top), stringResource(R.string.dp_value, s.offsetYDp), s.offsetYDp.toFloat(), 0f..200f) {
                vm.update(s.copy(offsetYDp = it.roundToInt()), preview = true)
            }
            // Back to the out-of-the-box spot: halfway down this phone's status bar.
            val ctx = LocalContext.current
            val defaultY = remember { LedPrefs(ctx).defaultYDp }
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(stringResource(R.string.preview_light)) { vm.preview() }
                SecondaryButton(stringResource(R.string.reset)) {
                    vm.update(s.copy(dotSizeDp = LedPrefs.DEFAULT_SIZE_DP, offsetXDp = LedPrefs.DEFAULT_X_DP, offsetYDp = defaultY), preview = true)
                }
            }
        }

        Group(stringResource(R.string.when_shows)) {
            SwitchRow(
                title = stringResource(R.string.while_using),
                detail = stringResource(R.string.while_using_about),
                checked = s.showWhileUsing,
            ) { vm.update(s.copy(showWhileUsing = it)) }
            Rule()
            SwitchRow(
                title = stringResource(R.string.screen_off),
                detail = stringResource(R.string.screen_off_about),
                checked = s.screenOffLight,
            ) { vm.update(s.copy(screenOffLight = it)) }
            if (s.screenOffLight) {
                Rule()
                Field(
                    stringResource(R.string.timeout_title),
                    when (s.timeoutMinutes) {
                        0 -> stringResource(R.string.timeout_never)
                        else -> stringResource(R.string.timeout_after, minutesText(s.timeoutMinutes))
                    },
                ) {
                    Choices(
                        listOf(5, 15, 30, 60, 0).map { it to if (it == 0) stringResource(R.string.until_check) else minutesShort(it) },
                        s.timeoutMinutes,
                    ) { vm.update(s.copy(timeoutMinutes = it)) }
                }
                Rule()
                LabeledSlider(
                    stringResource(R.string.brightness), stringResource(R.string.percent, s.screenOffBrightness), s.screenOffBrightness.toFloat(), 5f..100f,
                    detail = stringResource(R.string.brightness_about),
                ) {
                    vm.update(s.copy(screenOffBrightness = it.roundToInt()))
                }
            }
        }

        Group(stringResource(R.string.quiet_hours)) {
            SwitchRow(
                title = stringResource(R.string.quiet_hours),
                detail = if (s.quietEnabled) {
                    stringResource(R.string.quiet_on_about, clockText(s.quietStartMin), clockText(s.quietEndMin))
                } else {
                    stringResource(R.string.quiet_off_about)
                },
                checked = s.quietEnabled,
            ) { vm.update(s.copy(quietEnabled = it)) }
            if (s.quietEnabled) {
                Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TimeButton(stringResource(R.string.starts), stringResource(R.string.quiet_start_title), s.quietStartMin, Modifier.weight(1f)) { vm.update(s.copy(quietStartMin = it)) }
                    TimeButton(stringResource(R.string.ends), stringResource(R.string.quiet_end_title), s.quietEndMin, Modifier.weight(1f)) { vm.update(s.copy(quietEndMin = it)) }
                }
            }
            Rule()
            SwitchRow(
                title = stringResource(R.string.follow_dnd),
                detail = stringResource(R.string.follow_dnd_about),
                checked = s.quietFollowDnd,
            ) { vm.update(s.copy(quietFollowDnd = it)) }
        }

        Group(stringResource(R.string.bedtime)) {
            SwitchRow(
                title = stringResource(R.string.pocket),
                detail = stringResource(R.string.pocket_about),
                checked = s.pocketGuard,
            ) { vm.update(s.copy(pocketGuard = it)) }
            SwitchRow(
                title = stringResource(R.string.peek),
                detail = stringResource(R.string.peek_about),
                checked = s.peek,
            ) { vm.update(s.copy(peek = it)) }
            SwitchRow(
                title = stringResource(R.string.charging_light),
                detail = stringResource(R.string.charging_light_about),
                checked = s.chargingLight,
            ) { vm.update(s.copy(chargingLight = it)) }
            SwitchRow(
                title = stringResource(R.string.low_battery_light),
                detail = stringResource(R.string.low_battery_light_about, com.nikhilvarun.dotnotification.led.BatteryState.LOW_PERCENT),
                checked = s.lowBatteryDot,
            ) { vm.update(s.copy(lowBatteryDot = it)) }
            Field(
                stringResource(R.string.low_battery_mode),
                when (s.lowBatteryMode) {
                    LedPrefs.LOW_PAUSE -> stringResource(R.string.low_pause_about, com.nikhilvarun.dotnotification.led.BatteryState.LOW_PERCENT)
                    LedPrefs.LOW_NORMAL -> stringResource(R.string.low_normal_about)
                    else -> stringResource(R.string.low_dim_about, com.nikhilvarun.dotnotification.led.BatteryState.LOW_PERCENT)
                },
            ) {
                Choices(
                    listOf(LedPrefs.LOW_DIM to stringResource(R.string.low_dim), LedPrefs.LOW_PAUSE to stringResource(R.string.low_pause), LedPrefs.LOW_NORMAL to stringResource(R.string.low_normal)),
                    s.lowBatteryMode,
                ) { vm.update(s.copy(lowBatteryMode = it)) }
            }
        }

        Group(stringResource(R.string.burn_in)) {
            Box(Modifier.jumpTarget(JUMP_ROTATE, flash, places)) { SwitchRow(
                title = if (ring) stringResource(R.string.breathe_ring) else stringResource(R.string.rotate_dot),
                detail = if (ring) {
                    stringResource(R.string.breathe_ring_about)
                } else {
                    stringResource(R.string.rotate_dot_about)
                },
                checked = s.rotate,
            ) { vm.update(s.copy(rotate = it)) } }
            if (s.rotate && !ring) {
                Rule()
                Field(
                    stringResource(R.string.circle_size),
                    stringResource(R.string.circle_size_about),
                ) {
                    Choices(listOf(3 to stringResource(R.string.size_small), 6 to stringResource(R.string.size_medium), 10 to stringResource(R.string.size_large)), s.orbitDp) {
                        vm.update(s.copy(orbitDp = it), preview = true)
                    }
                }
                Rule()
                // Swapping sides is part of rotation: the dot keeps circling on whichever side it is.
                val other = if (s.offsetXDp > 0) stringResource(R.string.side_word_left) else stringResource(R.string.side_word_right)
                Box(Modifier.jumpTarget(JUMP_SWAP, flash, places)) { SwitchRow(
                    title = stringResource(R.string.swap_sides),
                    detail = if (s.offsetXDp == 0) {
                        stringResource(R.string.swap_sides_middle)
                    } else {
                        stringResource(R.string.swap_sides_about, s.swapMinutes, other, kotlin.math.abs(s.offsetXDp))
                    },
                    checked = s.autoSwap,
                ) { vm.update(s.copy(autoSwap = it)) } }
                if (s.autoSwap && s.offsetXDp != 0) {
                    Field(stringResource(R.string.swap_every)) {
                        Choices(listOf(1, 5, 15, 30).map { it to stringResource(R.string.minutes_short, it) }, s.swapMinutes) {
                            vm.update(s.copy(swapMinutes = it))
                        }
                    }
                }
            }
        }

        Group(stringResource(R.string.quick_settings)) { QuickTileRow() }

        Group(stringResource(R.string.not_showing)) {
            Text(
                stringResource(R.string.not_showing_about),
                color = LocalSkin.current.muted, fontSize = 13.sp, lineHeight = 20.sp,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            Row(Modifier.padding(vertical = 8.dp)) { PrimaryButton(stringResource(R.string.is_working), onCheck) }
        }
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars).height(32.dp))
    }
}

@Composable
private fun minutesShort(m: Int) = if (m >= 60) plural(R.plurals.hours, m / 60, m / 60) else stringResource(R.string.minutes_short, m)
@Composable
private fun minutesText(m: Int) = if (m >= 60) plural(R.plurals.hours, m / 60, m / 60) else plural(R.plurals.minutes, m, m)

/**
 * Offers the Quick Settings tile. Android 13+ can add it in one tap; older versions need the
 * user to drag it in from the shade's edit mode.
 */
@Composable
private fun QuickTileRow() {
    val s = LocalSkin.current
    val ctx = LocalContext.current
    val oneTap = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU
    var note by remember { mutableStateOf<String?>(null) }
    Text(
        stringResource(R.string.tile_about) + if (oneTap) "" else " " + stringResource(R.string.tile_how_to_add),
        color = s.muted, fontSize = 13.sp, lineHeight = 20.sp,
        modifier = Modifier.padding(vertical = 4.dp),
    )
    if (oneTap) {
        Row(Modifier.padding(vertical = 8.dp)) {
            val appName = stringResource(R.string.app_name)
            val added = stringResource(R.string.tile_added)
            val already = stringResource(R.string.tile_already)
            val refused = stringResource(R.string.tile_refused)
            PrimaryButton(stringResource(R.string.tile_add)) {
                val sbm = ctx.getSystemService(android.app.StatusBarManager::class.java)
                sbm.requestAddTileService(
                    android.content.ComponentName(ctx, com.nikhilvarun.dotnotification.led.LightTileService::class.java),
                    appName,
                    android.graphics.drawable.Icon.createWithResource(ctx, com.nikhilvarun.dotnotification.R.drawable.ic_stat_dot),
                    ctx.mainExecutor,
                ) { result ->
                    note = when (result) {
                        android.app.StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> added
                        android.app.StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> already
                        android.app.StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> null
                        else -> refused
                    }
                }
            }
        }
    }
    note?.let { Text(it, color = s.text, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp)) }
}

/** A titled card holding related settings. */
@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    val s = LocalSkin.current
    Text(s.labelText(title), style = labelStyle(), modifier = Modifier.padding(top = 18.dp, bottom = 10.dp, start = 4.dp).semantics { heading() })
    Column(
        Modifier.fillMaxWidth().skyLedge(s.radius).then(
            if (s.rows == RowStyle.Line) Modifier.border(1.dp, s.border, s.shape) else Modifier.skinSurface(),
        ).padding(horizontal = 16.dp, vertical = 8.dp),
    ) { content() }
}

@Composable
private fun Rule() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(LocalSkin.current.border))
}

@Composable
private fun Field(title: String, detail: String? = null, content: @Composable () -> Unit) {
    val s = LocalSkin.current
    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, color = s.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        content()
        if (detail != null) Text(detail, color = s.muted, fontSize = 13.sp)
    }
}

@Composable
internal fun SwitchRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val s = LocalSkin.current
    val haptic = rememberHaptic()

    Row(
        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = { haptic(Haptic.Toggle); onChange(it) })
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = s.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(detail, color = s.muted, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Spacer(Modifier.width(12.dp))
        // The whole row is the switch, so the switch itself isn't a second stop for TalkBack.
        HSwitch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    detail: String? = null,
    onChange: (Float) -> Unit,
) {
    val s = LocalSkin.current
    Column(Modifier.padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = s.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(s.labelText(valueText), style = labelStyle().copy(fontSize = 13.sp))
        }
        // Detents: a tick about every 5% of the way, and at each end.
        val notch = rememberNotches(range)
        Slider(
            value = value, onValueChange = { notch(it); onChange(it) }, valueRange = range,
            colors = SliderDefaults.colors(inactiveTrackColor = s.muted.copy(alpha = 0.3f)),
        )
        if (detail != null) Text(detail, color = s.muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
    }
}


/** A time of day (minutes after midnight) in the phone's own format, like 11:00 pm or 23:00. */
@Composable
private fun clockText(minutes: Int): String {
    val ctx = LocalContext.current
    val c = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, minutes / 60)
        set(java.util.Calendar.MINUTE, minutes % 60)
    }
    return android.text.format.DateFormat.getTimeFormat(ctx).format(c.time)
}

/** A labelled time that opens the clock picker when tapped. */
@Composable
private fun TimeButton(label: String, dialogTitle: String, minutes: Int, modifier: Modifier, onPick: (Int) -> Unit) {
    val s = LocalSkin.current
    var open by remember { mutableStateOf(false) }
    Column(
        modifier.clip(s.shape).border(1.dp, s.border, s.shape)
            .clickable { open = true }
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(s.labelText(label), style = labelStyle())
        Text(clockText(minutes), color = s.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    }
    if (open) {
        QuietTimeDialog(
            title = dialogTitle,
            minutes = minutes,
            onDismiss = { open = false },
            onPick = { onPick(it); open = false },
        )
    }
}

/**
 * The Material 3 clock: a dial you drag to set the hour, then the minutes, with a switch to
 * type the time instead. Coloured to match the current theme, and follows the phone's 12/24-hour setting.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuietTimeDialog(title: String, minutes: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val s = LocalSkin.current
    val ctx = LocalContext.current
    val state = rememberTimePickerState(
        initialHour = minutes / 60,
        initialMinute = minutes % 60,
        is24Hour = android.text.format.DateFormat.is24HourFormat(ctx),
    )
    var typing by remember { mutableStateOf(false) }
    val soft = s.accent.copy(alpha = 0.18f)
    // A face for the dial a shade off the dialog, so it shows in light and dark themes alike.
    val face = androidx.compose.ui.graphics.lerp(s.dialog, s.text, if (s.dark) 0.10f else 0.06f)
    val colors = TimePickerDefaults.colors(
        clockDialColor = face,
        clockDialSelectedContentColor = s.onAccent,
        clockDialUnselectedContentColor = s.text,
        selectorColor = s.accent,
        containerColor = s.dialog,
        periodSelectorBorderColor = s.border,
        periodSelectorSelectedContainerColor = soft,
        periodSelectorUnselectedContainerColor = Color.Transparent,
        periodSelectorSelectedContentColor = s.text,
        periodSelectorUnselectedContentColor = s.muted,
        timeSelectorSelectedContainerColor = soft,
        timeSelectorUnselectedContainerColor = face,
        timeSelectorSelectedContentColor = s.text,
        timeSelectorUnselectedContentColor = s.muted,
    )
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier.padding(horizontal = 20.dp).clip(RoundedCornerShape(28.dp)).background(s.dialog)
                .border(1.dp, s.border, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                s.labelText(if (typing) stringResource(R.string.type_time_title) else stringResource(R.string.set_time_title)),
                style = labelStyle(), modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            )
            Text(
                title, color = s.text, fontFamily = s.heading, fontWeight = s.headingWeight,
                fontStyle = s.headingStyle, fontSize = 22.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
            )
            // A tick for every hour and minute the dial (or typing) moves through.
            val dialHaptic = rememberHaptic()
            LaunchedEffect(state) {
                var first = true
                androidx.compose.runtime.snapshotFlow { state.hour * 60 + state.minute }.collect {
                    if (!first) dialHaptic(Haptic.Tick)
                    first = false
                }
            }
            if (typing) TimeInput(state, colors = colors) else TimePicker(state, colors = colors)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                // Switch between the dial and typing the time, like the Clock app.
                HTextButton(onClick = { typing = !typing }) {
                    Text(if (typing) stringResource(R.string.use_dial) else stringResource(R.string.type_time), color = s.muted, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.weight(1f))
                HTextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = s.muted, fontWeight = FontWeight.SemiBold) }
                HTextButton(onClick = { onPick(state.hour * 60 + state.minute) }) {
                    Text(stringResource(R.string.set), color = s.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
