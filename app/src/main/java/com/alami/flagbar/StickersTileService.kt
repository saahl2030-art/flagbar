package com.alami.flagbar

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Quick-settings tile.
 * Service on  -> tap turns the accessibility service fully off (so bank apps work).
 * Service off -> tap opens Accessibility settings to turn it back on.
 */
class StickersTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        if (FlagOverlayService.running) {
            FlagOverlayService.stopNow()
            qsTile?.let {
                it.state = Tile.STATE_INACTIVE
                it.label = "Statoo"
                setSub(it, "متوقف")
                it.updateTile()
            }
        } else {
            val i = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                if (Build.VERSION.SDK_INT >= 34) {
                    val pi = PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                    startActivityAndCollapse(pi)
                } else {
                    @Suppress("DEPRECATION")
                    startActivityAndCollapse(i)
                }
            } catch (e: Exception) {
                try { startActivity(i) } catch (e2: Exception) { }
            }
        }
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val on = FlagOverlayService.running
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Statoo"
        setSub(tile, if (on) "اضغط للإيقاف" else "اضغط للتشغيل")
        tile.updateTile()
    }

    private fun setSub(tile: Tile, s: String) {
        if (Build.VERSION.SDK_INT >= 29) tile.subtitle = s
    }
}
