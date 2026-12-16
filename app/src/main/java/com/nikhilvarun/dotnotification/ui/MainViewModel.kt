/*
 * Dot Notification
 * MainViewModel.kt: Keeps the main screen's data and settings, and saves changes.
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
import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nikhilvarun.dotnotification.data.LedPalette
import com.nikhilvarun.dotnotification.data.LedPrefs
import com.nikhilvarun.dotnotification.data.LiveWeather
import com.nikhilvarun.dotnotification.data.Seasons
import com.nikhilvarun.dotnotification.data.Sky
import com.nikhilvarun.dotnotification.data.Festivals
import com.nikhilvarun.dotnotification.led.Blink
import com.nikhilvarun.dotnotification.led.Light
import com.nikhilvarun.dotnotification.led.LightTileService
import com.nikhilvarun.dotnotification.data.SkyMode
import com.nikhilvarun.dotnotification.led.LedController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** [logoColor] is the light colour taken from the app's icon (see [LogoColor]). */
data class AppItem(val pkg: String, val label: String, val icon: ImageBitmap?, val logoColor: Int)

data class LightSettings(
    val master: Boolean,
    val showWhileUsing: Boolean,
    val screenOffLight: Boolean,
    val timeoutMinutes: Int,
    val dotSizeDp: Int,
    val offsetXDp: Int,
    val offsetYDp: Int,
    val screenOffBrightness: Int,
    val rotate: Boolean,
    val orbitDp: Int,
    val autoSwap: Boolean,
    val swapMinutes: Int,
    /** A ring around the punch-hole camera instead of a dot. */
    val ringMode: Boolean = false,
    /** Changes whenever the camera ring's place may have changed, so previews redraw. Not stored. */
    val ringFit: Int = 0,

    val pocketGuard: Boolean = true,
    val peek: Boolean = true,
    val chargingLight: Boolean = false,
    val lowBatteryDot: Boolean = true,
    val lowBatteryMode: String = LedPrefs.LOW_DIM,

    val quietEnabled: Boolean = false,
    /** Minutes after midnight. */
    val quietStartMin: Int = 23 * 60,
    val quietEndMin: Int = 7 * 60,
    val quietFollowDnd: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = LedPrefs(application)

    private val _apps = MutableStateFlow(AppCatalog.cached)
    val apps: StateFlow<List<AppItem>?> = _apps

    private val _colors = MutableStateFlow(prefs.appColors())
    val colors: StateFlow<Map<String, Int>> = _colors

    private val _logoApps = MutableStateFlow(prefs.logoApps())
    /** Apps whose light matches their logo colour. */
    val logoApps: StateFlow<Set<String>> = _logoApps

    private val _priority = MutableStateFlow(prefs.priorityApps())
    /** Apps that always show first when several lights take turns. */
    val priority: StateFlow<Set<String>> = _priority

    /** The Quick Settings tile can switch the light while the app is open: follow it. */
    private val masterWatch = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == LedPrefs.K_MASTER && _settings.value.master != prefs.masterEnabled) {
            _settings.value = _settings.value.copy(master = prefs.masterEnabled)
        }
    }

    init {
        prefs.listen(masterWatch)
    }

    override fun onCleared() {
        prefs.unlisten(masterWatch)
        super.onCleared()
    }

    private val _blinks = MutableStateFlow(prefs.appBlinks())
    /** Apps whose light blinks in a pattern other than the default pulse. */
    val blinks: StateFlow<Map<String, Blink>> = _blinks

    /** Choose how an app's light blinks, and show it straight away on the real light. */
    fun setBlink(pkg: String, blink: Blink, color: Int) {
        prefs.setBlink(pkg, blink)
        _blinks.value = prefs.appBlinks()
        LedController.preview(listOf(Light(color, blink)))
    }

    fun setPriority(pkg: String, on: Boolean) {
        prefs.setPriority(pkg, on)
        publishColors()
    }

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<LightSettings> = _settings

    private val _onboarded = MutableStateFlow(prefs.onboarded)
    /** False until the first-launch welcome is done. */
    val onboarded: StateFlow<Boolean> = _onboarded

    /** Show the welcome screens again; settings and colours are kept. */
    fun replayWelcome() {
        prefs.onboarded = false
        _onboarded.value = false
    }

    fun finishOnboarding() {
        prefs.onboarded = true
        _onboarded.value = true
        // A new user has just had the tour, so this version's "What's new" has nothing new for them.
        markWhatsNewSeen()
    }

    /** True once after an update, for someone who was already using the app. */
    val whatsNewDue: Boolean
        get() = prefs.onboarded && prefs.whatsNewSeen < WhatsNew.versionCode(getApplication())

    fun markWhatsNewSeen() {
        prefs.whatsNewSeen = WhatsNew.versionCode(getApplication())
    }

    private val _skyMode = MutableStateFlow(SkyMode.byId(prefs.skyMode))
    /** Where the background effect comes from. */
    val skyMode: StateFlow<SkyMode> = _skyMode

    private val _sky = MutableStateFlow(currentSky())
    /** The effect to draw now, or null for none. */
    val sky: StateFlow<Sky?> = _sky

    /** When live weather was last fetched (0 = never), for the "updated" line. */
    private val _weatherAt = MutableStateFlow(prefs.weatherAt)
    val weatherAt: StateFlow<Long> = _weatherAt

    fun setSkyMode(mode: SkyMode) {
        prefs.skyMode = mode.id
        _skyMode.value = mode
        _sky.value = currentSky()
        if (mode == SkyMode.Weather) refreshSky(force = true)
    }

    private val _festivals = MutableStateFlow(prefs.festivals)
    /** Festival skies on their days. */
    val festivals: StateFlow<Boolean> = _festivals

    fun setFestivals(on: Boolean) {
        prefs.festivals = on
        _festivals.value = on
        _sky.value = currentSky()
    }

    /** A festival tried out on the Theme screen, shown in place of today's sky until it's cleared. */
    private var trying: Sky? = null

    fun tryFestival(sky: Sky?) {
        trying = sky
        _sky.value = currentSky()
    }

    /**
     * A festival on its days; otherwise live weather from the cache if it's recent, else the
     * season (also the fallback when offline).
     */
    private fun currentSky(): Sky? = trying
        ?: (if (prefs.festivals) Festivals.today() else null)
        ?: if (SkyMode.byId(prefs.skyMode) == SkyMode.Off) null else weatherOrSeason()

    private fun weatherOrSeason(): Sky = when (SkyMode.byId(prefs.skyMode)) {
        SkyMode.Off, SkyMode.Seasons -> Seasons.now()
        SkyMode.Pick -> prefs.skyPick?.let { id -> Sky.entries.firstOrNull { it.name == id && !it.festival } } ?: Seasons.now()
        SkyMode.Weather -> prefs.weatherSky
            ?.takeIf { System.currentTimeMillis() - prefs.weatherAt < 3 * 60 * 60_000L }
            ?.let { id -> Sky.entries.firstOrNull { it.name == id } }
            ?: Seasons.now()
    }

    private var fetching = false

    /** Called when the app comes to the front. Fetches weather at most every 45 minutes. */
    fun refreshSky(force: Boolean = false) {
        _sky.value = currentSky()
        if (_skyMode.value != SkyMode.Weather || fetching) return
        if (!force && System.currentTimeMillis() - prefs.weatherAt < 45 * 60_000L) return
        fetching = true
        viewModelScope.launch {
            val fresh = LiveWeather.fetch(getApplication())
            fetching = false
            if (fresh != null) {
                prefs.weatherSky = fresh.name
                prefs.weatherAt = System.currentTimeMillis()
                _weatherAt.value = prefs.weatherAt
            }
            _sky.value = currentSky()
        }
    }

    private val _skyPick = MutableStateFlow(pickedSky())
    /** The sky chosen with "Pick one". */
    val skyPick: StateFlow<Sky> = _skyPick

    private fun pickedSky() = prefs.skyPick?.let { id -> Sky.entries.firstOrNull { it.name == id && !it.festival } } ?: Seasons.now()

    fun setSkyPick(sky: Sky) {
        prefs.skyPick = sky.name
        _skyPick.value = sky
        _sky.value = currentSky()
    }

    private val _skinChoice = MutableStateFlow(readSkinChoice())
    /**
     * Which theme to show: one theme, or one for light mode and one for dark mode following the
     * system. The screen works out the actual theme (see [resolveSkin]). Light colours don't depend on it.
     */
    val skinChoice: StateFlow<SkinChoice> = _skinChoice

    private fun readSkinChoice() = SkinChoice(
        id = prefs.skin ?: Skins.default.id,
        auto = prefs.skinAuto,
        lightId = prefs.skinLight ?: SkinChoice.DEFAULT_LIGHT,
        darkId = prefs.skinDark ?: prefs.skin?.takeIf { Skins.isDark(it) } ?: SkinChoice.DEFAULT_DARK,
        custom = CustomSkin.fromJson(prefs.customSkin),
    )

    fun setSkinChoice(c: SkinChoice) {
        prefs.skin = c.id
        prefs.skinAuto = c.auto
        prefs.skinLight = c.lightId
        prefs.skinDark = c.darkId
        _skinChoice.value = readSkinChoice()
    }

    /** Save the theme maker's theme. */
    fun setCustomSkin(c: CustomSkin) {
        prefs.customSkin = c.toJson()
        _skinChoice.value = readSkinChoice()
    }

    private val _haptics = MutableStateFlow(prefs.haptics)
    val haptics: StateFlow<Boolean> = _haptics

    fun setHaptics(on: Boolean) {
        prefs.haptics = on
        _haptics.value = on
    }

    private val _permissions = MutableStateFlow(PermissionState())
    val permissions: StateFlow<PermissionState> = _permissions

    init {
        LedController.init(application)
        viewModelScope.launch {
            // A kept list shows at once; rebuild it quietly to catch installs and removals.
            val apps = AppCatalog.load(application, refresh = _apps.value != null)
            _apps.value = apps
            syncLogoColors(apps)
        }
    }

    fun refreshPermissions() {
        _permissions.value = Permissions.read(getApplication())
    }

    fun setColor(pkg: String, color: Int?) {
        prefs.setColor(pkg, color)
        publishColors()
        if (color != null) LedController.preview(listOf(Light(color, prefs.blinkOf(pkg))))
    }

    fun useLogoColor(app: AppItem) {
        prefs.setLogoColor(app.pkg, app.logoColor)
        publishColors()
        LedController.preview(listOf(Light(app.logoColor, prefs.blinkOf(app.pkg))))
    }

    /** The app's resources in its chosen language, for messages made here. */
    private fun text() = com.nikhilvarun.dotnotification.data.AppLanguage.wrap(getApplication())

    /** Save every choice to a file the user picked. [done] gets a message to show. */
    fun backup(uri: android.net.Uri, done: (String) -> Unit) {
        viewModelScope.launch {
            val msg = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val apps = com.nikhilvarun.dotnotification.data.Backup.export(getApplication(), uri)
                    text().resources.getQuantityString(R.plurals.backup_saved, apps, apps)
                } catch (_: Exception) {
                    text().getString(R.string.backup_save_failed)
                }
            }
            done(msg)
        }
    }

    /**
     * Make a backup file and hand it to Android's share sheet (WhatsApp, Gmail, Drive, Nearby Share…).
     * [done] gets the share intent, or a message if something went wrong.
     */
    fun shareBackup(done: (android.content.Intent?, String?) -> Unit) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val intent = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val file = com.nikhilvarun.dotnotification.data.Backup.exportToCache(app)
                    val uri = androidx.core.content.FileProvider.getUriForFile(app, app.packageName + ".files", file)
                    android.content.Intent(android.content.Intent.ACTION_SEND)
                        .setType("application/json")
                        .putExtra(android.content.Intent.EXTRA_STREAM, uri)
                        .putExtra(android.content.Intent.EXTRA_SUBJECT, text().getString(R.string.backup_subject))
                        .putExtra(
                            android.content.Intent.EXTRA_TEXT,
                            text().getString(R.string.backup_share_text),
                        )
                        .apply {
                            clipData = android.content.ClipData.newRawUri(file.name, uri)
                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                } catch (_: Exception) {
                    null
                }
            }
            if (intent == null) done(null, text().getString(R.string.backup_make_failed))
            else done(android.content.Intent.createChooser(intent, text().getString(R.string.backup_share_title)), null)
        }
    }

    /** Replace every choice with the ones in a backup file, then show them everywhere. */
    fun restore(uri: android.net.Uri, done: (String) -> Unit) {
        viewModelScope.launch {
            val msg = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val r = com.nikhilvarun.dotnotification.data.Backup.restore(getApplication(), uri)
                    val t = text()
                    t.resources.getQuantityString(R.plurals.restored, r.apps, r.apps) +
                        when (r.skipped.size) {
                            0 -> ""
                            1 -> " " + t.getString(R.string.restore_skipped_one, r.skipped[0])
                            else -> " " + t.getString(R.string.restore_skipped_many, r.skipped.size, r.skipped.joinToString(", "))
                        }
                } catch (e: com.nikhilvarun.dotnotification.data.Backup.BadFile) {
                    e.message ?: text().getString(R.string.backup_not_ours)
                } catch (_: Exception) {
                    text().getString(R.string.backup_read_failed)
                }
            }
            reloadAll()
            done(msg)
        }
    }

    /** Everything was replaced underneath (a restore): read it all again and tell the light. */
    private fun reloadAll() {
        publishColors()
        _settings.value = readSettings()
        _skinChoice.value = readSkinChoice()
        _haptics.value = prefs.haptics
        _skyPick.value = pickedSky()
        _skyMode.value = SkyMode.byId(prefs.skyMode)
        _festivals.value = prefs.festivals
        refreshSky(force = true)
        com.nikhilvarun.dotnotification.led.QuietHours.scheduleEnd(getApplication())
        LedController.refresh()
    }

    private fun publishColors() {
        _colors.value = prefs.appColors()
        _logoApps.value = prefs.logoApps()
        LightTileService.refresh(getApplication()) // its subtitle counts the apps
        _blinks.value = prefs.appBlinks()
        _priority.value = prefs.priorityApps()
        LedController.refresh()
    }

    /** An app may have changed its icon since it was set up: keep logo-matched lights in step. */
    private fun syncLogoColors(apps: List<AppItem>) {
        val logo = prefs.logoApps()
        var changed = false
        apps.filter { it.pkg in logo && prefs.colorOf(it.pkg) != it.logoColor }.forEach {
            prefs.setLogoColor(it.pkg, it.logoColor)
            changed = true
        }
        if (changed) publishColors()
    }

    fun update(s: LightSettings, preview: Boolean = false) {
        val switched = s.master != prefs.masterEnabled
        prefs.masterEnabled = s.master
        if (switched) LightTileService.refresh(getApplication())
        prefs.showWhileUsing = s.showWhileUsing
        prefs.screenOffLight = s.screenOffLight
        prefs.timeoutMinutes = s.timeoutMinutes
        prefs.dotSizeDp = s.dotSizeDp
        prefs.offsetXDp = s.offsetXDp
        prefs.offsetYDp = s.offsetYDp
        prefs.screenOffBrightness = s.screenOffBrightness
        prefs.rotate = s.rotate
        prefs.orbitDp = s.orbitDp
        prefs.autoSwap = s.autoSwap
        prefs.swapMinutes = s.swapMinutes
        prefs.lightStyle = if (s.ringMode) LedPrefs.STYLE_RING else LedPrefs.STYLE_DOT
        prefs.quietEnabled = s.quietEnabled
        prefs.quietStartMin = s.quietStartMin
        prefs.quietEndMin = s.quietEndMin
        prefs.quietFollowDnd = s.quietFollowDnd
        prefs.pocketGuard = s.pocketGuard
        prefs.peek = s.peek
        prefs.chargingLight = s.chargingLight
        prefs.lowBatteryDot = s.lowBatteryDot
        prefs.lowBatteryMode = s.lowBatteryMode
        _settings.value = s
        com.nikhilvarun.dotnotification.led.QuietHours.scheduleEnd(getApplication(), prefs)
        LedController.refresh()
        if (preview) preview()
    }

    private var ringCount = 0

    /**
     * Back in the app: the screen may have been rotated or its resolution changed, so the camera
     * ring is worked out again and previews redraw.
     */
    fun refreshRing() {
        _settings.value = readSettings().copy(ringFit = ++ringCount)
    }

    fun preview() {
        val chosen = _colors.value.map { (pkg, c) -> Light(c, prefs.blinkOf(pkg)) }.distinct()
        LedController.preview(chosen.ifEmpty { listOf(Light(LedPalette.default)) })
    }

    private fun readSettings() = LightSettings(
        master = prefs.masterEnabled,
        showWhileUsing = prefs.showWhileUsing,
        screenOffLight = prefs.screenOffLight,
        timeoutMinutes = prefs.timeoutMinutes,
        dotSizeDp = prefs.dotSizeDp,
        offsetXDp = prefs.offsetXDp,
        offsetYDp = prefs.offsetYDp,
        screenOffBrightness = prefs.screenOffBrightness,
        rotate = prefs.rotate,
        orbitDp = prefs.orbitDp,
        autoSwap = prefs.autoSwap,
        swapMinutes = prefs.swapMinutes,
        ringMode = prefs.ringMode,
        quietEnabled = prefs.quietEnabled,
        quietStartMin = prefs.quietStartMin,
        quietEndMin = prefs.quietEndMin,
        quietFollowDnd = prefs.quietFollowDnd,
        pocketGuard = prefs.pocketGuard,
        peek = prefs.peek,
        chargingLight = prefs.chargingLight,
        lowBatteryDot = prefs.lowBatteryDot,
        lowBatteryMode = prefs.lowBatteryMode,
    )
}
