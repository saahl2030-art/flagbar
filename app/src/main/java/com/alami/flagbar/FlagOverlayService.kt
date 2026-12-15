package com.alami.flagbar

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Build
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Draws the chosen stickers (flag element + fisherman element) on top of the status bar
 * using accessibility overlays. It does not read any screen content.
 */
class FlagOverlayService : AccessibilityService() {

    companion object {
        /** True while the service is actually connected and drawing. */
        @Volatile var running = false
        @Volatile private var instance: FlagOverlayService? = null

        /** Turns the accessibility service fully off (e.g. before opening a bank app). */
        fun stopNow(): Boolean {
            val svc = instance ?: return false
            return try { svc.disableSelf(); true } catch (e: Exception) { false }
        }
    }

    private var wm: WindowManager? = null
    private var prefs: SharedPreferences? = null

    // Flag element
    private var flagBox: LinearLayout? = null
    private var flagText: TextView? = null
    private var badge: BadgeView? = null
    private var pctText: TextView? = null

    // Fisherman element
    private var fisher: FisherView? = null

    // Other symbols, by id
    private val syms = mutableMapOf<String, SymbolView>()

    // Catalog picture stickers + the user's photo
    private val pics = mutableMapOf<String, ImageStickerView>()
    private var photoView: ImageStickerView? = null
    private var photoVer = -1L

    private var level = 80
    private var charging = false

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        render()
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            readBattery(intent)
            updateBatteryViews()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        running = true
        instance = this
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = Prefs.get(this).also { it.registerOnSharedPreferenceChangeListener(listener) }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(batteryReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(batteryReceiver, filter)
        }
        if (sticky != null) readBattery(sticky)

