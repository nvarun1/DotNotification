package com.example.dotnotification.led

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.dotnotification.R
import com.example.dotnotification.data.LedPrefs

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
        tile.label = "Dot Notification"
        tile.icon = Icon.createWithResource(this, R.drawable.ic_stat_dot)
        tile.contentDescription = if (on) "Dot Notification, on" else "Dot Notification, off"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val apps = prefs.appColors().size
            tile.subtitle = when {
                !on -> "Off"
                QuietHours.isQuiet(this, prefs) -> "Quiet hours"
                apps == 0 -> "No apps yet"
                apps == 1 -> "1 app"
                else -> "$apps apps"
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
