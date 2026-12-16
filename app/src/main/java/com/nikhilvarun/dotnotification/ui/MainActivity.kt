/*
 * Dot Notification
 * MainActivity.kt: The app's main window and moving between screens.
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

import android.app.Activity
import android.content.ComponentName
import android.os.Bundle
import android.service.notification.NotificationListenerService
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.nikhilvarun.dotnotification.led.LedController
import com.nikhilvarun.dotnotification.led.LedNotificationListener

class MainActivity : ComponentActivity() {

    /** The app's own language before Android 13 (see AppLanguage). */
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.nikhilvarun.dotnotification.data.AppLanguage.wrap(newBase))
    }
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // The system splash hands over at once; our own screens cover any loading.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val choice by vm.skinChoice.collectAsStateWithLifecycle()
            val haptics by vm.haptics.collectAsStateWithLifecycle()
            // Follows the system's dark mode when the choice asks for it, and Material You's wallpaper colours.
            androidx.compose.runtime.CompositionLocalProvider(LocalHaptics provides haptics) {
                SkinTheme(resolveSkin(choice)) {
                    // A bump whenever any list or page scrolls into its top or bottom.
                    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.edgeHaptics()) { Root(vm) }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshPermissions()
        vm.refreshSky()
        vm.refreshRing()
        // If access is granted but the system killed our listener, ask it to reconnect.
        if (vm.permissions.value.notificationAccess && !LedController.isListenerConnected) {
            NotificationListenerService.requestRebind(ComponentName(this, LedNotificationListener::class.java))
        }
    }
}

/**
 * Which screen to show: the welcome on first launch, then the rotating tips while the
 * app list loads (only on a fresh start; reopening finds the list ready), then the app.
 */
@Composable
private fun Root(vm: MainViewModel) {
    val onboarded by vm.onboarded.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val screen = when {
        !onboarded -> 0
        apps == null -> 1
        else -> 2
    }
    val skin = LocalSkin.current
    // Welcome and loading are always black; the app itself follows its theme.
    LightStatusIcons(lightIcons = screen < 2 || skin.dark)
    Crossfade(targetState = screen, label = "root") {
        when (it) {
            0 -> WelcomeScreen(vm)
            1 -> {
                // The same colours the real light cycles through, priority apps first.
                val colors by vm.colors.collectAsStateWithLifecycle()
                val priority by vm.priority.collectAsStateWithLifecycle()
                val lights = colors.entries
                    .sortedBy { it.key !in priority }
                    .map { it.value }
                    .distinct()
                LoadingTips(lights)
            }
            else -> MainScreen(vm)
        }
    }
}

/** Light status and navigation bar icons on dark screens, dark icons on light themes. */
@Composable
private fun LightStatusIcons(lightIcons: Boolean) {
    val view = LocalView.current
    DisposableEffect(lightIcons) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !lightIcons
        controller.isAppearanceLightNavigationBars = !lightIcons
        onDispose { }
    }
}
