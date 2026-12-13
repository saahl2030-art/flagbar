package com.alami.flagbar

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick-settings tile: show / hide all Statoo stickers from the notification shade. */
class StickersTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val p = Prefs.get(this)
        p.edit().putBoolean(Prefs.KEY_MASTER, !Prefs.master(p)).apply()
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val on = Prefs.master(Prefs.get(this))
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Statoo"
        tile.updateTile()
    }
}
