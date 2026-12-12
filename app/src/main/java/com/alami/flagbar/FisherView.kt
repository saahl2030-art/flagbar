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
import kotlin.math.sin

/**
 * A little fisherman sitting on a rock, whose fishing line is hooked to a battery.
 * Energy dots travel up the line (he "pulls" the energy). While charging they flow back down.
 * Drawn in a virtual 100 x 40 unit box and scaled to the view height.
 */
class FisherView(context: Context) : View(context) {

    var heightPx: Int = 60
        set(value) { field = value; requestLayout(); invalidate() }

    var level: Int = 80
        set(value) { field = value.coerceIn(0, 100); invalidate() }

    var charging: Boolean = false
        set(value) { field = value; invalidate() }

    var animated: Boolean = true
        set(value) {
            field = value
            removeCallbacks(ticker)
            if (value && isAttachedToWindow) post(ticker)
            invalidate()
        }

    /** true = man sits on top of the phone's real battery icon (no drawn battery). */
    var sitMode: Boolean = true
        set(value) { field = value; requestLayout(); invalidate() }

    /** Draw a sample battery under him (only for the in-app preview). */
    var previewBattery: Boolean = false
        set(value) { field = value; invalidate() }

    private var phase = 0f
    private val ticker = object : Runnable {
        override fun run() {
            phase = (phase + 0.02f) % 1f
            invalidate()
            if (animated) postDelayed(this, 40)
        }
    }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = 7.5f
    }
    private val path = Path()
    private val r = RectF()

    private val skin = Color.parseColor("#F1C27D")
    private val shirt = Color.parseColor("#2E86DE")
    private val pants = Color.parseColor("#34495E")
    private val hat = Color.parseColor("#7D8B3A")
    private val rod = Color.parseColor("#8B5A2B")
    private val rock = Color.parseColor("#8E8E93")
    private val energy = Color.parseColor("#FFD60A")

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (animated) post(ticker)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(ticker)
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val ratio = if (sitMode) 1.0f else 2.5f
        setMeasuredDimension((heightPx * ratio).toInt(), heightPx)
    }

    override fun onDraw(canvas: Canvas) {
        if (height <= 0) return
        val s = height / 40f
        canvas.save()
        canvas.scale(s, s)

        val tug = if (animated) sin(phase * 2f * PI.toFloat()) else 0f

        if (sitMode) {
            drawSitting(canvas, tug)
            canvas.restore()
            return
        }

        drawRock(canvas)
        drawMan(canvas, tug)

        // Battery (bobs up a little when he tugs)
        val dy = if (tug > 0) tug * 1.5f else 0f
        drawBattery(canvas, dy)

        // Fishing line: rod tip -> hook on top of battery
        val tipX = 58f; val tipY = 4f
        val hookX = 81f; val hookY = 22f - dy
        val cX = 72f; val cY = 10f + (1f - tug) * 2.5f
        line.color = Color.parseColor("#DDFFFFFF")
        line.strokeWidth = 0.7f
        path.reset()
        path.moveTo(tipX, tipY)
        path.quadTo(cX, cY, hookX, hookY - 1.5f)
        canvas.drawPath(path, line)
        // small hook
        line.color = Color.parseColor("#B0B0B0")
        line.strokeWidth = 0.8f
        r.set(hookX - 1.5f, hookY - 3f, hookX + 1.5f, hookY)
        canvas.drawArc(r, 270f, 270f, false, line)

        // Energy dots travelling along the line
        p.style = Paint.Style.FILL
        for (k in 0 until 3) {
            val t = (phase + k / 3f) % 1f
            val u = if (charging) t else 1f - t   // 0 = rod tip, 1 = battery
            val x = quad(tipX, cX, hookX, u)
            val y = quad(tipY, cY, hookY - 1.5f, u)
            p.color = Color.argb(90, 255, 214, 10)
            canvas.drawCircle(x, y, 2.2f, p)
            p.color = energy
            canvas.drawCircle(x, y, 1.2f, p)
        }

        canvas.restore()
    }

    /** Sitting on top of the phone's battery icon. Virtual box 40 x 40, battery top at y = 26. */
    private fun drawSitting(c: Canvas, tug: Float) {
        val lean = if (tug > 0) tug * 1.0f else 0f

        if (previewBattery) {
            p.style = Paint.Style.FILL
            p.color = Color.parseColor("#34C759")
            r.set(2.2f, 27.2f, 2.2f + 26.6f * (level / 100f), 36.8f)
            c.drawRoundRect(r, 1.5f, 1.5f, p)
            line.color = Color.parseColor("#EEEEEE")
            line.strokeWidth = 1f
            r.set(1f, 26f, 30f, 38f)
            c.drawRoundRect(r, 2.5f, 2.5f, line)
            p.color = Color.parseColor("#EEEEEE")
            r.set(30.5f, 29.5f, 32.5f, 34.5f)
            c.drawRoundRect(r, 0.8f, 0.8f, p)
        }

        // legs (sitting, knees up)
        line.color = pants
        line.strokeWidth = 3.2f
        path.reset()
        path.moveTo(8f, 26f)
        path.lineTo(15f, 23.2f)
        path.lineTo(18f, 25.8f)
        c.drawPath(path, line)

        // torso
        line.color = shirt
        line.strokeWidth = 5f
        c.drawLine(8f, 25f, 9.5f - lean, 17f, line)

        // head + eye
        p.style = Paint.Style.FILL
        p.color = skin
        c.drawCircle(10.5f - lean, 12.5f, 3.6f, p)
        p.color = Color.parseColor("#222222")
        c.drawCircle(12.3f - lean, 12.5f, 0.5f, p)

        // bucket hat
        p.color = hat
        r.set(7.3f - lean, 6.8f, 13.7f - lean, 11f)
        c.drawRoundRect(r, 1.8f, 1.8f, p)
        r.set(5.6f - lean, 10f, 15.4f - lean, 12.2f)
        c.drawOval(r, p)

        // rod
        line.color = rod
        line.strokeWidth = 1.1f
        c.drawLine(13f, 24f, 34f, 4f, line)

        // arm + hand
        line.color = shirt
        line.strokeWidth = 2.6f
        c.drawLine(9.5f - lean, 18f, 16f, 19.5f, line)
        p.color = skin
        c.drawCircle(16f, 19.5f, 1.4f, p)

        // line from rod tip down to the battery terminal (right end of the battery)
        val tipX = 34f; val tipY = 4f
        val dy = if (tug > 0) tug * 1.2f else 0f
        val hookX = 34.5f; val hookY = 32f - dy
        val cX = 37f; val cY = 16f + (1f - tug) * 2f
        line.color = Color.parseColor("#DDFFFFFF")
        line.strokeWidth = 0.6f
        path.reset()
        path.moveTo(tipX, tipY)
        path.quadTo(cX, cY, hookX, hookY - 1.2f)
        c.drawPath(path, line)
        line.color = Color.parseColor("#B0B0B0")
        line.strokeWidth = 0.7f
        r.set(hookX - 1.2f, hookY - 2.4f, hookX + 1.2f, hookY)
        c.drawArc(r, 270f, 270f, false, line)

        // energy dots: up the line (pulling), down while charging
        p.style = Paint.Style.FILL
        for (k in 0 until 3) {
            val t = (phase + k / 3f) % 1f
            val u = if (charging) t else 1f - t
            val x = quad(tipX, cX, hookX, u)
            val y = quad(tipY, cY, hookY - 1.2f, u)
            p.color = Color.argb(90, 255, 214, 10)
            c.drawCircle(x, y, 1.9f, p)
            p.color = energy
            c.drawCircle(x, y, 1.0f, p)
        }
    }

    private fun quad(a: Float, b: Float, c: Float, t: Float): Float {
        val m = 1f - t
        return m * m * a + 2f * m * t * b + t * t * c
    }

    private fun drawRock(c: Canvas) {
        p.style = Paint.Style.FILL
        p.color = rock
        r.set(5f, 32f, 28f, 40f)
        c.drawOval(r, p)
    }

    private fun drawMan(c: Canvas, tug: Float) {
        val lean = if (tug > 0) tug * 1.2f else 0f   // leans back when pulling

        // legs
        line.color = pants
        line.strokeWidth = 4f
        path.reset()
        path.moveTo(16f, 32f)
        path.lineTo(24f, 30f)
        path.lineTo(25.5f, 37.5f)
        c.drawPath(path, line)

        // torso
        line.color = shirt
        line.strokeWidth = 6f
        c.drawLine(16f, 31f, 18f - lean, 22f, line)

        // head
        p.style = Paint.Style.FILL
        p.color = skin
        c.drawCircle(19f - lean, 16f, 4.2f, p)
        // eye
        p.color = Color.parseColor("#222222")
        c.drawCircle(21f - lean, 16f, 0.6f, p)

        // bucket hat
        p.color = hat
        r.set(15.5f - lean, 9.5f, 22.5f - lean, 14.5f)
        c.drawRoundRect(r, 2f, 2f, p)
        r.set(13.5f - lean, 13f, 24.5f - lean, 15.5f)
        c.drawOval(r, p)

        // rod (behind arms)
        line.color = rod
        line.strokeWidth = 1.3f
        c.drawLine(23f, 29f, 58f, 4f, line)

        // arms
        line.color = shirt
        line.strokeWidth = 3f
        c.drawLine(18f - lean, 23f, 27f, 24.5f, line)

        // hands
        p.color = skin
        c.drawCircle(27f, 24.5f, 1.7f, p)
    }

    private fun drawBattery(c: Canvas, dy: Float) {
        val left = 68f; val top = 22f - dy; val right = 94f; val bottom = 36f - dy

        // body background
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#55000000")
        r.set(left, top, right, bottom)
        c.drawRoundRect(r, 2.5f, 2.5f, p)

        // level fill
        p.color = when {
            charging -> Color.parseColor("#34C759")
            level > 50 -> Color.parseColor("#34C759")
            level > 20 -> Color.parseColor("#FF9F0A")
            else -> Color.parseColor("#FF3B30")
        }
        val inner = 1.4f
        val fillW = (right - left - inner * 2) * (level / 100f)
        r.set(left + inner, top + inner, left + inner + fillW, bottom - inner)
        c.drawRoundRect(r, 1.5f, 1.5f, p)

        // outline
        line.color = Color.parseColor("#EEEEEE")
        line.strokeWidth = 1f
        r.set(left, top, right, bottom)
        c.drawRoundRect(r, 2.5f, 2.5f, line)

        // nub
        p.color = Color.parseColor("#EEEEEE")
        r.set(right + 0.5f, top + 4f, right + 2.5f, bottom - 4f)
        c.drawRoundRect(r, 0.8f, 0.8f, p)

        // percentage text
        val label = if (charging) "⚡$level" else "$level"
        val ty = (top + bottom) / 2f + 2.7f
        text.style = Paint.Style.STROKE
        text.strokeWidth = 1.4f
        text.color = Color.parseColor("#AA000000")
        c.drawText(label, (left + right) / 2f, ty, text)
        text.style = Paint.Style.FILL
        text.color = Color.WHITE
        c.drawText(label, (left + right) / 2f, ty, text)
    }
}