        render()
    }

    private fun readBattery(intent: Intent) {
        val lvl = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (lvl >= 0 && scale > 0) level = lvl * 100 / scale
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
    }

    private fun updateBatteryViews() {
        pctText?.text = "$level%"
        fisher?.let {
            it.level = level
            it.charging = charging
        }
        for (v in syms.values) {
            v.level = level
            v.charging = charging
        }
        for (v in pics.values) v.level = level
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

    private fun place(view: View, xDp: Int, yDp: Int, isNew: Boolean) {
        val manager = wm ?: return
        val d = resources.displayMetrics.density
        val params = (view.layoutParams as? WindowManager.LayoutParams) ?: baseParams()
        params.x = (xDp * d).toInt()
        params.y = (yDp * d).toInt()
        try {
            if (isNew) manager.addView(view, params) else manager.updateViewLayout(view, params)
        } catch (e: Exception) {
            Log.e("FlagBar", "overlay failed", e)
        }
    }

    private fun remove(view: View?) {
        if (view == null) return
        try {
            wm?.removeView(view)
        } catch (e: Exception) {
        }
    }

    private fun render() {
        val p = prefs ?: return
        if (wm == null) return
        renderFlag(p)
        renderFisher(p)
        renderSymbols(p)
        renderCatalog(p)
        renderPhoto(p)
    }

    private fun renderFlag(p: SharedPreferences) {
        if (!Prefs.master(p) || !Prefs.enabled(p)) {
            remove(flagBox)
            flagBox = null; flagText = null; badge = null; pctText = null
            return
        }
        val d = resources.displayMetrics.density
        val isNew = flagBox == null
        val box = flagBox ?: LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        if (isNew) {
            val t = TextView(this).apply { includeFontPadding = false }
            val b = BadgeView(this)
            val pt = TextView(this).apply {
                includeFontPadding = false
                setTextColor(Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
                setShadowLayer(3f, 0f, 0f, Color.BLACK)
                setPadding((3 * d).toInt(), 0, 0, 0)
            }
            box.addView(t)
            box.addView(b)
            box.addView(pt)
            flagBox = box; flagText = t; badge = b; pctText = pt
        }

        val sizeSp = Prefs.size(p).toFloat()
        val fan = Flags.fanById(Prefs.fan(p))
        val t = flagText!!
        val b = badge!!
        val pt = pctText!!

        if (fan != null) {
            t.visibility = View.GONE
            b.visibility = View.VISIBLE
            b.colors = fan.colors
            b.heightPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sizeSp * 0.9f, resources.displayMetrics).toInt()
        } else {
            b.visibility = View.GONE
            t.visibility = View.VISIBLE
            val c2 = Prefs.code2(p)
            t.text = Flags.emoji(Prefs.code(p)) + (if (c2.isNotEmpty()) " " + Flags.emoji(c2) else "")
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        }

        pt.visibility = if (Prefs.pct(p)) View.VISIBLE else View.GONE
        pt.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp * 0.75f)
        pt.text = "$level%"

        box.alpha = Prefs.alpha(p) / 100f
        place(box, Prefs.x(p), Prefs.y(p), isNew)
    }

    private fun renderFisher(p: SharedPreferences) {
        if (!Prefs.master(p) || !Prefs.symsOn(p) || !Prefs.fishOn(p)) {
            remove(fisher)
            fisher = null
            return
        }
        val d = resources.displayMetrics.density
        val isNew = fisher == null
        val f = fisher ?: FisherView(this).also { fisher = it }
        f.heightPx = (Prefs.fishSize(p) * d).toInt()
        f.level = level
        f.charging = charging
        f.animated = Prefs.fishAnim(p)
        f.sitMode = Prefs.fishSit(p)
        place(f, Prefs.fishX(p), Prefs.fishY(p), isNew)
    }

    private fun renderSymbols(p: SharedPreferences) {
        val d = resources.displayMetrics.density
        val showAll = Prefs.master(p) && Prefs.symsOn(p)
        for (sym in Symbols.all) {
            val want = showAll && Prefs.symOn(p, sym.id)
            val existing = syms[sym.id]
            if (!want) {
                if (existing != null) {
                    remove(existing)
                    syms.remove(sym.id)
                }
                continue
            }
            val v = existing ?: SymbolView(this).also { syms[sym.id] = it }
            v.sym = sym
            v.label = Prefs.symText(p)
            v.heightPx = (Prefs.symSize(p, sym.id) * d).toInt()
            v.level = level
            v.charging = charging
            v.animated = Prefs.symAnim(p, sym.id)
            val sx = if (sym.id == "falcon") 0 else Prefs.symX(p, sym.id)
            place(v, sx, Prefs.symY(p, sym.id), existing == null)
        }
    }

    private fun renderCatalog(p: SharedPreferences) {
        Catalog.ensureLoaded(this)
        val d = resources.displayMetrics.density
        val showAll = Prefs.master(p) && Prefs.symsOn(p)
        val current = Catalog.stickers
        val keys = current.map { it.key }.toSet()
        for (k in pics.keys.toList()) if (k !in keys) { remove(pics[k]); pics.remove(k) }
        for (st in current) {
            val want = showAll && Prefs.symOn(p, st.key)
            val existing = pics[st.key]
            if (!want) {
                if (existing != null) { remove(existing); pics.remove(st.key) }
                continue
            }
            val full = Catalog.bitmap(this, st.imageUrl) ?: continue
            val v = existing ?: ImageStickerView(this).also { pics[st.key] = it }
            v.full = full
            v.low = Catalog.bitmap(this, st.imageLow)
            v.mid = Catalog.bitmap(this, st.imageMid)
            v.motion = Prefs.motion(p, st.key, st.animation)
            v.frame = Prefs.frame(p, st.key)
            v.heightPx = (Prefs.symSizeD(p, st.key, st.defaultSize) * d).toInt()
            v.level = level
            v.animated = v.motion != "none"
            v.holo = Prefs.holo(p, st.key)
            place(v, Prefs.symX(p, st.key), Prefs.symY(p, st.key), existing == null)
        }
    }

    private fun renderPhoto(p: SharedPreferences) {
        val want = Prefs.master(p) && Prefs.symsOn(p) && Prefs.symOn(p, Prefs.PHOTO)
        if (!want) {
            remove(photoView); photoView = null
            return
        }
        val ver = p.getLong(Prefs.KEY_PHOTO_VER, 0L)
        val existing = photoView
        val v = existing ?: ImageStickerView(this).also { photoView = it }
        if (existing == null || ver != photoVer) {
            v.full = PhotoSticker.load(this)
            photoVer = ver
        }
        if (v.full == null) { remove(photoView); photoView = null; return }
        val d = resources.displayMetrics.density
        v.motion = Prefs.photoMotion(p)
        v.heightPx = (Prefs.symSizeD(p, Prefs.PHOTO, 28) * d).toInt()
        v.animated = v.motion != "none"
        v.holo = Prefs.holo(p, Prefs.PHOTO)
        place(v, Prefs.symX(p, Prefs.PHOTO), Prefs.symY(p, Prefs.PHOTO), existing == null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        running = false
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        running = false
        instance = null
        prefs?.unregisterOnSharedPreferenceChangeListener(listener)
        try {
            unregisterReceiver(batteryReceiver)
        } catch (e: Exception) {
        }
        remove(flagBox)
        remove(fisher)
        for (v in syms.values) remove(v)
        syms.clear()
        for (v in pics.values) remove(v)
        pics.clear()
        remove(photoView)
        photoView = null
        flagBox = null
        fisher = null
        super.onDestroy()
    }
}
