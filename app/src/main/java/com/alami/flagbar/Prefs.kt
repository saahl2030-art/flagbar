package com.alami.flagbar

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val NAME = "flagbar"

    // ---- Flag element ----
    const val KEY_MASTER = "master"          // all stickers on/off (also the quick-settings tile)
    const val KEY_ENABLED = "enabled"        // show flag element
    const val KEY_CODE = "code"              // first flag
    const val KEY_CODE2 = "code2"            // second flag ("" = none)
    const val KEY_FAN = "fan"                // fan design id ("" = none, overrides flags)
    const val KEY_SIZE = "size"              // sp
    const val KEY_X = "x"                    // dp from left
    const val KEY_Y = "y"                    // dp from top
    const val KEY_ALPHA = "alpha"            // 20..100 %
    const val KEY_PCT = "pct"                // show battery % next to flag

    // ---- Fisherman element ----
    const val KEY_FISH_ON = "fish_on"
    const val KEY_FISH_SIZE = "fish_size"    // dp height
    const val KEY_FISH_X = "fish_x"
    const val KEY_FISH_Y = "fish_y"
    const val KEY_FISH_ANIM = "fish_anim"
    const val KEY_FISH_SIT = "fish_sit"     // sit on the phone's real battery

    // ---- Symbols (generic) ----
    const val KEY_SYMS_ON = "syms_on"         // all symbols incl. the fisherman
    const val KEY_SINGLE = "syms_single"      // only one symbol at a time
    const val KEY_SYM_TEXT = "sym_text_value"
    fun kOn(id: String) = "sym_${id}_on"
    fun kSize(id: String) = "sym_${id}_size"
    fun kX(id: String) = "sym_${id}_x"
    fun kY(id: String) = "sym_${id}_y"
    fun kAnim(id: String) = "sym_${id}_anim"

    fun symsOn(p: SharedPreferences) = p.getBoolean(KEY_SYMS_ON, true)
    fun single(p: SharedPreferences) = p.getBoolean(KEY_SINGLE, false)
    fun kHolo(id: String) = "sym_${id}_holo"
    fun kMotion(id: String) = "sym_${id}_motion"
    fun kFrame(id: String) = "sym_${id}_frame"
    /** User-chosen motion for a picture sticker, falling back to the admin default. */
    fun motion(p: SharedPreferences, id: String, def: String): String = p.getString(kMotion(id), null) ?: def
    fun frame(p: SharedPreferences, id: String): String = p.getString(kFrame(id), "none") ?: "none"
    fun holo(p: SharedPreferences, id: String) = p.getBoolean(kHolo(id), false)
    fun symOn(p: SharedPreferences, id: String) = p.getBoolean(kOn(id), false)
    fun symSize(p: SharedPreferences, id: String) = p.getInt(kSize(id), 24)
    fun symX(p: SharedPreferences, id: String) = p.getInt(kX(id), 160)
    fun symY(p: SharedPreferences, id: String) = p.getInt(kY(id), 2)
    fun symAnim(p: SharedPreferences, id: String) = p.getBoolean(kAnim(id), true)
    fun symSizeD(p: SharedPreferences, id: String, def: Int) = p.getInt(kSize(id), def)

    // ---- Personal photo sticker ----
    const val PHOTO = "photo"
    const val KEY_PHOTO_SHAPE = "photo_shape"     // circle | heart | rounded
    const val KEY_PHOTO_MOTION = "photo_motion"   // none | bob | pulse | swing
    const val KEY_PHOTO_VER = "photo_ver"
    const val KEY_CATALOG_VER = "catalog_ver"
    fun photoShape(p: SharedPreferences): String = p.getString(KEY_PHOTO_SHAPE, "circle") ?: "circle"
    fun photoMotion(p: SharedPreferences): String = p.getString(KEY_PHOTO_MOTION, "none") ?: "none"

    fun symText(p: SharedPreferences): String = p.getString(KEY_SYM_TEXT, "Statoo") ?: "Statoo"

    fun get(c: Context): SharedPreferences =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun master(p: SharedPreferences) = p.getBoolean(KEY_MASTER, true)
    fun enabled(p: SharedPreferences) = p.getBoolean(KEY_ENABLED, true)
    fun code(p: SharedPreferences): String = p.getString(KEY_CODE, "AE") ?: "AE"
    fun code2(p: SharedPreferences): String = p.getString(KEY_CODE2, "") ?: ""
    fun fan(p: SharedPreferences): String = p.getString(KEY_FAN, "") ?: ""
    fun size(p: SharedPreferences) = p.getInt(KEY_SIZE, 16)
    fun x(p: SharedPreferences) = p.getInt(KEY_X, 110)
    fun y(p: SharedPreferences) = p.getInt(KEY_Y, 4)
    fun alpha(p: SharedPreferences) = p.getInt(KEY_ALPHA, 100)
    fun pct(p: SharedPreferences) = p.getBoolean(KEY_PCT, false)

    fun fishOn(p: SharedPreferences) = p.getBoolean(KEY_FISH_ON, false)
    fun fishSize(p: SharedPreferences) = p.getInt(KEY_FISH_SIZE, 30)
    fun fishX(p: SharedPreferences) = p.getInt(KEY_FISH_X, 200)
    fun fishY(p: SharedPreferences) = p.getInt(KEY_FISH_Y, 2)
    fun fishAnim(p: SharedPreferences) = p.getBoolean(KEY_FISH_ANIM, true)
    fun fishSit(p: SharedPreferences) = p.getBoolean(KEY_FISH_SIT, true)
}
