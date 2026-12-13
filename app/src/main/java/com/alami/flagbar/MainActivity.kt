package com.alami.flagbar

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    private val bg = Color.parseColor("#0F1115")
    private val card = Color.parseColor("#1A1D24")
    private val accent = Color.parseColor("#00A651")
    private val gold = Color.parseColor("#E0B100")
    private val textMain = Color.WHITE
    private val textSub = Color.parseColor("#9AA0AA")

    private lateinit var prefs: SharedPreferences
    private lateinit var statusText: TextView
    private lateinit var enableButton: Button
    private lateinit var btnFirst: Button
    private lateinit var btnSecond: Button
    private lateinit var fisherPreview: FisherView
    private lateinit var masterButton: Button
    private lateinit var flagToggle: Button
    private lateinit var fanToggle: Button
    private lateinit var flagPanel: LinearLayout
    private lateinit var fanPanel: LinearLayout

    private val flagCells = mutableMapOf<String, LinearLayout>()
    private val fanCells = mutableMapOf<String, LinearLayout>()

    /** 1 = choosing first flag, 2 = choosing second flag */
    private var target = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs.get(this)
        window.statusBarColor = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(24), dp(16), dp(32))
        }

        root.addView(text("Statoo", 30f, textMain, bold = true))
        root.addView(text("علّقها على شريطك: أعلام، تصاميم مشجعين، والصياد 🎣", 14f, textSub).apply {
            setPadding(0, dp(4), 0, dp(16))
        })

        // ---------- Service status ----------
        val statusCard = cardBox()
        statusText = text("", 15f, textMain, bold = true)
        enableButton = button("تفعيل الخدمة") { showDisclosure() }
        statusCard.addView(statusText)
        statusCard.addView(enableButton)
        masterButton = button("") {
            prefs.edit().putBoolean(Prefs.KEY_MASTER, !Prefs.master(prefs)).apply()
            refreshMaster()
        }
        statusCard.addView(masterButton)
        statusCard.addView(text("تقدر بعد تضيف زر Statoo في لوحة الإعدادات السريعة (اسحب الإشعارات ← تعديل ✏️) وتظهر وتخفي الملصقات من أي مكان.", 12f, textSub).apply {
            setPadding(0, dp(8), 0, 0)
        })
        root.addView(statusCard)

        // ---------- Flag element ----------
        root.addView(sectionTitle("🏳️ العلم"))
        val flagCard = cardBox()
        flagCard.addView(switchRow("إظهار العلم", Prefs.enabled(prefs)) {
            prefs.edit().putBoolean(Prefs.KEY_ENABLED, it).apply()
        })

        val targetRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, 0)
        }
        btnFirst = smallButton("العلم الأول") { target = 1; refreshTargetButtons() }
        btnSecond = smallButton("العلم الثاني") { target = 2; refreshTargetButtons() }
        val btnNone = smallButton("بدون ثاني") {
            prefs.edit().putString(Prefs.KEY_CODE2, "").apply()
            target = 1
            refreshTargetButtons()
            highlight()
        }
        targetRow.addView(btnFirst, weightLp())
        targetRow.addView(btnSecond, weightLp())
        targetRow.addView(btnNone, weightLp())
        flagCard.addView(targetRow)
        flagCard.addView(text("الإطار الأخضر = العلم الأول، الذهبي = العلم الثاني", 12f, textSub).apply {
            setPadding(0, dp(6), 0, 0)
        })
        root.addView(flagCard)

        val grid = grid()
        for (flag in Flags.all) {
            val cell = cellBox { selectFlag(flag.code) }
            cell.addView(TextView(this).apply {
                text = Flags.emoji(flag.code)
                textSize = 30f
                gravity = Gravity.CENTER
            })
            cell.addView(text(flag.nameAr, 11f, textSub).apply { gravity = Gravity.CENTER })
            grid.addView(cell, gridLp())
            flagCells[flag.code] = cell
        }
        val search = EditText(this).apply {
            hint = "ابحث عن دولة…"
            textSize = 14f
            setTextColor(textMain)
            setHintTextColor(textSub)
            isSingleLine = true
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#2A2F3A"))
            }
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(e: Editable?) { filterFlags(e?.toString() ?: "") }
                override fun beforeTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
                override fun onTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
            })
        }
        flagPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, dp(8), 0, 0)
        }
        flagPanel.addView(search)
        flagPanel.addView(grid)
        flagToggle = toggleButton {
            flagPanel.visibility = if (flagPanel.visibility == View.GONE) View.VISIBLE else View.GONE
            highlight()
        }
        root.addView(flagToggle)
        root.addView(flagPanel)

        // ---------- Fan designs ----------
        root.addView(sectionTitle("⚽ تصاميم المشجعين"))
        root.addView(text("ألوان الأندية بدون شعارات رسمية. اضغط مرة ثانية للرجوع للأعلام.", 12f, textSub))
        val fanGrid = grid()
        for (fan in Flags.fans) {
            val cell = cellBox { selectFan(fan.id) }
            cell.addView(BadgeView(this).apply {
                colors = fan.colors
                heightPx = dp(26)
            })
            cell.addView(text(fan.nameAr, 11f, textSub).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(4), 0, 0)
            })
            fanGrid.addView(cell, gridLp())
            fanCells[fan.id] = cell
        }
        fanPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, dp(8), 0, 0)
        }
        fanPanel.addView(fanGrid)
        fanToggle = toggleButton {
            fanPanel.visibility = if (fanPanel.visibility == View.GONE) View.VISIBLE else View.GONE
            highlight()
        }
        root.addView(fanToggle)
        root.addView(fanPanel)

        // ---------- Flag size & position ----------
        root.addView(sectionTitle("حجم ومكان العلم"))
        val adjustCard = cardBox()
        val screenWidthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
        adjustCard.addView(slider("الحجم", 10, 40, Prefs.size(prefs)) {
            prefs.edit().putInt(Prefs.KEY_SIZE, it).apply()
        })
        adjustCard.addView(slider("يمين / يسار", 0, screenWidthDp, Prefs.x(prefs)) {
            prefs.edit().putInt(Prefs.KEY_X, it).apply()
        })
        adjustCard.addView(slider("أعلى / أسفل", 0, 60, Prefs.y(prefs)) {
            prefs.edit().putInt(Prefs.KEY_Y, it).apply()
        })
        adjustCard.addView(slider("الشفافية", 20, 100, Prefs.alpha(prefs)) {
            prefs.edit().putInt(Prefs.KEY_ALPHA, it).apply()
        })
        adjustCard.addView(switchRow("إظهار نسبة البطارية بجانب العلم", Prefs.pct(prefs)) {
            prefs.edit().putBoolean(Prefs.KEY_PCT, it).apply()
        })
        root.addView(adjustCard)

        // ---------- Fisherman ----------
        root.addView(sectionTitle("🎣 الصياد"))
        root.addView(text("صياد صغير يجلس فوق بطارية جوالك ويسحب منها الطاقة بسنارته. وقت الشحن ترجع الطاقة للبطارية.\nحرّكه بالأزرار لين يجلس فوق أيقونة البطارية ويوصل الخيط لطرفها.", 12f, textSub))
        val fishCard = cardBox()
        val previewBox = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#2A2F3A"))
            }
        }
        fisherPreview = FisherView(this).apply {
            heightPx = dp(80)
            animated = true
            previewBattery = true
        }
        previewBox.addView(fisherPreview)
        fishCard.addView(previewBox)
        fishCard.addView(switchRow("إظهار الصياد", Prefs.fishOn(prefs)) {
            prefs.edit().putBoolean(Prefs.KEY_FISH_ON, it).apply()
        })
        fishCard.addView(switchRow("يجلس فوق بطارية الجوال", Prefs.fishSit(prefs)) {
            prefs.edit().putBoolean(Prefs.KEY_FISH_SIT, it).apply()
            fisherPreview.sitMode = it
            fisherPreview.heightPx = dp(if (it) 80 else 64)
        })
        fishCard.addView(switchRow("الحركة", Prefs.fishAnim(prefs)) {
            prefs.edit().putBoolean(Prefs.KEY_FISH_ANIM, it).apply()
            fisherPreview.animated = it
        })
        fishCard.addView(slider("الحجم", 14, 70, Prefs.fishSize(prefs)) {
            prefs.edit().putInt(Prefs.KEY_FISH_SIZE, it).apply()
        })
        fishCard.addView(slider("يمين / يسار", 0, screenWidthDp, Prefs.fishX(prefs)) {
            prefs.edit().putInt(Prefs.KEY_FISH_X, it).apply()
        })
        fishCard.addView(slider("أعلى / أسفل", 0, 60, Prefs.fishY(prefs)) {
            prefs.edit().putInt(Prefs.KEY_FISH_Y, it).apply()
        })
        root.addView(fishCard)

        // ---------- Help ----------
        root.addView(sectionTitle("إذا ما قدرت تفعّل الخدمة أو اختفت الملصقات"))
        val helpCard = cardBox()
        helpCard.addView(text(
            "١. إذا كانت الخدمة مقفلة: اضغط «فتح معلومات التطبيق» ← اضغط الشريط الأحمر «تم تقييد التطبيق» أو النقاط ⋮ ← «السماح بالإعدادات المقيدة».\n" +
                "٢. بعدها: إمكانية الوصول ← الخدمات المنزّلة ← Statoo ← تفعيل.\n" +
                "٣. إذا تختفي الملصقات بعد فترة: استثنِ التطبيق من توفير البطارية.",
            13f, textSub
        ))
        helpCard.addView(button("فتح معلومات التطبيق") {
            safeStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })
        helpCard.addView(button("إعدادات توفير البطارية") {
            safeStart(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        })
        root.addView(helpCard)

        setContentView(ScrollView(this).apply {
            setBackgroundColor(bg)
            addView(root)
        })

        fisherPreview.animated = Prefs.fishAnim(prefs)
        fisherPreview.sitMode = Prefs.fishSit(prefs)
        fisherPreview.heightPx = dp(if (Prefs.fishSit(prefs)) 80 else 64)
        refreshTargetButtons()
        highlight()
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
        updatePreviewBattery()
        refreshMaster()
    }

    private fun refreshMaster() {
        val on = Prefs.master(prefs)
        masterButton.text = if (on) "إخفاء كل الملصقات من الشريط" else "إظهار الملصقات في الشريط"
        masterButton.background = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(if (on) Color.parseColor("#3A3F4B") else accent)
        }
    }

    private fun filterFlags(q: String) {
        val query = q.trim()
        for (flag in Flags.all) {
            val match = query.isEmpty() || flag.nameAr.contains(query) || flag.code.contains(query, ignoreCase = true)
            flagCells[flag.code]?.visibility = if (match) View.VISIBLE else View.GONE
        }
    }

    private fun updatePreviewBattery() {
        val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return
        val lvl = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (lvl >= 0 && scale > 0) fisherPreview.level = lvl * 100 / scale
        val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        fisherPreview.charging = st == BatteryManager.BATTERY_STATUS_CHARGING ||
            st == BatteryManager.BATTERY_STATUS_FULL
    }

    private fun updateStatus() {
        if (isServiceEnabled()) {
            statusText.text = "✅ الخدمة مفعّلة"
            enableButton.text = "إعدادات الخدمة"
        } else {
            statusText.text = "⚠️ الخدمة غير مفعّلة"
            enableButton.text = "تفعيل الخدمة"
        }
    }

    private fun isServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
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
            .setPositiveButton("موافق، افتح الإعدادات") { _, _ ->
                safeStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun selectFlag(code: String) {
        val e = prefs.edit().putString(Prefs.KEY_FAN, "")
        if (target == 2) e.putString(Prefs.KEY_CODE2, code) else e.putString(Prefs.KEY_CODE, code)
        e.apply()
        highlight()
    }

    private fun selectFan(id: String) {
        val current = Prefs.fan(prefs)
        prefs.edit().putString(Prefs.KEY_FAN, if (current == id) "" else id).apply()
        highlight()
    }

    private fun refreshTargetButtons() {
        styleSmall(btnFirst, target == 1)
        styleSmall(btnSecond, target == 2)
    }

    private fun highlight() {
        val fan = Prefs.fan(prefs)
        val c1 = if (fan.isEmpty()) Prefs.code(prefs) else ""
        val c2 = if (fan.isEmpty()) Prefs.code2(prefs) else ""
        for ((c, cell) in flagCells) {
            val stroke = when (c) {
                c1 -> accent
                c2 -> gold
                else -> null
            }
            cell.background = cellBg(stroke)
        }
        for ((id, cell) in fanCells) {
            cell.background = cellBg(if (id == fan) accent else null)
        }
        if (::flagToggle.isInitialized) {
            val arrowF = if (flagPanel.visibility == View.GONE) "▾" else "▴"
            val chosen = if (fan.isEmpty()) Flags.emoji(Prefs.code(prefs)) + (if (Prefs.code2(prefs).isNotEmpty()) " " + Flags.emoji(Prefs.code2(prefs)) else "") else "—"
            flagToggle.text = "اختر العلم   $chosen   $arrowF"
        }
        if (::fanToggle.isInitialized) {
            val arrowS = if (fanPanel.visibility == View.GONE) "▾" else "▴"
            val fanName = Flags.fanById(fan)?.nameAr ?: "بدون"
            fanToggle.text = "اختر التصميم   ($fanName)   $arrowS"
        }
    }

    // ---------- UI helpers ----------

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun cellBg(stroke: Int?) = GradientDrawable().apply {
        cornerRadius = dp(12).toFloat()
        if (stroke != null) {
            setColor(Color.parseColor("#163A26"))
            setStroke(dp(2), stroke)
        } else {
            setColor(card)
        }
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = s
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun sectionTitle(s: String) = text(s, 17f, textMain, bold = true).apply {
        setPadding(0, dp(22), 0, dp(6))
    }

    private fun cardBox() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(14), dp(14), dp(14))
        background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(card)
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, dp(6), 0, dp(6)) }
    }

    private fun grid() = GridLayout(this).apply {
        columnCount = 4
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }

    private fun gridLp() = GridLayout.LayoutParams(
        GridLayout.spec(GridLayout.UNDEFINED),
        GridLayout.spec(GridLayout.UNDEFINED, 1f)
    ).apply {
        width = 0
        setMargins(dp(3), dp(3), dp(3), dp(3))
    }

    private fun cellBox(onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(4), dp(10), dp(4), dp(10))
        isClickable = true
        setOnClickListener { onClick() }
    }

    private fun weightLp() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
        setMargins(dp(3), 0, dp(3), 0)
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        setTextColor(Color.WHITE)
        isAllCaps = false
        background = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(accent)
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, dp(10), 0, 0) }
        setOnClickListener { onClick() }
    }

    private fun toggleButton(onClick: () -> Unit) = Button(this).apply {
        textSize = 15f
        isAllCaps = false
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        setPadding(dp(16), dp(12), dp(16), dp(12))
        background = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(card)
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, dp(6), 0, 0) }
        setOnClickListener { onClick() }
    }

    private fun smallButton(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        textSize = 13f
        isAllCaps = false
        setTextColor(Color.WHITE)
        styleSmall(this, false)
        setOnClickListener { onClick() }
    }

    private fun styleSmall(b: Button, selected: Boolean) {
        b.background = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(if (selected) accent else Color.parseColor("#2A2F3A"))
        }
    }

    private fun switchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) =
        Switch(this).apply {
            text = label
            setTextColor(textMain)
            textSize = 15f
            isChecked = checked
            setPadding(0, dp(8), 0, dp(8))
            setOnCheckedChangeListener { _, c -> onChange(c) }
        }

    private fun slider(label: String, min: Int, max: Int, value: Int, onChange: (Int) -> Unit): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(6), 0, dp(6))
        }
        val title = text("$label: $value", 14f, textMain)
        val bar = SeekBar(this).apply {
            this.max = max - min
            progress = (value - min).coerceIn(0, max - min)
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = p + min
                    title.text = "$label: $v"
                    if (fromUser) onChange(v)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        box.addView(title)
        box.addView(bar)
        return box
    }

    private fun safeStart(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (e2: Exception) {
            }
        }
    }
}
