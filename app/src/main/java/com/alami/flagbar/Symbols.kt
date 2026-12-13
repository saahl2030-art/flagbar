package com.alami.flagbar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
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
        "special" to "مميزة ✨",
        "other" to "عامة",
        "battery" to "مع البطارية",
        "hands" to "حركات اليد",
        "seasons" to "مناسبات",
        "animals" to "حيوانات",
        "text" to "كتابة"
    )

    val all = listOf(
        Sym("owl_cam", "بومة الكاميرا", "special"),
        Sym("falcon", "الصقر الطائر", "special"),
        Sym("party100", "احتفال 100%", "special", 1.6f),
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
    /** Width override in px (used for the falcon, which crosses the whole bar). */
    var fitWidthPx: Int = 0
        set(value) { field = value; requestLayout() }
    /** Show the 100% party even when the battery isn't full (previews). */
    var demo: Boolean = false
        set(value) { field = value; invalidate() }
    var animated: Boolean = true
        set(value) {
            field = value
            removeCallbacks(ticker)
            if (value && isAttachedToWindow) post(ticker)
            invalidate()
        }

    private var phase = 0f
    private var walk = 0f
    private var fly = 0f
    private val ticker = object : Runnable {
        override fun run() {
            phase = (phase + 0.02f) % 1f
            walk = (walk + 0.004f * (0.4f + level / 100f)) % 1f
            fly = (fly + 0.0045f) % 1f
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
        if (fitWidthPx > 0) {
            setMeasuredDimension(fitWidthPx, heightPx)
            return
        }
        if (sym.id == "falcon") {
            setMeasuredDimension(resources.displayMetrics.widthPixels, heightPx)
            return
        }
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
            "owl_cam" -> drawOwl(canvas, cx)
            "falcon" -> {
                val fx = if (animated) -12f + (w + 24f) * fly else cx
                drawFalcon(canvas, fx, 20f + wave(0.7f) * 2f)
            }
            "party100" -> drawParty(canvas, cx, w)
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

    /** Owl whose right eye is a ring: place it over the front camera so the camera becomes the pupil. */
    private fun drawOwl(c: Canvas, cx: Float) {
        p.style = Paint.Style.FILL
        // ear tufts
        p.color = Color.parseColor("#7A4E2D")
        path.reset(); path.moveTo(cx - 15f, 12f); path.lineTo(cx - 13f, 2f); path.lineTo(cx - 7f, 9f); path.close(); c.drawPath(path, p)
        path.reset(); path.moveTo(cx + 15f, 12f); path.lineTo(cx + 13f, 2f); path.lineTo(cx + 7f, 9f); path.close(); c.drawPath(path, p)
        // head with soft gradient
        p.shader = RadialGradient(cx - 4f, 14f, 22f, Color.parseColor("#B07A4A"), Color.parseColor("#6E4426"), Shader.TileMode.CLAMP)
        c.drawOval(RectF(cx - 18f, 6f, cx + 18f, 39f), p)
        p.shader = null
        // face disc
        p.color = Color.parseColor("#F3E3C7")
        c.drawOval(RectF(cx - 15f, 11f, cx - 1f, 29f), p)
        c.drawOval(RectF(cx + 1f, 11f, cx + 15f, 29f), p)
        // left eye (normal, blinks)
        val blink = animated && ((phase * 4f) % 1f) > 0.94f
        if (blink) {
            line.color = Color.parseColor("#3B2416"); line.strokeWidth = 1.4f
            c.drawLine(cx - 12f, 20f, cx - 4f, 20f, line)
        } else {
            p.color = Color.parseColor("#2B1B10"); c.drawCircle(cx - 8f, 20f, 4.2f, p)
            p.color = Color.WHITE; c.drawCircle(cx - 9.2f, 18.8f, 1.3f, p)
        }
        // right eye = golden ring around the camera hole
        line.color = Color.parseColor("#F2B705"); line.strokeWidth = 2.2f
        c.drawCircle(cx + 8f, 20f, 5.2f, line)
        // beak
        p.color = Color.parseColor("#F29E1F")
        path.reset(); path.moveTo(cx - 2.6f, 26f); path.lineTo(cx + 2.6f, 26f); path.lineTo(cx, 31f); path.close(); c.drawPath(path, p)
        // chest feathers
        line.color = Color.parseColor("#E8D3B0"); line.strokeWidth = 0.9f
        for (i in 0 until 3) c.drawArc(RectF(cx - 8f + i * 5.5f, 32f, cx - 3f + i * 5.5f, 36f), 0f, 180f, false, line)
    }

    private fun drawFalcon(c: Canvas, x: Float, y: Float) {
        val flap = if (animated) sin(phase * 2f * PI.toFloat() * 3f) * 22f else 10f
        p.style = Paint.Style.FILL
        // far wing
        c.save(); c.rotate(-flap - 8f, x - 1f, y - 1f)
        p.color = Color.parseColor("#6E4426")
        path.reset(); path.moveTo(x - 4f, y - 1f); path.quadTo(x - 6f, y - 12f, x - 14f, y - 16f); path.quadTo(x - 6f, y - 6f, x + 3f, y - 1f); path.close()
        c.drawPath(path, p); c.restore()
        // tail
        p.color = Color.parseColor("#7A4E2D")
        path.reset(); path.moveTo(x - 8f, y); path.lineTo(x - 17f, y - 3f); path.lineTo(x - 17f, y + 3.5f); path.close(); c.drawPath(path, p)
        // body
        p.shader = LinearGradient(x, y - 5f, x, y + 5f, Color.parseColor("#A9743F"), Color.parseColor("#E8D3B0"), Shader.TileMode.CLAMP)
        c.drawOval(RectF(x - 10f, y - 4.2f, x + 8f, y + 4.2f), p)
        p.shader = null
        // head
        p.color = Color.parseColor("#5A3A22"); c.drawCircle(x + 8.5f, y - 2.2f, 3.6f, p)
        p.color = Color.parseColor("#F2B705")
        path.reset(); path.moveTo(x + 11.6f, y - 3f); path.lineTo(x + 15f, y - 1.6f); path.lineTo(x + 11.4f, y - 0.6f); path.close(); c.drawPath(path, p)
        p.color = Color.WHITE; c.drawCircle(x + 9.6f, y - 3f, 0.9f, p)
        // near wing
        c.save(); c.rotate(flap, x - 1f, y - 1f)
        p.shader = LinearGradient(x, y - 16f, x, y, Color.parseColor("#7A4E2D"), Color.parseColor("#B07A4A"), Shader.TileMode.CLAMP)
        path.reset(); path.moveTo(x - 5f, y - 1f); path.quadTo(x - 2f, y - 14f, x - 10f, y - 20f); path.quadTo(x + 2f, y - 10f, x + 4f, y - 1f); path.close()
        c.drawPath(path, p); p.shader = null; c.restore()
    }

    private fun drawParty(c: Canvas, cx: Float, w: Float) {
        val full = level >= 100 || demo
        if (!full) return
        val colors = intArrayOf(
            Color.parseColor("#FF5A5F"), Color.parseColor("#FFD23F"), Color.parseColor("#3DDC84"),
            Color.parseColor("#4DA3FF"), Color.parseColor("#B07CFF")
        )
        p.style = Paint.Style.FILL
        for (i in 0 until 22) {
            val seed = (i * 37 % 100) / 100f
            val x = (seed * 0.9f + 0.05f) * w
            val t = ((if (animated) phase else 0.4f) + i / 22f) % 1f
            val y = -2f + t * 40f
            p.color = colors[i % colors.size]
            p.alpha = (255 * (1f - t * 0.6f)).toInt()
            c.save(); c.rotate(t * 360f + i * 20f, x, y)
            c.drawRect(x - 1.4f, y - 0.8f, x + 1.4f, y + 0.8f, p)
            c.restore()
        }
        p.alpha = 255
        word.style = Paint.Style.STROKE; word.strokeWidth = 3f; word.color = Color.parseColor("#AA000000")
        word.textSize = 14f
        c.drawText("100%", cx, 27f, word)
        word.style = Paint.Style.FILL
        word.shader = LinearGradient(cx, 14f, cx, 28f, Color.parseColor("#FFE27A"), Color.parseColor("#F2B705"), Shader.TileMode.CLAMP)
        c.drawText("100%", cx, 27f, word)
        word.shader = null
        word.textSize = 18f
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
