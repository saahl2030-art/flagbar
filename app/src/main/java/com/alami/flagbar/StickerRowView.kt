package com.alami.flagbar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import kotlin.math.ceil
import kotlin.math.max

/** Draws one or two flags / fan designs side by side, plus an optional battery with percentage. */
class StickerRowView(context: Context) : View(context) {

    var items: List<String> = emptyList()
        set(v) { field = v; requestLayout(); invalidate() }
    var showBattery: Boolean = false
        set(v) { field = v; requestLayout(); invalidate() }
    var heightPx: Float = 48f
        set(v) { field = v; requestLayout(); invalidate() }
    var level: Int = 100
        set(v) { if (field != v) { field = v; invalidate() } }

    private val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()
    private val path = Path()

    private fun gap() = heightPx * 0.15f
    private fun batteryWidth() = heightPx * 2.0f

    private fun itemWidth(id: String): Float {
        if (Fans.byId(id) != null) return heightPx * 1.4f
        emojiPaint.textSize = heightPx * 0.85f
        return emojiPaint.measureText(Flags.emoji(id))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        var total = 0f
        items.forEachIndexed { i, id ->
            if (i > 0) total += gap()
            total += itemWidth(id)
        }
        if (showBattery) {
            if (items.isNotEmpty()) total += gap()
            total += batteryWidth()
        }
        setMeasuredDimension(max(1, ceil(total).toInt()), max(1, ceil(heightPx).toInt()))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        var x = 0f
        items.forEachIndexed { i, id ->
            if (i > 0) x += gap()
            val w = itemWidth(id)
            val fan = Fans.byId(id)
            if (fan != null) drawFan(canvas, fan, x, w) else drawEmoji(canvas, Flags.emoji(id), x)
            x += w
        }
        if (showBattery) {
            if (items.isNotEmpty()) x += gap()
            drawBattery(canvas, x, batteryWidth())
        }
    }

    private fun drawEmoji(canvas: Canvas, s: String, x: Float) {
        emojiPaint.textSize = heightPx * 0.85f
        val fm = emojiPaint.fontMetrics
        val y = heightPx / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(s, x, y, emojiPaint)
    }

    private fun drawFan(canvas: Canvas, fan: FanDesign, x: Float, w: Float) {
        val h = heightPx
        rect.set(x, h * 0.15f, x + w, h * 0.85f)
        val r = h * 0.12f
        canvas.save()
        path.reset()
        path.addRoundRect(rect, r, r, Path.Direction.CW)
        canvas.clipPath(path)
        val stripes = 5
        val sw = w / stripes
        for (i in 0 until stripes) {
            fillPaint.color = if (i % 2 == 0) fan.c1 else fan.c2
            canvas.drawRect(x + i * sw, rect.top, x + (i + 1) * sw, rect.bottom, fillPaint)
        }
        canvas.restore()
        strokePaint.color = Color.argb(90, 0, 0, 0)
        strokePaint.strokeWidth = max(1f, h * 0.03f)
        canvas.drawRoundRect(rect, r, r, strokePaint)

        emojiPaint.textSize = h * 0.42f
        val fm = emojiPaint.fontMetrics
        val ball = "⚽"
        val bw = emojiPaint.measureText(ball)
        canvas.drawText(ball, x + w / 2f - bw / 2f, h / 2f - (fm.ascent + fm.descent) / 2f, emojiPaint)
    }

    private fun drawBattery(canvas: Canvas, x: Float, w: Float) {
        val h = heightPx
        val tip = h * 0.12f
        rect.set(x + 1f, h * 0.22f, x + w - tip, h * 0.78f)
        val r = h * 0.1f
        strokePaint.color = Color.WHITE
        strokePaint.strokeWidth = max(1.5f, h * 0.05f)

        val inset = strokePaint.strokeWidth * 1.2f
        val lv = level.coerceIn(0, 100)
        val fillW = (rect.width() - 2 * inset) * (lv / 100f)
        fillPaint.color = when {
            lv <= 20 -> Color.parseColor("#E53935")
            lv <= 50 -> Color.parseColor("#FBC02D")
            else -> Color.parseColor("#43A047")
        }
        canvas.drawRoundRect(
            rect.left + inset, rect.top + inset,
            rect.left + inset + fillW, rect.bottom - inset,
            r * 0.6f, r * 0.6f, fillPaint
        )
        canvas.drawRoundRect(rect, r, r, strokePaint)

        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(rect.right, h * 0.4f, rect.right + tip, h * 0.6f, tip * 0.4f, tip * 0.4f, fillPaint)

        textPaint.textSize = h * 0.36f
        textPaint.setShadowLayer(max(1f, h * 0.05f), 0f, 0f, Color.BLACK)
        val fm = textPaint.fontMetrics
        canvas.drawText("$lv%", rect.centerX(), h / 2f - (fm.ascent + fm.descent) / 2f, textPaint)
    }
}
