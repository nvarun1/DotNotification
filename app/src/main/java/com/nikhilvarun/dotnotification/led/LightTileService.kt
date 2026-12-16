/*
 * Dot Notification
 * LightTileService.kt: The Quick Settings tile that turns the light on and off.
 *
 * Author:    Nikhil Kumar Varun
 * GitHub:    https://github.com/nvarun1
 * LinkedIn:  https://www.linkedin.com/in/nikhil-kumar-varun/
 * Created:   2026
 *
 * Copyright (c) 2026 Nikhil Kumar Varun. All rights reserved.
 * Made with love in India.
 */

package com.nikhilvarun.dotnotification.led

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.nikhilvarun.dotnotification.R
import com.nikhilvarun.dotnotification.data.LedPrefs

/**
 * The Quick Settings tile: tap to turn the light on or off from the notification shade.
 * Long-press opens the app (MainActivity handles QS_TILE_PREFERENCES).
 * The tile shows how many apps glow, or that quiet hours are on.
 */
class LightTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        show()
    }

    override fun onClick() {
        super.onClick()
        val prefs = LedPrefs(this)
        prefs.masterEnabled = !prefs.masterEnabled
        // The light reacts straight away: it goes out, or comes back for anything unseen.
        LedController.refresh()
        show()
    }

    private fun show() {
        val tile = qsTile ?: return
        val prefs = LedPrefs(this)
        val on = prefs.masterEnabled
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        val t = com.nikhilvarun.dotnotification.data.AppLanguage.wrap(this)
        tile.label = t.getString(R.string.app_name)
        tile.icon = Icon.createWithResource(this, R.drawable.ic_stat_dot)
        tile.contentDescription = t.getString(if (on) R.string.tile_on else R.string.tile_off)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val apps = prefs.appColors().size
            tile.subtitle = when {
                !on -> t.getString(R.string.off)
                QuietHours.isQuiet(this, prefs) -> t.getString(R.string.quiet_hours)
                apps == 0 -> t.getString(R.string.tile_no_apps)
                else -> t.resources.getQuantityString(R.plurals.apps_count, apps, apps)
            }
        }
        tile.updateTile()
    }

    companion object {
        /** Ask the system to redraw the tile, e.g. after the light was switched in the app. */
        fun refresh(ctx: Context) {
            try {
                requestListeningState(ctx, ComponentName(ctx, LightTileService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}
