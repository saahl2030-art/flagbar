package com.alami.flagbar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

/** Small rounded badge with vertical colour stripes (fan design). */
class BadgeView(context: Context) : View(context) {

    var colors: List<Int> = listOf(Color.WHITE, Color.BLACK)
        set(value) { field = value; invalidate() }

    /** Badge height in px; width is 1.5x. */
    var heightPx: Int = 40
        set(value) { field = value; requestLayout(); invalidate() }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#55000000")
    }
    private val rect = RectF()
    private val clip = Path()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension((heightPx * 1.5f).toInt(), heightPx)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f || colors.isEmpty()) return
        val r = h * 0.22f
        stroke.strokeWidth = h * 0.06f
        val inset = stroke.strokeWidth / 2f
        rect.set(inset, inset, w - inset, h - inset)

        clip.reset()
        clip.addRoundRect(rect, r, r, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        val stripe = rect.width() / colors.size
        for ((i, c) in colors.withIndex()) {
            fill.color = c
            canvas.drawRect(rect.left + i * stripe, rect.top, rect.left + (i + 1) * stripe, rect.bottom, fill)
        }
        canvas.restore()
        canvas.drawRoundRect(rect, r, r, stroke)
    }
}
