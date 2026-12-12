package com.alami.flagbar

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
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
    private val textMain = Color.WHITE
    private val textSub = Color.parseColor("#9AA0AA")

    private lateinit var prefs: SharedPreferences
    private lateinit var statusText: TextView
    private lateinit var enableButton: Button
    private val cells = mutableMapOf<String, LinearLayout>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs.get(this)
        window.statusBarColor = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(24), dp(16), dp(32))
        }

        root.addView(text("علمي", 28f, textMain, bold = true))
        root.addView(text("اختر علمك وشوفه في أعلى الشاشة بجانب البطارية", 14f, textSub).apply {
            setPadding(0, dp(4), 0, dp(16))
        })

        // --- Service status card ---
        val statusCard = cardBox()
        statusText = text("", 15f, textMain, bold = true)
        enableButton = button("تفعيل الخدمة") { showDisclosure() }
        statusCard.addView(statusText)
        statusCard.addView(enableButton)
        root.addView(statusCard)

        // --- Show/hide switch ---
        val showCard = cardBox()
        val sw = Switch(this).apply {
            text = "إظهار العلم"
            setTextColor(textMain)
            textSize = 16f
            isChecked = Prefs.enabled(prefs)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(Prefs.KEY_ENABLED, checked).apply()
            }
        }
        showCard.addView(sw)
        root.addView(showCard)

        // --- Flags grid ---
        root.addView(sectionTitle("اختر العلم"))
        val grid = GridLayout(this).apply {
            columnCount = 4
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        for (flag in Flags.all) {
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(10), dp(4), dp(10))
                isClickable = true
                setOnClickListener { selectFlag(flag.code) }
            }
            cell.addView(TextView(this).apply {
                text = Flags.emoji(flag.code)
                textSize = 30f
                gravity = Gravity.CENTER
            })
            cell.addView(text(flag.nameAr, 11f, textSub).apply { gravity = Gravity.CENTER })
            val lp = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED),
                GridLayout.spec(GridLayout.UNDEFINED, 1f)
            ).apply {
                width = 0
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            grid.addView(cell, lp)
            cells[flag.code] = cell
        }
        root.addView(grid)
        highlight(Prefs.code(prefs))

        // --- Size & position ---
        root.addView(sectionTitle("الحجم والمكان"))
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
        root.addView(adjustCard)

        // --- Help ---
        root.addView(sectionTitle("إذا اختفى العلم أو ما قدرت تفعّل الخدمة"))
        val helpCard = cardBox()
        helpCard.addView(text(
            "• أندرويد 13 وأحدث: إذا كانت الخدمة مقفلة، افتح معلومات التطبيق ← النقاط الثلاث ⋮ ← «السماح بالإعدادات المقيدة»، ثم ارجع وفعّل الخدمة.\n" +
                "• إذا يختفي العلم بعد فترة: استثنِ التطبيق من توفير البطارية.",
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
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        if (isServiceEnabled()) {
            statusText.text = "✅ الخدمة مفعّلة – العلم ظاهر في الأعلى"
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
                "يستخدم «علمي» خدمة إمكانية الوصول فقط لرسم العلم الذي تختاره فوق شريط الحالة.\n\n" +
                    "• لا يقرأ التطبيق محتوى شاشتك.\n" +
                    "• لا يجمع أو يرسل أي بيانات.\n\n" +
                    "في الصفحة التالية اختر «علمي» ثم فعّله."
            )
            .setPositiveButton("موافق، افتح الإعدادات") { _, _ ->
                safeStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun selectFlag(code: String) {
        prefs.edit().putString(Prefs.KEY_CODE, code).apply()
        highlight(code)
    }

    private fun highlight(code: String) {
        for ((c, cell) in cells) {
            cell.background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                if (c == code) {
                    setColor(Color.parseColor("#163A26"))
                    setStroke(dp(2), accent)
                } else {
                    setColor(card)
                }
            }
        }
    }

    // ---------- UI helpers ----------

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = s
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun sectionTitle(s: String) = text(s, 16f, textMain, bold = true).apply {
        setPadding(0, dp(20), 0, dp(8))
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
            safeStartFallback()
        }
    }

    private fun safeStartFallback() {
        try {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        } catch (e: Exception) {
        }
    }
}
