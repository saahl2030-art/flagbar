package com.alami.flagbar

import android.accessibilityservice.AccessibilityService
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView

/**
 * Draws the chosen flag on top of the status bar using an accessibility overlay.
 * It does not read any screen content.
 */
class FlagOverlayService : AccessibilityService() {

    private var wm: WindowManager? = null
    private var view: TextView? = null
    private var prefs: SharedPreferences? = null

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        render()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = Prefs.get(this).also { it.registerOnSharedPreferenceChangeListener(listener) }
        render()
    }

    private fun baseParams(): WindowManager.LayoutParams {
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.LEFT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        return lp
    }

    private fun render() {
        val manager = wm ?: return
        val p = prefs ?: return

        if (!Prefs.enabled(p)) {
            removeOverlay()
            return
        }

        val density = resources.displayMetrics.density
        val existing = view
        val params = (existing?.layoutParams as? WindowManager.LayoutParams) ?: baseParams()
        params.x = (Prefs.x(p) * density).toInt()
        params.y = (Prefs.y(p) * density).toInt()

        val tv = existing ?: TextView(this).apply { includeFontPadding = false }
        tv.text = Flags.emoji(Prefs.code(p))
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, Prefs.size(p).toFloat())

        try {
            if (existing == null) {
                manager.addView(tv, params)
                view = tv
            } else {
                manager.updateViewLayout(tv, params)
            }
        } catch (e: Exception) {
            Log.e("FlagBar", "overlay failed", e)
        }
    }

    private fun removeOverlay() {
        val v = view ?: return
        try {
            wm?.removeView(v)
        } catch (e: Exception) {
        }
        view = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        prefs?.unregisterOnSharedPreferenceChangeListener(listener)
        removeOverlay()
        super.onDestroy()
    }
}
