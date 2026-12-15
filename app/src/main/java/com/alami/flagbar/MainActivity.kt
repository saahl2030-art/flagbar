package com.alami.flagbar

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Statoo main screen: Home, Flags and Symbols sections (one activity, views swapped in place).
 * Palette: soft snow white.
 */
class MainActivity : Activity() {

    // ---------- palette ----------
    private val bg = Color.parseColor("#F7F8FB")
    private val card = Color.WHITE
    private val line = Color.parseColor("#E9ECF2")
    private val ink = Color.parseColor("#1F2430")
    private val sub = Color.parseColor("#6B7180")
    private val label = Color.parseColor("#3A3F4D")
    private val chip = Color.parseColor("#EEF1F6")
    private val coral = Color.parseColor("#FF5A5F")
    private val coralText = Color.parseColor("#E8505B")
    private val mint = Color.parseColor("#2BB673")
    private val mintBg = Color.parseColor("#E8F7EF")
    private val mintText = Color.parseColor("#1E7A4F")
    private val gold = Color.parseColor("#FFD23F")
    private val goldBg = Color.parseColor("#FFF6DB")
    private val warnBg = Color.parseColor("#FFF1E6")
    private val warnText = Color.parseColor("#B4531F")
    private val off = Color.parseColor("#DDE1E9")
    private val dark = Color.parseColor("#0A0B16")

    private lateinit var prefs: SharedPreferences
    private lateinit var scroll: ScrollView

    private var screen = 0            // 0 home, 1 flags, 2 symbols
    private var target = 1            // 1 = choosing first flag, 2 = second flag
    private var region = "all"
    private var query = ""
    private var symbolTab = "fisher"  // fisher | fans | symbol id
    private var symbolCat = "all"
    private var lastPhotoUri: Uri? = null
    private val PICK_PHOTO = 77

    private var level = 80
    private var charging = false

