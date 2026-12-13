package com.alami.flagbar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.net.Uri
import java.io.File

/** Turns a photo the user picked into a sticker (circle / heart / rounded square with a white edge). */
object PhotoSticker {
    private const val SIZE = 512

    fun file(ctx: Context) = File(ctx.filesDir, "photo_sticker.png")

    fun load(ctx: Context): Bitmap? {
        val f = file(ctx)
        return if (f.exists()) BitmapFactory.decodeFile(f.path) else null
    }

    /** Reads the picked image, crops it and saves the sticker. Run off the main thread. */
    fun make(ctx: Context, uri: Uri, shape: String): Boolean {
        val src = decodeSampled(ctx, uri) ?: return false
        val side = minOf(src.width, src.height)
        val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val photo = Bitmap.createScaledBitmap(square, SIZE, SIZE, true)

        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // soft shadow + white edge
        val edge = shapePath(shape, 8f, SIZE - 8f)
        p.color = Color.argb(70, 0, 0, 0)
        c.save(); c.translate(0f, 6f); c.drawPath(edge, p); c.restore()
        p.color = Color.WHITE
        c.drawPath(edge, p)

        // photo clipped to the inner shape
        val inner = shapePath(shape, 30f, SIZE - 30f)
        val layer = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val lc = Canvas(layer)
        val mp = Paint(Paint.ANTI_ALIAS_FLAG)
        lc.drawPath(inner, mp)
        mp.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        lc.drawBitmap(photo, 0f, 0f, mp)
        c.drawBitmap(layer, 0f, 0f, null)

        file(ctx).outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return true
    }

    private fun decodeSampled(ctx: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= SIZE) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun shapePath(shape: String, a: Float, b: Float): Path {
        val path = Path()
        val w = b - a
        when (shape) {
            "heart" -> {
                path.moveTo(a + w * 0.5f, a + w * 0.92f)
                path.cubicTo(a + w * 0.05f, a + w * 0.62f, a - w * 0.02f, a + w * 0.28f, a + w * 0.22f, a + w * 0.12f)
                path.cubicTo(a + w * 0.36f, a + w * 0.02f, a + w * 0.48f, a + w * 0.1f, a + w * 0.5f, a + w * 0.22f)
                path.cubicTo(a + w * 0.52f, a + w * 0.1f, a + w * 0.64f, a + w * 0.02f, a + w * 0.78f, a + w * 0.12f)
                path.cubicTo(a + w * 1.02f, a + w * 0.28f, a + w * 0.95f, a + w * 0.62f, a + w * 0.5f, a + w * 0.92f)
                path.close()
            }
            "rounded" -> path.addRoundRect(RectF(a, a, b, b), w * 0.22f, w * 0.22f, Path.Direction.CW)
            else -> path.addOval(RectF(a, a, b, b), Path.Direction.CW)
        }
        return path
    }
}
