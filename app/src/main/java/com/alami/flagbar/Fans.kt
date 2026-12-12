package com.alami.flagbar

import android.content.Intent
import android.graphics.Color
import android.os.BatteryManager

/** Fan designs: club-style colour stripes only (no official logos). */
data class FanDesign(val id: String, val nameAr: String, val c1: Int, val c2: Int)

object Fans {
    val all = listOf(
        FanDesign("fan_red_white", "أحمر وأبيض", Color.parseColor("#D32F2F"), Color.WHITE),
        FanDesign("fan_blue_white", "أزرق وأبيض", Color.parseColor("#1565C0"), Color.WHITE),
        FanDesign("fan_yellow_black", "أصفر وأسود", Color.parseColor("#FBC02D"), Color.parseColor("#212121")),
        FanDesign("fan_green_white", "أخضر وأبيض", Color.parseColor("#2E7D32"), Color.WHITE),
        FanDesign("fan_maroon_white", "عنابي وأبيض", Color.parseColor("#7B1E3A"), Color.WHITE),
        FanDesign("fan_orange_blue", "برتقالي وأزرق", Color.parseColor("#EF6C00"), Color.parseColor("#0D47A1"))
    )

    fun byId(id: String): FanDesign? = all.firstOrNull { it.id == id }
}

object Stickers {
    /** Arabic label for a flag code or fan design id; "" means none. */
    fun label(id: String): String {
        if (id.isBlank()) return "بدون"
        Fans.byId(id)?.let { return it.nameAr }
        return Flags.all.firstOrNull { it.code == id }?.nameAr ?: id
    }
}

object Battery {
    fun percent(intent: Intent?): Int {
        if (intent == null) return 100
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (level < 0 || scale <= 0) return 100
        return (level * 100 / scale).coerceIn(0, 100)
    }
}
