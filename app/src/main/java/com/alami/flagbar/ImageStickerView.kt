package com.alami.flagbar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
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
    /** Optional white frame behind the picture: none | circle | rounded. */
    var frame: String = "none"
        set(value) { field = value; requestLayout(); invalidate() }
    private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = Color.argb(60, 0, 0, 0)
    }
    private val inner = RectF()

    /** Hologram look: rainbow sheen + moving shine over the picture. */
    var holo: Boolean = false
        set(value) {
            field = value
            removeCallbacks(ticker)
            if ((animated || value) && isAttachedToWindow) post(ticker)
            invalidate()
        }
    var animated: Boolean = true
        set(value) {
            field = value
            removeCallbacks(ticker)
            if ((value || holo) && isAttachedToWindow) post(ticker)
            invalidate()
        }

    private var phase = 0f
    private var holoPhase = 0f
    private val holoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP) }
    private val hsv = FloatArray(3)
    private val ticker = object : Runnable {
        override fun run() {
            if (animated) phase = (phase + 0.015f) % 1f
            if (holo) holoPhase = (holoPhase + 0.008f) % 1f
            invalidate()
            if (animated || holo) postDelayed(this, 40)
        }
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val dst = RectF()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (animated || holo) post(ticker)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(ticker)
        super.onDetachedFromWindow()
    }

    private fun aspect(): Float {
        if (frame != "none") return 1f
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
        val bw = if (frame != "none") size else size * (bmp.width.toFloat() / bmp.height.coerceAtLeast(1))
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
        if (!holo) {
            drawPic(canvas, bmp)
        } else {
            val layer = canvas.saveLayer(dst, null)
            drawPic(canvas, bmp)
            // rainbow sheen that slides and shifts hue
            val n = 7
            val cols = IntArray(n) { i ->
                hsv[0] = ((i * 360f / (n - 1)) + holoPhase * 360f) % 360f
                hsv[1] = 0.55f; hsv[2] = 1f
                Color.HSVToColor(130, hsv)
            }
            val span = dst.width() * 1.6f
            val off = (sin(holoPhase * 2f * PI.toFloat()) * 0.5f) * dst.width()
            holoPaint.shader = LinearGradient(dst.left - span / 3f + off, dst.top, dst.left + span + off, dst.bottom,
                cols, null, Shader.TileMode.MIRROR)
            canvas.drawRect(dst, holoPaint)
            // fine diagonal lines like a foil sticker
            holoPaint.shader = null
            holoPaint.color = Color.argb(40, 255, 255, 255)
            holoPaint.strokeWidth = (dst.height() / 40f).coerceAtLeast(1f)
            var y = dst.top - dst.width()
            val step = (dst.height() / 9f).coerceAtLeast(3f)
            while (y < dst.bottom + dst.width()) {
                canvas.drawLine(dst.left, y, dst.right, y - dst.width() * 0.35f, holoPaint)
                y += step
            }
            // white shine sweeping across
            val sx = dst.left - dst.width() * 0.4f + (holoPhase * 2f % 1f) * dst.width() * 1.8f
            val bw = dst.width() * 0.28f
            holoPaint.shader = LinearGradient(sx - bw, 0f, sx + bw, 0f,
                intArrayOf(Color.TRANSPARENT, Color.argb(190, 255, 255, 255), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
            canvas.drawRect(dst, holoPaint)
            holoPaint.shader = null
            canvas.restoreToCount(layer)
        }
        canvas.restore()
    }

    private fun drawPic(canvas: Canvas, bmp: Bitmap) {
        if (frame == "none") {
            canvas.drawBitmap(bmp, null, dst, paint)
            return
        }
        val r = dst.width() / 2f
        edgePaint.strokeWidth = (dst.width() / 40f).coerceAtLeast(1f)
        if (frame == "circle") {
            canvas.drawCircle(dst.centerX(), dst.centerY(), r, framePaint)
            canvas.drawCircle(dst.centerX(), dst.centerY(), r - edgePaint.strokeWidth / 2f, edgePaint)
        } else {
            val cr = dst.width() * 0.22f
            canvas.drawRoundRect(dst, cr, cr, framePaint)
            canvas.drawRoundRect(dst, cr, cr, edgePaint)
        }
        // fit the whole picture inside the frame, keeping its shape
        val pad = if (frame == "circle") dst.width() * 0.2f else dst.width() * 0.12f
        val boxW = dst.width() - pad * 2f
        val ar = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
        val w: Float; val h: Float
        if (ar >= 1f) { w = boxW; h = boxW / ar } else { h = boxW; w = boxW * ar }
        inner.set(dst.centerX() - w / 2f, dst.centerY() - h / 2f, dst.centerX() + w / 2f, dst.centerY() + h / 2f)
        canvas.drawBitmap(bmp, null, inner, paint)
    }
}
