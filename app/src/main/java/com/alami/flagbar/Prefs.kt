package com.alami.flagbar

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val NAME = "flagbar"
    const val KEY_CODE = "code"
    const val KEY_SIZE = "size"
    const val KEY_X = "x"
    const val KEY_Y = "y"
    const val KEY_ENABLED = "enabled"

    fun get(c: Context): SharedPreferences =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun code(p: SharedPreferences): String = p.getString(KEY_CODE, "AE") ?: "AE"
    fun size(p: SharedPreferences): Int = p.getInt(KEY_SIZE, 18)      // sp
    fun x(p: SharedPreferences): Int = p.getInt(KEY_X, 110)           // dp from left
    fun y(p: SharedPreferences): Int = p.getInt(KEY_Y, 4)             // dp from top
    fun enabled(p: SharedPreferences): Boolean = p.getBoolean(KEY_ENABLED, true)
}
