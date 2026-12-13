package com.alami.flagbar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Shows a picture sticker (from the catalog, or the user's own photo) with one of the
 * ready-made motions: none, bob, swing, bounce, walk, pulse, float.
 * If low/mid pictures are given, it switches picture with the battery level.
 */
class ImageStickerView(context: Context) : View(context) {

    var full: Bitmap? = null
        set(value) { field = value; requestLayout(); invalidate() }
    var low: Bitmap? = null
        set(value) { field = value; invalidate() }
    var mid: Bitmap? = null
        set(value) { field = value; invalidate() }
    var motion: String = "none"
        set(value) { field = value; requestLayout(); invalidate() }
    var heightPx: Int = 60
        set(value) { field = value; requestLayout(); invalidate() }
    var level: Int = 80
        set(value) { field = value; invalidate() }
    var animated: Boolean = true
        set(value) {
            field = value
            removeCallbacks(ticker)
            if (value && isAttachedToWindow) post(ticker)
            invalidate()
        }

    private var phase = 0f
    private val ticker = object : Runnable {
        override fun run() {
            phase = (phase + 0.015f) % 1f
            invalidate()
            if (animated) postDelayed(this, 40)
        }
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val dst = RectF()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (animated) post(ticker)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(ticker)
        super.onDetachedFromWindow()
    }

    private fun aspect(): Float {
        val b = full ?: return 1f
        return if (b.height > 0) b.width.toFloat() / b.height else 1f
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val base = heightPx * aspect()
        val w = if (motion == "walk") heightPx * 2.6f else base
        setMeasuredDimension(w.toInt().coerceAtLeast(1), heightPx)
    }

    override fun onDraw(canvas: Canvas) {
        val bmp = when {
            level <= 20 && low != null -> low
            level <= 60 && mid != null -> mid
            else -> full
        } ?: return
        val h = height.toFloat()
        val w = width.toFloat()
        val s = if (animated) sin(phase * 2f * PI.toFloat()) else 0f
        val roomy = motion == "bounce" || motion == "float" || motion == "bob"
        val size = if (roomy) h * 0.8f else h
        val bw = size * (bmp.width.toFloat() / bmp.height.coerceAtLeast(1))
        var cx = w / 2f
        var top = h - size
        canvas.save()
        when (motion) {
            "bob" -> top -= (s + 1f) * 0.08f * h
            "float" -> top -= (s + 1f) * 0.1f * h
            "bounce" -> top -= abs(s) * 0.2f * h
            "walk" -> cx = bw / 2f + (w - bw) * (s + 1f) / 2f
            "pulse" -> {
                val k = 1f + 0.07f * s
                canvas.scale(k, k, w / 2f, h / 2f)
            }
            "swing" -> canvas.rotate(s * 9f, w / 2f, 0f)
        }
        dst.set(cx - bw / 2f, top, cx + bw / 2f, top + size)
        canvas.drawBitmap(bmp, null, dst, paint)
        canvas.restore()
    }
}
