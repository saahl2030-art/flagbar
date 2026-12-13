package com.alami.flagbar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** One sticker the user can put on the status bar (besides the flag and the fisherman). */
data class Sym(val id: String, val nameAr: String, val category: String, val widthRatio: Float = 1f)

object Symbols {
    val categories = listOf(
        "all" to "الكل",
        "battery" to "مع البطارية",
        "hands" to "حركات اليد",
        "seasons" to "مناسبات",
        "animals" to "حيوانات",
        "text" to "كتابة"
    )

    val all = listOf(
        Sym("cat", "القطة النايمة", "battery"),
        Sym("lifter", "الرافع", "battery"),
        Sym("camel", "الجمل", "battery", 2.2f),
        Sym("plant", "النبتة", "battery"),
        Sym("heart_hand", "قلب بالأصابع", "hands"),
        Sym("thumbs", "لايك", "hands"),
        Sym("victory", "علامة النصر", "hands"),
        Sym("wave", "يد تلوّح", "hands"),
        Sym("lantern", "فانوس رمضان", "seasons"),
        Sym("crescent", "الهلال", "seasons"),
        Sym("balloon", "بالونة العيد", "seasons"),
        Sym("gift", "هدية العيد", "seasons"),
        Sym("fireworks", "ألعاب نارية", "seasons"),
        Sym("ball", "كرة القدم", "seasons"),
        Sym("bird", "العصفور", "animals"),
        Sym("fish", "السمكة", "animals", 1.6f),
        Sym("text", "كلمة أو اسم", "text", 0f)
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
}

/**
 * Draws one symbol in a virtual 40-unit-high box. Battery-reactive symbols change with [level] and [charging].
 */
class SymbolView(context: Context) : View(context) {

    var sym: Sym = Symbols.all[0]
        set(value) { field = value; requestLayout(); invalidate() }
    var heightPx: Int = 60
        set(value) { field = value; requestLayout(); invalidate() }
    var level: Int = 80
        set(value) { field = value.coerceIn(0, 100); invalidate() }
    var charging: Boolean = false
        set(value) { field = value; invalidate() }
    var label: String = "Statoo"
        set(value) { field = value; requestLayout(); invalidate() }
    var animated: Boolean = true
        set(value) {
            field = value
            removeCallbacks(ticker)
            if (value && isAttachedToWindow) post(ticker)
            invalidate()
        }

    private var phase = 0f
    private var walk = 0f
    private val ticker = object : Runnable {
        override fun run() {
            phase = (phase + 0.02f) % 1f
            walk = (walk + 0.004f * (0.4f + level / 100f)) % 1f
            invalidate()
            if (animated) postDelayed(this, 40)
        }
    }