    private val flagCells = mutableMapOf<String, LinearLayout>()
    private val regionChips = mutableMapOf<String, Button>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs.get(this)
        window.statusBarColor = bg
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
        }
        setContentView(scroll)
        showHome()
    }

    override fun onResume() {
        super.onResume()
        readBattery()
        Catalog.ensureLoaded(this)
        refresh()
        Catalog.refresh(this) { ok ->
            if (ok) {
                prefs.edit().putLong(Prefs.KEY_CATALOG_VER, System.currentTimeMillis()).apply()
                if (screen == 2) refresh()
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != PICK_PHOTO || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        Toast.makeText(this, "جاري تجهيز صورتك…", Toast.LENGTH_SHORT).show()
        val shape = Prefs.photoShape(prefs)
        Thread {
            val ok = try { PhotoSticker.make(this, uri, shape) } catch (e: Exception) { false }
            runOnUiThread {
                if (ok) {
                    lastPhotoUri = uri
                    prefs.edit().putLong(Prefs.KEY_PHOTO_VER, System.currentTimeMillis()).apply()
                    setSymbolOn(Prefs.PHOTO, true)
                    Toast.makeText(this, "صارت صورتك ملصق ✓", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "ما قدرنا نقرأ الصورة، جرّب صورة ثانية", Toast.LENGTH_SHORT).show()
                }
                refresh()
            }
        }.start()
    }

    private fun pickPhoto() {
        val i = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(Intent.createChooser(i, "اختر صورة"), PICK_PHOTO)
        } catch (e: Exception) {
            Toast.makeText(this, "ما لقينا تطبيق للصور", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (screen != 0) showHome() else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    /** Rebuild the current screen, keeping the scroll position. */
    private fun refresh() {
        val y = scroll.scrollY
        when (screen) {
            1 -> showFlags()
            2 -> showSymbols()
            else -> showHome()
        }
        scroll.post { scroll.scrollTo(0, y) }
    }

    private fun setScreen(content: View) {
        scroll.removeAllViews()
        scroll.addView(content)
    }

    // =====================================================================
    // HOME
    // =====================================================================
    private fun showHome() {
        screen = 0
        val root = page()

        // header
        val header = row().apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher)
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
        })
        val titles = column().apply { setPadding(dp(12), 0, dp(12), 0) }
        titles.addView(text("Statoo", 26f, ink, bold = true))
        titles.addView(text("علّقها على شريطك", 13f, sub))
        header.addView(titles, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val on = Prefs.master(prefs)
        header.addView(pill(if (on) "● ظاهرة" else "○ مخفية", if (on) mintBg else chip, if (on) mintText else sub) {
            prefs.edit().putBoolean(Prefs.KEY_MASTER, !Prefs.master(prefs)).apply()
            refresh()
        })
        root.addView(header)

        // live preview
        val preview = cardBox()
        val pvHead = row().apply { gravity = Gravity.CENTER_VERTICAL }
        pvHead.addView(text("شريطك الآن", 15f, ink, bold = true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        pvHead.addView(text("معاينة مباشرة", 12f, sub))
        preview.addView(pvHead)
        preview.addView(statusStrip(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)).apply { topMargin = dp(12) })
        root.addView(preview, blockLp())

        // service status
        val enabled = isServiceEnabled()
        val stalled = enabled && !FlagOverlayService.running
        val status = row().apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(if (enabled) mintBg else warnBg, 14)
        }
        status.addView(View(this).apply { background = rounded(if (enabled) mint else warnText, 5) }, LinearLayout.LayoutParams(dp(10), dp(10)))
        val ok = enabled && !stalled
        status.background = rounded(if (ok) mintBg else warnBg, 14)
        status.addView(text(when {
            stalled -> "الخدمة متوقفة · أطفئها وشغّلها مرة ثانية"
            enabled -> "الخدمة مفعّلة"
            else -> "الخدمة غير مفعّلة"
        }, 14f, if (ok) mintText else warnText, bold = true).apply {
            setPadding(dp(10), 0, dp(10), 0)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        status.addView(link(if (enabled) (if (stalled) "إعادة التشغيل" else "الإعدادات") else "تفعيل الآن") {
            if (enabled) safeStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) else showDisclosure()
        })
        root.addView(status, blockLp())
        if (enabled && !stalled) {
            val stop = cardBox()
            stop.addView(text("تبي تفتح تطبيق البنك؟", 15f, ink, bold = true))
            stop.addView(text("بعض تطبيقات البنوك ما تشتغل والخدمة مفعّلة. أوقفها هنا بضغطة، وبعد ما تخلص رجّعها من «تفعيل الآن».", 12f, sub).apply { setPadding(0, dp(4), 0, dp(10)) })
            stop.addView(TextView(this).apply {
                text = "إيقاف الخدمة الآن"
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = rounded(coral, 14)
                setOnClickListener {
                    if (FlagOverlayService.stopNow()) {
                        android.widget.Toast.makeText(this@MainActivity, "تم إيقاف الخدمة · تقدر تفتح البنك الحين", android.widget.Toast.LENGTH_LONG).show()
                        postDelayed({ refresh() }, 700)
                    } else safeStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            root.addView(stop, blockLp())
        }

        // sections
        root.addView(sectionTitle("الأقسام"))

        val fan = Flags.fanById(Prefs.fan(prefs))
        val flagTile = tile(Color.parseColor("#FFECEC"))
        flagTile.addView(text(Flags.emoji(Prefs.code(prefs)), 26f, ink).apply { gravity = Gravity.CENTER })
        val chosenFlags = flagName(Prefs.code(prefs)) + (if (Prefs.code2(prefs).isNotEmpty()) " + " + flagName(Prefs.code2(prefs)) else "")
        root.addView(sectionCard(flagTile, "الأعلام", "${Flags.all.size} علم · الخليج والعرب والعالم",
            if (Prefs.enabled(prefs) && fan == null) "المختار: $chosenFlags" else "العلم مخفي",
            Prefs.enabled(prefs), { prefs.edit().putBoolean(Prefs.KEY_ENABLED, it).apply(); refresh() }) { showFlags() }, blockLp())

        val symTile = tile(Color.parseColor("#E6F6EF"))
        symTile.addView(FisherView(this).apply {
            heightPx = dp(40); sitMode = true; previewBattery = true; animated = false; this.level = this@MainActivity.level
        })
        val active = mutableListOf<String>()
        if (Prefs.fishOn(prefs)) active.add("الصياد")
        if (fan != null && Prefs.enabled(prefs)) active.add(fan.nameAr)
        for (sym in Symbols.all) if (Prefs.symOn(prefs, sym.id)) active.add(sym.nameAr)
        for (st in Catalog.stickers) if (Prefs.symOn(prefs, st.key)) active.add(st.nameAr)
        if (Prefs.symOn(prefs, Prefs.PHOTO) && PhotoSticker.file(this).exists()) active.add("صورتك")
        root.addView(sectionCard(symTile, "الرموز والأشكال", "${Symbols.all.size + Catalog.stickers.size + 3} رمز · صورتك، مميزة، مناسبات، حيوانات",
            if (!Prefs.symsOn(prefs)) "الرموز مخفية" else if (active.isEmpty()) "لا شيء ظاهر" else "ظاهر الآن: " + active.take(3).joinToString("، ") + (if (active.size > 3) " +${active.size - 3}" else ""),
            Prefs.symsOn(prefs), { prefs.edit().putBoolean(Prefs.KEY_SYMS_ON, it).apply(); refresh() }) { showSymbols() }, blockLp())

        // help
        val help = cardBox()
        help.addView(text("أضف زر Statoo في الإعدادات السريعة (اسحب الإشعارات ← تعديل ✏️) لتظهر الملصقات وتخفيها بضغطة.", 13f, sub))
        help.addView(ghostButton("مساعدة التفعيل") { showHelp() }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
        root.addView(help, blockLp())

        setScreen(root)
    }

    private fun statusStrip(): View {
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), 0, dp(16), 0)
            background = rounded(dark, 14)
        }
        strip.addView(text(SimpleDateFormat("H:mm", Locale.US).format(Date()), 16f, Color.WHITE, bold = true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val master = Prefs.master(prefs)
        if (!master) {
            strip.addView(text("الملصقات مخفية", 12f, Color.parseColor("#9AA0AE")))
            return strip
        }
        val fan = Flags.fanById(Prefs.fan(prefs))
        if (Prefs.enabled(prefs)) {
            if (fan != null) {
                strip.addView(BadgeView(this).apply { colors = fan.colors; heightPx = dp(16) })
            } else {
                val c2 = Prefs.code2(prefs)
                strip.addView(text(Flags.emoji(Prefs.code(prefs)) + (if (c2.isNotEmpty()) " " + Flags.emoji(c2) else ""), 16f, Color.WHITE))
            }
        }
        if (Prefs.symsOn(prefs)) {
            for (sym in Symbols.all.filter { Prefs.symOn(prefs, it.id) }.take(3)) {
                strip.addView(SymbolView(this).apply {
                    this.sym = sym; heightPx = dp(30); label = Prefs.symText(prefs)
                    animated = Prefs.symAnim(prefs, sym.id); this.level = this@MainActivity.level; this.charging = this@MainActivity.charging
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(6) })
            }
        }
        if (Prefs.symsOn(prefs) && Prefs.fishOn(prefs)) {
            strip.addView(FisherView(this).apply {
                heightPx = dp(42); sitMode = Prefs.fishSit(prefs); previewBattery = true
                animated = Prefs.fishAnim(prefs); this.level = this@MainActivity.level; this.charging = this@MainActivity.charging
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(8) })
        }
        return strip
    }

    private fun sectionCard(tile: View, title: String, subtitle: String, state: String, shown: Boolean? = null, onToggle: ((Boolean) -> Unit)? = null, onClick: () -> Unit): View {
        val c = row().apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = cardBg(20)
            isClickable = true
            setOnClickListener { onClick() }
        }
        c.addView(tile, LinearLayout.LayoutParams(dp(56), dp(56)))
        val col = column().apply { setPadding(dp(14), 0, dp(8), 0) }
        col.addView(text(title, 17f, ink, bold = true))
        col.addView(text(subtitle, 13f, sub))
        col.addView(text(state, 13f, coralText, bold = true))
        c.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (shown != null && onToggle != null) {
            c.addView(Switch(this).apply {
                isChecked = shown
                tint(this)
                contentDescription = "إظهار $title"
                setOnCheckedChangeListener { _, v -> onToggle(v) }
            })
        }
        c.addView(text("‹", 24f, sub).apply { setPaddingRelative(dp(8), 0, 0, 0) })
        return c
    }

    // =====================================================================
    // FLAGS
    // =====================================================================
    private fun showFlags() {
        screen = 1
        val root = page()
        root.addView(screenHeader("الأعلام", "اختر علماً أو علمين وتحكّم بمكانهما"))
        root.addView(visibilityCard("إظهار العلم في الشريط", Prefs.enabled(prefs)) {
            prefs.edit().putBoolean(Prefs.KEY_ENABLED, it).apply(); refresh()
        }, blockLp())

        // search
        val search = EditText(this).apply {
            hint = "ابحث عن دولة…"
            setText(query)
            textSize = 14f
            setTextColor(ink)
            setHintTextColor(sub)
            isSingleLine = true
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = cardBg(14)
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(e: Editable?) { query = e?.toString() ?: ""; applyFlagFilter() }
                override fun beforeTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
                override fun onTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
            })
        }
        root.addView(search, blockLp())

        // region chips
        val chips = row()
        regionChips.clear()
        for ((id, name) in listOf("all" to "الكل", "gulf" to "الخليج", "arab" to "العرب", "world" to "العالم")) {
            val b = Button(this).apply {
                text = name
                textSize = 13f
                isAllCaps = false
                minWidth = 0; minimumWidth = 0
                setPadding(dp(16), 0, dp(16), 0)
                setOnClickListener { region = id; applyFlagFilter() }
            }
            regionChips[id] = b
            chips.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply { setMargins(0, 0, dp(8), 0) })
        }
        root.addView(chips, blockLp())

        // grid
        flagCells.clear()
        val grid = grid(4)
        for (f in Flags.all) {
            val cell = cellBox { selectFlag(f.code) }
            cell.addView(text(Flags.emoji(f.code), 28f, ink).apply { gravity = Gravity.CENTER })
            cell.addView(text(f.nameAr, 11f, label).apply { gravity = Gravity.CENTER; maxLines = 1 })
            grid.addView(cell, gridLp())
            flagCells[f.code] = cell
        }
        root.addView(grid, blockLp())

        val legend = row().apply { gravity = Gravity.CENTER_VERTICAL }
        legend.addView(dot(mint)); legend.addView(text("العلم الأول", 12f, sub).apply { setPaddingRelative(dp(6), 0, dp(18), 0) })
        legend.addView(dot(gold)); legend.addView(text("العلم الثاني", 12f, sub).apply { setPaddingRelative(dp(6), 0, 0, 0) })
        root.addView(legend, blockLp())

        // settings
        val s = cardBox()
        val head = row().apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(text("إعدادات العلم", 15f, ink, bold = true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        s.addView(head)

        val seg = row().apply {
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = rounded(chip, 12)
        }
        val c2 = Prefs.code2(prefs)
        seg.addView(segButton(Flags.emoji(Prefs.code(prefs)) + " العلم الأول", target == 1) { target = 1; refresh() }, weightLp())
        seg.addView(segButton((if (c2.isNotEmpty()) Flags.emoji(c2) + " " else "+ ") + "العلم الثاني", target == 2) { target = 2; refresh() }, weightLp())
        s.addView(seg, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
        if (c2.isNotEmpty()) {
            s.addView(link("إزالة العلم الثاني") {
                prefs.edit().putString(Prefs.KEY_CODE2, "").apply(); target = 1; refresh()
            }.apply { setPadding(0, dp(8), 0, 0) })
        }

        val screenWidthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
        s.addView(slider("الحجم", 10, 40, Prefs.size(prefs)) { prefs.edit().putInt(Prefs.KEY_SIZE, it).apply() })
        s.addView(slider("يمين / يسار", 0, screenWidthDp, Prefs.x(prefs)) { prefs.edit().putInt(Prefs.KEY_X, it).apply() })
        s.addView(slider("أعلى / أسفل", 0, 60, Prefs.y(prefs)) { prefs.edit().putInt(Prefs.KEY_Y, it).apply() })
        s.addView(slider("الشفافية", 20, 100, Prefs.alpha(prefs)) { prefs.edit().putInt(Prefs.KEY_ALPHA, it).apply() })
        s.addView(switchRow("نسبة البطارية بجانب العلم", Prefs.pct(prefs)) { prefs.edit().putBoolean(Prefs.KEY_PCT, it).apply() })
        root.addView(s, blockLp())

        setScreen(root)
        applyFlagFilter()
    }

    private fun applyFlagFilter() {
        val q = query.trim()
        for (f in Flags.all) {
            val okRegion = region == "all" || f.region == region
            val okQuery = q.isEmpty() || f.nameAr.contains(q) || f.code.contains(q, ignoreCase = true)
            flagCells[f.code]?.visibility = if (okRegion && okQuery) View.VISIBLE else View.GONE
        }
        for ((id, b) in regionChips) {
            val sel = id == region
            b.background = rounded(if (sel) coral else chip, 19)
            b.setTextColor(if (sel) Color.WHITE else sub)
        }
        highlightFlags()
    }

    private fun highlightFlags() {
        val fan = Prefs.fan(prefs)
        val c1 = if (fan.isEmpty()) Prefs.code(prefs) else ""
        val c2 = if (fan.isEmpty()) Prefs.code2(prefs) else ""
        for ((c, cell) in flagCells) {
            cell.background = when (c) {
                c1 -> stroked(mintBg, mint)
                c2 -> stroked(goldBg, gold)
                else -> cardBg(16)
            }
        }
    }

    private fun selectFlag(code: String) {
        val e = prefs.edit().putString(Prefs.KEY_FAN, "")
        if (target == 2) e.putString(Prefs.KEY_CODE2, code) else e.putString(Prefs.KEY_CODE, code)
        e.apply()
        refresh()
    }

    private fun flagName(code: String) = Flags.all.firstOrNull { it.code == code }?.nameAr ?: code

    // =====================================================================
    // SYMBOLS
    // =====================================================================
    private fun showSymbols() {
        screen = 2
        val root = page()
        root.addView(screenHeader("الرموز والأشكال", "اختر رمزاً أو أكثر واضبط كل واحد"))
        root.addView(visibilityCard("إظهار الرموز في الشريط", Prefs.symsOn(prefs)) {
            prefs.edit().putBoolean(Prefs.KEY_SYMS_ON, it).apply(); refresh()
        }, blockLp())
        root.addView(shownCard(), blockLp())

        // category chips
        val chipRow = row()
        for ((id, name) in Symbols.categories) {
            val sel = id == symbolCat
            chipRow.addView(Button(this).apply {
                text = name
                textSize = 13f
                isAllCaps = false
                minWidth = 0; minimumWidth = 0
                setPadding(dp(14), 0, dp(14), 0)
                background = rounded(if (sel) coral else chip, 19)
                setTextColor(if (sel) Color.WHITE else sub)
                setOnClickListener { symbolCat = id; refresh() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply { setMarginEnd(dp(8)) })
        }
        root.addView(android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            addView(chipRow)
        }, blockLp())

        val grid = grid(3)
        if (symbolCat == "all" || symbolCat == "special") {
            val ph = symbolCard(symbolTab == "photo") { symbolTab = "photo"; refresh() }
            val bmp = PhotoSticker.load(this)
            if (bmp != null) {
                ph.addView(ImageStickerView(this).apply { full = bmp; heightPx = dp(44); animated = false })
            } else {
                ph.addView(text("📷", 30f, ink).apply { gravity = Gravity.CENTER })
            }
            ph.addView(cardLabel("صورتك", Prefs.symOn(prefs, Prefs.PHOTO)))
            grid.addView(ph, gridLp())
        }
        if (symbolCat == "all" || symbolCat == "battery") {
            val fish = symbolCard(symbolTab == "fisher") { symbolTab = "fisher"; refresh() }
            fish.addView(FisherView(this).apply { heightPx = dp(44); sitMode = true; previewBattery = true; animated = false; this.level = this@MainActivity.level })
            fish.addView(cardLabel("الصياد", Prefs.fishOn(prefs)))
            grid.addView(fish, gridLp())
        }
        if (symbolCat == "all" || symbolCat == "seasons") {
            val fans = symbolCard(symbolTab == "fans") { symbolTab = "fans"; refresh() }
            fans.addView(BadgeView(this).apply { colors = Flags.fans[1].colors; heightPx = dp(30) })
            fans.addView(cardLabel("المشجعين", Prefs.fan(prefs).isNotEmpty()).apply { setPadding(0, dp(8), 0, 0) })
            grid.addView(fans, gridLp())
        }
        for (sym in Symbols.all) {
            if (symbolCat != "all" && sym.category != symbolCat) continue
            val card = symbolCard(symbolTab == sym.id) { symbolTab = sym.id; refresh() }
            card.addView(SymbolView(this).apply {
                this.sym = sym; heightPx = dp(44); animated = false; demo = true
                this.level = this@MainActivity.level; label = Prefs.symText(prefs)
                if (sym.widthRatio > 1.2f || sym.id == "text") heightPx = dp(30)
                if (sym.id == "falcon") { heightPx = dp(40); fitWidthPx = dp(70) }
            })
            card.addView(cardLabel(sym.nameAr, Prefs.symOn(prefs, sym.id)))
            grid.addView(card, gridLp())
        }
        for (st in Catalog.stickers) {
            if (symbolCat != "all" && st.category != symbolCat) continue
            val bmp = Catalog.bitmap(this, st.imageUrl) ?: continue
            val card = symbolCard(symbolTab == st.key) { symbolTab = st.key; refresh() }
            card.addView(ImageStickerView(this).apply { full = bmp; heightPx = dp(44); animated = false })
            card.addView(cardLabel(st.nameAr, Prefs.symOn(prefs, st.key)))
            grid.addView(card, gridLp())
        }
        root.addView(grid, blockLp())

        val settings = when {
            symbolTab == "fisher" -> fisherSettings()
            symbolTab == "fans" -> fanSettings()
            symbolTab == "photo" -> photoSettings()
            symbolTab.startsWith("c_") -> Catalog.stickers.firstOrNull { it.key == symbolTab }?.let { catalogSettings(it) } ?: fisherSettings()
            else -> Symbols.byId(symbolTab)?.let { symbolSettings(it) } ?: fisherSettings()
        }
        root.addView(settings, blockLp())
        setScreen(root)
    }

    // ---------- which symbols are on the bar ----------
    private data class Shown(val key: String, val name: String, val makePreview: () -> View)

    private fun shownNow(): List<Shown> {
        val out = mutableListOf<Shown>()
        if (Prefs.symOn(prefs, Prefs.PHOTO) && PhotoSticker.file(this).exists()) {
            val b = PhotoSticker.load(this)
            out.add(Shown(Prefs.PHOTO, "صورتك") { ImageStickerView(this).apply { full = b; heightPx = dp(32); animated = false } })
        }
        if (Prefs.fishOn(prefs)) out.add(Shown("fisher", "الصياد") {
            FisherView(this).apply { heightPx = dp(32); sitMode = true; previewBattery = true; animated = false; this.level = this@MainActivity.level }
        })
        Flags.fanById(Prefs.fan(prefs))?.let { f ->
            out.add(Shown("fans", f.nameAr) { BadgeView(this).apply { colors = f.colors; heightPx = dp(22) } })
        }
        for (sym in Symbols.all) if (Prefs.symOn(prefs, sym.id)) out.add(Shown(sym.id, sym.nameAr) {
            SymbolView(this).apply {
                this.sym = sym; heightPx = dp(32); animated = false; demo = true; label = Prefs.symText(prefs)
                if (sym.id == "falcon") fitWidthPx = dp(48)
            }
        })
        for (st in Catalog.stickers) if (Prefs.symOn(prefs, st.key)) {
            val b = Catalog.bitmap(this, st.imageUrl)
            out.add(Shown(st.key, st.nameAr) { ImageStickerView(this).apply { full = b; frame = Prefs.frame(prefs, st.key); heightPx = dp(32); animated = false } })
        }
        return out
    }

    /** Turn one symbol on/off. In single mode, turning one on hides all the others. */
    private fun setSymbolOn(key: String, on: Boolean) {
        val e = prefs.edit()
        if (on && Prefs.single(prefs)) {
            e.putBoolean(Prefs.KEY_FISH_ON, false)
            e.putString(Prefs.KEY_FAN, "")
            e.putBoolean(Prefs.kOn(Prefs.PHOTO), false)
            for (sym in Symbols.all) e.putBoolean(Prefs.kOn(sym.id), false)
            for (st in Catalog.stickers) e.putBoolean(Prefs.kOn(st.key), false)
        }
        when (key) {
            "fisher" -> e.putBoolean(Prefs.KEY_FISH_ON, on)
            "fans" -> if (!on) e.putString(Prefs.KEY_FAN, "")
            else -> e.putBoolean(Prefs.kOn(key), on)
        }
        if (on) e.putBoolean(Prefs.KEY_SYMS_ON, true)
        e.apply()
    }

    private fun shownCard(): View {
        val c = cardBox()
        val list = shownNow()
        val head = row().apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(text("الظاهر الآن في الشريط (${list.size})", 15f, ink, bold = true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (list.size > 1) head.addView(link("إخفاء الكل") {
            val e = prefs.edit()
            e.putBoolean(Prefs.KEY_FISH_ON, false).putString(Prefs.KEY_FAN, "").putBoolean(Prefs.kOn(Prefs.PHOTO), false)
            for (sym in Symbols.all) e.putBoolean(Prefs.kOn(sym.id), false)
            for (st in Catalog.stickers) e.putBoolean(Prefs.kOn(st.key), false)
            e.apply(); refresh()
        })
        c.addView(head)
        if (list.isEmpty()) {
            c.addView(text("ما فيه رموز ظاهرة. اختر رمز من تحت وفعّله.", 13f, sub).apply { setPadding(0, dp(8), 0, 0) })
        } else {
            c.addView(text("اضغط ✕ لإخفاء أي رمز من الشريط.", 12f, sub).apply { setPadding(0, dp(4), 0, dp(8)) })
            val strip = row()
            for (item in list) {
                val chipV = row().apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(8), dp(6), dp(6), dp(6))
                    background = rounded(chip, 14)
                }
                val pv = LinearLayout(this).apply {
                    gravity = Gravity.CENTER
                    background = rounded(dark, 10)
                    setPadding(dp(4), dp(2), dp(4), dp(2))
                }
                pv.addView(item.makePreview())
                chipV.addView(pv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)))
                chipV.addView(text(item.name, 13f, ink, bold = true).apply { setPaddingRelative(dp(8), 0, dp(4), 0); maxLines = 1 })
                chipV.addView(Button(this).apply {
                    text = "✕"
                    textSize = 14f
                    setTextColor(coralText)
                    minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
                    background = rounded(Color.WHITE, 12)
                    contentDescription = "إخفاء ${item.name}"
                    setOnClickListener { setSymbolOn(item.key, false); refresh() }
                }, LinearLayout.LayoutParams(dp(36), dp(36)))
                chipV.isClickable = true
                chipV.setOnClickListener { symbolTab = item.key; refresh() }
                strip.addView(chipV, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMarginEnd(dp(8)) })
            }
            c.addView(android.widget.HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                addView(strip)
            })
        }
        c.addView(switchRow("رمز واحد فقط في الشريط", Prefs.single(prefs)) {
            prefs.edit().putBoolean(Prefs.KEY_SINGLE, it).apply()
        })
        c.addView(text("لما يكون مفعّل: أي رمز تظهره يخفي اللي قبله تلقائياً.", 12f, sub))
        return c
    }

    private fun cardLabel(name: String, on: Boolean) = TextView(this).apply {
        text = if (on) "● $name" else name
        textSize = 12f
        setTextColor(if (on) mintText else ink)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        maxLines = 1
        setPadding(0, dp(4), 0, 0)
    }

    private fun symbolSettings(sym: Sym): View {
        val s = cardBox()
        s.addView(text("إعدادات ${sym.nameAr}", 15f, ink, bold = true))
        s.addView(visibilityCard("إظهار ${sym.nameAr} في الشريط", Prefs.symOn(prefs, sym.id)) {
            setSymbolOn(sym.id, it); refresh()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })

        val pv = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
            background = rounded(dark, 14)
        }
        val preview = SymbolView(this).apply {
            this.sym = sym; heightPx = dp(64); label = Prefs.symText(prefs); demo = true
            if (sym.id == "falcon") fitWidthPx = dp(280)
            animated = Prefs.symAnim(prefs, sym.id); this.level = this@MainActivity.level; this.charging = this@MainActivity.charging
        }
        pv.addView(preview)
        s.addView(pv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
        val hintText = when {
            sym.id == "owl_cam" -> "حرّك البومة لين تصير العين الذهبية حول كاميرا الجوال الأمامية، فتصير الكاميرا بؤبؤ عينها."
            sym.id == "falcon" -> "الصقر يطير من طرف الشريط للطرف الثاني كل بضع ثواني. اضبط ارتفاعه وحجمه."
            sym.id == "party100" -> "يظهر الاحتفال تلقائياً لما يوصل شحن جوالك 100%، ويختفي بعدها."
            sym.category == "battery" -> "يتغيّر شكله حسب شحن بطاريتك، ووقت الشحن."
            else -> "حرّكه بالأزرار للمكان اللي يعجبك في الشريط."
        }
        s.addView(text(hintText, 12f, sub).apply { setPadding(0, dp(8), 0, 0) })

        if (sym.id == "text") {
            s.addView(EditText(this).apply {
                setText(Prefs.symText(prefs))
                hint = "اكتب كلمة أو اسم"
                textSize = 15f
                setTextColor(ink)
                setHintTextColor(sub)
                isSingleLine = true
                filters = arrayOf<android.text.InputFilter>(android.text.InputFilter.LengthFilter(16))
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = cardBg(12)
                addTextChangedListener(object : TextWatcher {
                    override fun afterTextChanged(e: Editable?) {
                        val v = e?.toString()?.ifBlank { "Statoo" } ?: "Statoo"
                        prefs.edit().putString(Prefs.KEY_SYM_TEXT, v).apply()
                        preview.label = v
                    }
                    override fun beforeTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
                    override fun onTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
                })
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
        }

        s.addView(switchRow("الحركة", Prefs.symAnim(prefs, sym.id)) {
            prefs.edit().putBoolean(Prefs.kAnim(sym.id), it).apply(); preview.animated = it
        })
        val screenWidthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
        s.addView(slider("الحجم", 14, 70, Prefs.symSize(prefs, sym.id)) { prefs.edit().putInt(Prefs.kSize(sym.id), it).apply() })
        if (sym.id != "falcon") {
            s.addView(slider("يمين / يسار", 0, screenWidthDp, Prefs.symX(prefs, sym.id)) { prefs.edit().putInt(Prefs.kX(sym.id), it).apply() })
        }
        s.addView(slider("أعلى / أسفل", 0, 60, Prefs.symY(prefs, sym.id)) { prefs.edit().putInt(Prefs.kY(sym.id), it).apply() })
        return s
    }

    /** Big button that turns a picture sticker into a hologram (and back). */
    private fun holoButton(key: String, preview: ImageStickerView): View {
        val b = TextView(this)
        fun paint() {
            val on = Prefs.holo(prefs, key)
            b.text = if (on) "✨ هولوجرام مفعّل · اضغط للإلغاء" else "✨ تحويل إلى هولوجرام"
            b.setTextColor(if (on) Color.WHITE else ink)
            b.background = rounded(if (on) Color.parseColor("#7B61FF") else chip, 14)
        }
        b.textSize = 15f
        b.setTypeface(b.typeface, android.graphics.Typeface.BOLD)
        b.gravity = Gravity.CENTER
        b.setPadding(dp(12), dp(12), dp(12), dp(12))
        paint()
        b.setOnClickListener {
            val on = !Prefs.holo(prefs, key)
            prefs.edit().putBoolean(Prefs.kHolo(key), on).apply()
            preview.holo = on
            paint()
        }
        b.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        return b
    }

    private fun catalogSettings(st: CatSticker): View {
        val s = cardBox()
        s.addView(text("إعدادات ${st.nameAr}", 15f, ink, bold = true))
        s.addView(visibilityCard("إظهار ${st.nameAr} في الشريط", Prefs.symOn(prefs, st.key)) {
            setSymbolOn(st.key, it); refresh()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
        val pv = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
            background = rounded(dark, 14)
        }
        val preview = ImageStickerView(this).apply {
            full = Catalog.bitmap(this@MainActivity, st.imageUrl)
            low = Catalog.bitmap(this@MainActivity, st.imageLow)
            mid = Catalog.bitmap(this@MainActivity, st.imageMid)
            motion = Prefs.motion(prefs, st.key, st.animation); heightPx = dp(72); this.level = this@MainActivity.level
            frame = Prefs.frame(prefs, st.key)
            animated = motion != "none"
            holo = Prefs.holo(prefs, st.key)
        }
        pv.addView(preview)
        s.addView(pv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
        s.addView(holoButton(st.key, preview))
        if (st.imageLow != null || st.imageMid != null) {
            s.addView(text("يتغيّر شكله حسب شحن بطاريتك.", 12f, sub).apply { setPadding(0, dp(8), 0, 0) })
        }
        // motion: same choices as the personal photo, plus bounce and walk
        s.addView(text("الحركة", 14f, label).apply { setPadding(0, dp(12), 0, dp(6)) })
        val cur = Prefs.motion(prefs, st.key, st.animation)
        val motions = listOf("none" to "ثابتة", "bob" to "تطفو", "pulse" to "تنبض", "swing" to "تتأرجح", "bounce" to "تقفز", "walk" to "تمشي")
        for (part in motions.chunked(3)) {
            val r = row()
            for ((id, name) in part) r.addView(segButton(name, cur == id) {
                prefs.edit().putString(Prefs.kMotion(st.key), id).apply(); refresh()
            }, weightLp())
            s.addView(r)
        }
        // frame: keeps the whole logo inside a white shape
        s.addView(text("الإطار", 14f, label).apply { setPadding(0, dp(12), 0, dp(6)) })
        val fr = row()
        for ((id, name) in listOf("none" to "بدون", "circle" to "دائرة", "rounded" to "مربع ناعم")) {
            fr.addView(segButton(name, Prefs.frame(prefs, st.key) == id) {
                prefs.edit().putString(Prefs.kFrame(st.key), id).apply(); refresh()
            }, weightLp())
        }
        s.addView(fr)
        val screenWidthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
        s.addView(slider("الحجم", 14, 70, Prefs.symSizeD(prefs, st.key, st.defaultSize)) { prefs.edit().putInt(Prefs.kSize(st.key), it).apply() })
        s.addView(slider("يمين / يسار", 0, screenWidthDp, Prefs.symX(prefs, st.key)) { prefs.edit().putInt(Prefs.kX(st.key), it).apply() })
        s.addView(slider("أعلى / أسفل", 0, 60, Prefs.symY(prefs, st.key)) { prefs.edit().putInt(Prefs.kY(st.key), it).apply() })
        return s
    }

    private fun photoSettings(): View {
        val s = cardBox()
        s.addView(text("صورتك كملصق", 15f, ink, bold = true))
        s.addView(text("اختر أي صورة من جوالك، ونحوّلها لملصق بإطار أبيض. الصورة تبقى على جوالك فقط.", 12f, sub).apply { setPadding(0, dp(4), 0, 0) })
        val bmp = PhotoSticker.load(this)
        if (bmp != null) {
            s.addView(visibilityCard("إظهار صورتك في الشريط", Prefs.symOn(prefs, Prefs.PHOTO)) {
                setSymbolOn(Prefs.PHOTO, it); refresh()
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
            val pv = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(12), 0, dp(12))
                background = rounded(dark, 14)
            }
            val photoPreview = ImageStickerView(this).apply {
                full = bmp; heightPx = dp(80); motion = Prefs.photoMotion(prefs); animated = motion != "none"
                holo = Prefs.holo(prefs, Prefs.PHOTO)
            }
            pv.addView(photoPreview)
            s.addView(pv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
            s.addView(holoButton(Prefs.PHOTO, photoPreview))
        }

        s.addView(text("الشكل", 14f, label).apply { setPadding(0, dp(12), 0, dp(6)) })
        val shapes = row()
        for ((id, name) in listOf("circle" to "دائرة", "heart" to "قلب", "rounded" to "مربع ناعم")) {
            val sel = Prefs.photoShape(prefs) == id
            shapes.addView(segButton(name, sel) {
                prefs.edit().putString(Prefs.KEY_PHOTO_SHAPE, id).apply()
                val u = lastPhotoUri
                if (u != null) {
                    Thread {
                        val ok = try { PhotoSticker.make(this, u, id) } catch (e: Exception) { false }
                        runOnUiThread {
                            if (ok) prefs.edit().putLong(Prefs.KEY_PHOTO_VER, System.currentTimeMillis()).apply()
                            refresh()
                        }
                    }.start()
                } else refresh()
            }, weightLp())
        }
        s.addView(shapes)
        if (bmp != null && lastPhotoUri == null) {
            s.addView(text("لتغيير شكل صورة قديمة، اختر الصورة مرة ثانية بعد ما تحدد الشكل.", 12f, sub).apply { setPadding(0, dp(6), 0, 0) })
        }

        s.addView(ghostButton(if (bmp == null) "📷 اختر صورة" else "📷 تغيير الصورة") { pickPhoto() },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })

        if (bmp != null) {
            s.addView(text("الحركة", 14f, label).apply { setPadding(0, dp(12), 0, dp(6)) })
            val motions = row()
            for ((id, name) in listOf("none" to "ثابتة", "bob" to "تطفو", "pulse" to "تنبض", "swing" to "تتأرجح")) {
                motions.addView(segButton(name, Prefs.photoMotion(prefs) == id) {
                    prefs.edit().putString(Prefs.KEY_PHOTO_MOTION, id).apply(); refresh()
                }, weightLp())
            }
            s.addView(motions)
            val screenWidthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
            s.addView(slider("الحجم", 14, 70, Prefs.symSizeD(prefs, Prefs.PHOTO, 28)) { prefs.edit().putInt(Prefs.kSize(Prefs.PHOTO), it).apply() })
            s.addView(slider("يمين / يسار", 0, screenWidthDp, Prefs.symX(prefs, Prefs.PHOTO)) { prefs.edit().putInt(Prefs.kX(Prefs.PHOTO), it).apply() })
            s.addView(slider("أعلى / أسفل", 0, 60, Prefs.symY(prefs, Prefs.PHOTO)) { prefs.edit().putInt(Prefs.kY(Prefs.PHOTO), it).apply() })
        }
        return s
    }

    private fun fisherSettings(): View {
        val s = cardBox()
        val head = row().apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(text("إعدادات الصياد", 15f, ink, bold = true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        s.addView(head)
        s.addView(visibilityCard("إظهار الصياد في الشريط", Prefs.fishOn(prefs)) {
            setSymbolOn("fisher", it); refresh()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })

        val pv = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(10))
            background = rounded(dark, 14)
        }
        val sit = Prefs.fishSit(prefs)
        pv.addView(FisherView(this).apply {
            heightPx = dp(if (sit) 76 else 60); sitMode = sit; previewBattery = true
            animated = Prefs.fishAnim(prefs); this.level = this@MainActivity.level; this.charging = this@MainActivity.charging
        })
        s.addView(pv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
        s.addView(text("حرّكه لين يجلس فوق أيقونة البطارية ويوصل الخيط لطرفها.", 12f, sub).apply { setPadding(0, dp(8), 0, 0) })

        s.addView(switchRow("يجلس فوق بطارية الجوال", sit) { prefs.edit().putBoolean(Prefs.KEY_FISH_SIT, it).apply(); refresh() })
        s.addView(switchRow("الحركة", Prefs.fishAnim(prefs)) { prefs.edit().putBoolean(Prefs.KEY_FISH_ANIM, it).apply(); refresh() })
        val screenWidthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
        s.addView(slider("الحجم", 14, 70, Prefs.fishSize(prefs)) { prefs.edit().putInt(Prefs.KEY_FISH_SIZE, it).apply() })
        s.addView(slider("يمين / يسار", 0, screenWidthDp, Prefs.fishX(prefs)) { prefs.edit().putInt(Prefs.KEY_FISH_X, it).apply() })
        s.addView(slider("أعلى / أسفل", 0, 60, Prefs.fishY(prefs)) { prefs.edit().putInt(Prefs.KEY_FISH_Y, it).apply() })
        return s
    }

    private fun fanSettings(): View {
        val s = cardBox()
        s.addView(text("تصاميم المشجعين", 15f, ink, bold = true))
        s.addView(visibilityCard("إظهار التصميم في الشريط", Prefs.enabled(prefs)) {
            prefs.edit().putBoolean(Prefs.KEY_ENABLED, it).apply(); refresh()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
        s.addView(text("ألوان الأندية بدون شعارات رسمية. يظهر التصميم مكان العلم، واضغط مرة ثانية للرجوع للعلم.", 12f, sub).apply { setPadding(0, dp(4), 0, dp(10)) })
        val current = Prefs.fan(prefs)
        val grid = grid(3)
        for (fan in Flags.fans) {
            val cell = cellBox {
                val turningOn = Prefs.fan(prefs) != fan.id
                if (turningOn) setSymbolOn("fans", true)
                prefs.edit().putString(Prefs.KEY_FAN, if (turningOn) fan.id else "").apply(); refresh()
            }
            cell.background = if (fan.id == current) stroked(mintBg, mint) else rounded(chip, 16)
            cell.addView(BadgeView(this).apply { colors = fan.colors; heightPx = dp(26) })
            cell.addView(text(fan.nameAr, 11f, label).apply { gravity = Gravity.CENTER; setPadding(0, dp(4), 0, 0) })
            grid.addView(cell, gridLp())
        }
        s.addView(grid)
        s.addView(ghostButton("الحجم والمكان من إعدادات العلم") { showFlags() },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
        return s
    }

    private fun symbolCard(selected: Boolean, onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        minimumHeight = dp(104)
        setPadding(dp(6), dp(10), dp(6), dp(10))
        background = if (selected) stroked(mintBg, mint) else cardBg(18)
        isClickable = true
        setOnClickListener { onClick() }
    }

    // =====================================================================
    // Service / help
    // =====================================================================
    private fun readBattery() {
        val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return
        val lvl = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (lvl >= 0 && sc > 0) level = lvl * 100 / sc
        val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
    }

    private fun isServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val cn = ComponentName(this, FlagOverlayService::class.java)
        val full = cn.flattenToString()
        val short = cn.flattenToShortString()
        return enabled.split(':').any { it.equals(full, true) || it.equals(short, true) }
    }

    private fun showDisclosure() {
        AlertDialog.Builder(this)
            .setTitle("لماذا نحتاج هذه الصلاحية؟")
            .setMessage(
                "يستخدم «Statoo» خدمة إمكانية الوصول فقط لرسم الملصقات التي تختارها فوق شريط الحالة.\n\n" +
                    "• لا يقرأ التطبيق محتوى شاشتك.\n" +
                    "• لا يجمع أو يرسل أي بيانات.\n\n" +
                    "في الصفحة التالية: انزل إلى «الخدمات المنزّلة» ← «Statoo» ← فعّله."
            )
            .setPositiveButton("موافق، افتح الإعدادات") { _, _ -> safeStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun showHelp() {
        AlertDialog.Builder(this)
            .setTitle("مساعدة التفعيل")
            .setMessage(
                "١. إذا كانت الخدمة مقفلة: افتح معلومات التطبيق ← اضغط «تم تقييد التطبيق» أو النقاط ⋮ ← «السماح بالإعدادات المقيدة».\n\n" +
                    "٢. بعدها: إمكانية الوصول ← الخدمات المنزّلة ← Statoo ← تفعيل.\n\n" +
                    "٣. إذا تختفي الملصقات بعد فترة: استثنِ التطبيق من توفير البطارية."
            )
            .setPositiveButton("معلومات التطبيق") { _, _ ->
                safeStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            }
            .setNeutralButton("توفير البطارية") { _, _ -> safeStart(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
            .setNegativeButton("إغلاق", null)
            .show()
    }

    private fun safeStart(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (e2: Exception) { }
        }
    }

    // =====================================================================
    // UI helpers
    // =====================================================================
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radiusDp: Int) = GradientDrawable().apply {
        cornerRadius = dp(radiusDp).toFloat()
        setColor(color)
    }

    private fun cardBg(radiusDp: Int) = GradientDrawable().apply {
        cornerRadius = dp(radiusDp).toFloat()
        setColor(card)
        setStroke(dp(1), line)
    }

    private fun stroked(fill: Int, stroke: Int) = GradientDrawable().apply {
        cornerRadius = dp(16).toFloat()
        setColor(fill)
        setStroke(dp(2), stroke)
    }

    private fun page() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        setPadding(dp(20), dp(24), dp(20), dp(32))
    }

    private fun row() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun blockLp() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(14) }

    private fun weightLp() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun sectionTitle(s: String) = text(s, 17f, ink, bold = true).apply { setPadding(0, dp(22), 0, 0) }

    private fun cardBox() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = cardBg(20)
    }

    private fun tile(color: Int) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        background = rounded(color, 16)
    }

    private fun dot(color: Int) = View(this).apply {
        background = rounded(color, 5)
        layoutParams = LinearLayout.LayoutParams(dp(10), dp(10))
    }

    private fun screenHeader(title: String, subtitle: String): View {
        val h = row().apply { gravity = Gravity.CENTER_VERTICAL }
        h.addView(Button(this).apply {
            text = "›"
            textSize = 22f
            setTextColor(ink)
            minWidth = 0; minimumWidth = 0
            background = cardBg(14)
            contentDescription = "رجوع"
            setOnClickListener { showHome() }
        }, LinearLayout.LayoutParams(dp(46), dp(46)))
        val col = column().apply { setPadding(dp(12), 0, 0, 0) }
        col.addView(text(title, 22f, ink, bold = true))
        col.addView(text(subtitle, 12f, sub))
        h.addView(col)
        return h
    }

    private fun pill(label: String, fill: Int, color: Int, onClick: () -> Unit) = Button(this).apply {
        text = label
        textSize = 13f
        isAllCaps = false
        setTextColor(color)
        minWidth = 0; minimumWidth = 0
        minHeight = 0; minimumHeight = 0
        setPadding(dp(14), dp(8), dp(14), dp(8))
        background = rounded(fill, 22)
        setOnClickListener { onClick() }
    }

    private fun link(label: String, onClick: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 13f
        setTextColor(coralText)
        typeface = Typeface.DEFAULT_BOLD
        isClickable = true
        setPadding(dp(4), dp(6), dp(4), dp(6))
        setOnClickListener { onClick() }
    }

    private fun ghostButton(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        textSize = 14f
        isAllCaps = false
        setTextColor(ink)
        background = rounded(chip, 12)
        setOnClickListener { onClick() }
    }

    private fun segButton(label: String, selected: Boolean, onClick: () -> Unit) = Button(this).apply {
        text = label
        textSize = 13f
        isAllCaps = false
        setTextColor(if (selected) ink else sub)
        if (selected) typeface = Typeface.DEFAULT_BOLD
        minHeight = 0; minimumHeight = 0
        setPadding(dp(8), dp(10), dp(8), dp(10))
        background = if (selected) cardBg(9) else rounded(Color.TRANSPARENT, 9)
        setOnClickListener { onClick() }
    }

    private fun grid(cols: Int) = GridLayout(this).apply {
        columnCount = cols
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }

    private fun gridLp() = GridLayout.LayoutParams(
        GridLayout.spec(GridLayout.UNDEFINED),
        GridLayout.spec(GridLayout.UNDEFINED, 1f)
    ).apply {
        width = 0
        setMargins(dp(4), dp(4), dp(4), dp(4))
    }

    private fun cellBox(onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(4), dp(10), dp(4), dp(10))
        background = cardBg(16)
        isClickable = true
        setOnClickListener { onClick() }
    }

    private fun tint(sw: Switch) {
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        sw.thumbTintList = ColorStateList(states, intArrayOf(Color.WHITE, Color.WHITE))
        sw.trackTintList = ColorStateList(states, intArrayOf(mint, off))
    }

    /** A clear on/off row: green when shown, grey when hidden. */
    private fun visibilityCard(labelText: String, shown: Boolean, onChange: (Boolean) -> Unit): View {
        val r = row().apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(if (shown) mintBg else chip, 14)
        }
        val col = column()
        col.addView(text(labelText, 15f, ink, bold = true))
        col.addView(text(if (shown) "ظاهر الآن · اضغط للإخفاء" else "مخفي الآن · اضغط للإظهار", 12f, if (shown) mintText else sub))
        r.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        r.addView(Switch(this).apply {
            isChecked = shown
            tint(this)
            contentDescription = labelText
            setOnCheckedChangeListener { _, v -> onChange(v) }
        })
        r.isClickable = true
        r.setOnClickListener { onChange(!shown) }
        return r
    }

    private fun switchRow(labelText: String, checked: Boolean, onChange: (Boolean) -> Unit) = Switch(this).apply {
        text = labelText
        textSize = 14f
        setTextColor(label)
        isChecked = checked
        setPadding(0, dp(10), 0, dp(4))
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(states, intArrayOf(Color.WHITE, Color.WHITE))
        trackTintList = ColorStateList(states, intArrayOf(mint, off))
        setOnCheckedChangeListener { _, c -> onChange(c) }
    }

    private fun slider(labelText: String, min: Int, max: Int, value: Int, onChange: (Int) -> Unit): View {
        val box = column().apply { setPadding(0, dp(10), 0, 0) }
        val head = row()
        val valueView = text("$value", 13f, sub)
        head.addView(text(labelText, 14f, label), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(valueView)
        val bar = SeekBar(this).apply {
            this.max = max - min
            progress = (value - min).coerceIn(0, max - min)
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            progressTintList = ColorStateList.valueOf(coral)
            thumbTintList = ColorStateList.valueOf(coral)
            progressBackgroundTintList = ColorStateList.valueOf(off)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = p + min
                    valueView.text = "$v"
                    if (fromUser) onChange(v)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        box.addView(head)
        box.addView(bar)
        return box
    }
}