    private val emoji = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val word = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = 18f
    }
    private val path = Path()
    private val r = RectF()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (animated) post(ticker)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(ticker)
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val ratio = if (sym.id == "text") {
            ((word.measureText(label) + 8f) / 40f).coerceAtLeast(1f)
        } else sym.widthRatio
        setMeasuredDimension((heightPx * ratio).toInt(), heightPx)
    }

    private fun wave(speed: Float = 1f) = if (animated) sin(phase * 2f * PI.toFloat() * speed) else 0f

    private fun drawEmoji(c: Canvas, e: String, x: Float, y: Float, size: Float, alpha: Int = 255) {
        emoji.textSize = size
        emoji.alpha = alpha
        c.drawText(e, x, y, emoji)
    }

    override fun onDraw(canvas: Canvas) {
        if (height <= 0) return
        val s = height / 40f
        val w = width / s
        canvas.save()
        canvas.scale(s, s)
        val cx = w / 2f
        when (sym.id) {
            "cat" -> {
                if (level <= 20 && !charging) {
                    drawEmoji(canvas, "🙀", cx, 34f, 26f)
                } else {
                    drawEmoji(canvas, "🐈", cx, 36f, 26f)
                    for (k in 0 until 3) {
                        val t = (phase + k / 3f) % 1f
                        drawEmoji(canvas, "z", cx + 6f + t * 8f, 16f - t * 12f, 6f + t * 4f, (255 * (1f - t)).toInt())
                    }
                }
            }
            "lifter" -> {
                val lift = if (level > 30) wave() * 3f else wave(0.5f) * 1f
                drawEmoji(canvas, "🏋️", cx, 34f - abs(lift), 28f)
                if (level <= 30) drawEmoji(canvas, "💦", cx + 12f, 12f, 9f, if (phase < 0.5f) 255 else 120)
            }
            "camel" -> {
                val t = if (walk < 0.5f) walk * 2f else 2f - walk * 2f
                val x = 10f + (w - 20f) * t
                drawEmoji(canvas, "🐪", x, 35f + abs(wave(3f)) * -1.2f, 24f)
            }
            "plant" -> {
                val e = when {
                    level > 70 -> "🌷"
                    level > 30 -> "🌿"
                    else -> "🌱"
                }
                val grow = if (charging) 1f + 0.08f * wave() else 1f
                drawEmoji(canvas, e, cx, 35f, 26f * grow)
            }
            "heart_hand" -> drawEmoji(canvas, "🫰", cx, 34f, 28f)
            "thumbs" -> drawEmoji(canvas, "👍", cx, 34f - abs(wave()) * 2f, 28f)
            "victory" -> drawEmoji(canvas, "✌️", cx, 34f, 28f)
            "wave" -> {
                canvas.save()
                canvas.rotate(wave() * 18f, cx, 34f)
                drawEmoji(canvas, "👋", cx, 34f, 28f)
                canvas.restore()
            }
            "lantern" -> drawLantern(canvas, cx)
            "crescent" -> {
                drawEmoji(canvas, "🌙", cx - 2f, 32f, 24f)
                val tw = (180 + 75 * wave(1.5f)).toInt()
                drawEmoji(canvas, "✨", cx + 11f, 14f, 10f, tw)
            }
            "balloon" -> drawEmoji(canvas, "🎈", cx, 34f + wave() * 2.5f, 28f)
            "gift" -> {
                canvas.save()
                canvas.rotate(wave(2f) * 4f, cx, 34f)
                drawEmoji(canvas, "🎁", cx, 34f, 26f)
                canvas.restore()
            }
            "fireworks" -> drawFireworks(canvas, w)
            "ball" -> {
                val y = 34f - abs(wave(1.4f)) * 14f
                drawEmoji(canvas, "⚽", cx, y, 18f)
            }
            "bird" -> {
                val hop = abs(wave(2f)) * 4f
                drawEmoji(canvas, "🐦", cx, 34f - hop, 24f)
            }
            "fish" -> {
                val x = cx + wave(0.5f) * (w / 2f - 12f)
                val y = 28f + wave(2f) * 2f
                canvas.save()
                if (cos(phase * 2f * PI.toFloat() * 0.5f) < 0) canvas.scale(-1f, 1f, x, y)
                drawEmoji(canvas, "🐟", x, y + 6f, 22f)
                canvas.restore()
            }
            "text" -> {
                word.style = Paint.Style.STROKE
                word.strokeWidth = 3f
                word.color = Color.parseColor("#AA000000")
                canvas.drawText(label, cx, 27f, word)
                word.style = Paint.Style.FILL
                word.color = Color.WHITE
                canvas.drawText(label, cx, 27f, word)
            }
        }
        canvas.restore()
    }

    private fun drawLantern(c: Canvas, cx: Float) {
        c.save()
        c.rotate(wave() * 10f, cx, 1f)
        line.color = Color.parseColor("#C9A24A")
        line.strokeWidth = 0.8f
        c.drawLine(cx, 1f, cx, 7f, line)
        // cap
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#E9B949")
        path.reset()
        path.moveTo(cx - 4f, 10f); path.lineTo(cx, 6f); path.lineTo(cx + 4f, 10f); path.close()
        c.drawPath(path, p)
        // body
        path.reset()
        path.moveTo(cx - 6f, 11f); path.lineTo(cx + 6f, 11f)
        path.lineTo(cx + 8f, 22f); path.lineTo(cx + 5f, 32f)
        path.lineTo(cx - 5f, 32f); path.lineTo(cx - 8f, 22f); path.close()
        c.drawPath(path, p)
        // glow window
        val glow = (200 + 55 * sin(phase * 2f * PI.toFloat() * 3f)).toInt().coerceIn(0, 255)
        p.color = Color.argb(glow, 255, 214, 122)
        r.set(cx - 4f, 14f, cx + 4f, 29f)
        c.drawRoundRect(r, 2f, 2f, p)
        line.color = Color.parseColor("#B8862E")
        line.strokeWidth = 0.7f
        c.drawLine(cx, 14f, cx, 29f, line)
        c.drawLine(cx - 4f, 21.5f, cx + 4f, 21.5f, line)
        // base
        p.color = Color.parseColor("#C9A24A")
        r.set(cx - 5f, 32f, cx + 5f, 35f)
        c.drawRoundRect(r, 1f, 1f, p)
        c.restore()
    }

    private fun drawFireworks(c: Canvas, w: Float) {
        val colors = intArrayOf(Color.parseColor("#FF5A5F"), Color.parseColor("#FFD23F"), Color.parseColor("#3DDC84"))
        val bursts = listOf(floatArrayOf(w * 0.32f, 15f, 0f), floatArrayOf(w * 0.7f, 22f, 0.5f))
        for ((i, b) in bursts.withIndex()) {
            val t = ((if (animated) phase else 0.6f) + b[2]) % 1f
            val rad = 3f + t * 11f
            val alpha = (255 * (1f - t)).toInt().coerceIn(0, 255)
            line.strokeWidth = 1.3f
            for (k in 0 until 10) {
                val a = k * (2f * PI.toFloat() / 10f)
                line.color = colors[(k + i) % colors.size]
                line.alpha = alpha
                c.drawLine(b[0] + cos(a) * rad * 0.55f, b[1] + sin(a) * rad * 0.55f,
                    b[0] + cos(a) * rad, b[1] + sin(a) * rad, line)
            }
        }
        line.alpha = 255
    }
}
