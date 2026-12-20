package com.example.yeardots

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.sqrt

/** Paints the whole widget as one picture, laid out for whatever size it has. */
object WidgetPainter {

    private const val MAX_PIXELS = 450_000f
    private val GRAY = 0xFF8A8A94.toInt()

    private fun fit(paint: Paint, text: String, maxW: Float, start: Float, min: Float): Float {
        var s = start
        paint.textSize = s
        while (s > min && paint.measureText(text) > maxW) {
            s -= 1f
            paint.textSize = s
        }
        return s
    }

    fun paint(ctx: Context, wDp: Float, hDp: Float): Bitmap {
        var u = ctx.resources.displayMetrics.density
        val area = wDp * hDp * u * u
        if (area > MAX_PIXELS) u *= sqrt(MAX_PIXELS / area)
        val w = (wDp * u).toInt().coerceAtLeast(40)
        val h = (hDp * u).toInt().coerceAtLeast(40)

        val info = Prefs.info(ctx)
        val color = Prefs.color(ctx)
        val shape = Prefs.shape(ctx)
        val mode = Prefs.leftMode(ctx)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val pad = 14f * u
        val main = YearMath.mainText(info, mode)
        val sub = YearMath.subText(info, mode)

        val sideBySide = wDp >= 150f && wDp >= hDp * 1.25f
        val stacked = !sideBySide && hDp >= 120f && wDp >= 90f

        val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        mainPaint.color = 0xFFFFFFFF.toInt()
        mainPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        subPaint.color = GRAY
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        labelPaint.color = GRAY
        labelPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        labelPaint.letterSpacing = 0.08f

        when {
            sideBySide -> {
                val leftW = (w - 2f * pad) * 0.34f
                val gap = 12f * u
                val labelSize = 11f * u
                labelPaint.textSize = labelSize
                val mainSize = fit(mainPaint, main, leftW, minOf(46f * u, (h - 2f * pad) * 0.42f), 16f * u)
                val subSize = fit(subPaint, sub, leftW, 13f * u, 8f * u)

                val total = labelSize * 1.2f + 6f * u + mainSize * 1.0f + 4f * u + subSize * 1.2f
                val y0 = (h - total) / 2f
                c.drawText(info.label, pad, y0 + labelSize, labelPaint)
                val yMain = y0 + labelSize * 1.2f + 6f * u
                c.drawText(main, pad, yMain + mainSize * 0.8f, mainPaint)
                c.drawText(sub, pad, yMain + mainSize + 4f * u + subSize * 0.9f, subPaint)

                DotRenderer.drawGrid(c, pad + leftW + gap, pad, w - 2f * pad - leftW - gap, h - 2f * pad, info, color, shape)
            }
            stacked -> {
                val mainSize = minOf(34f * u, maxOf(18f * u, h * 0.2f))
                mainPaint.textSize = mainSize
                val mainW = mainPaint.measureText(main)
                val subSize = fit(subPaint, sub, w - 2f * pad - mainW - 8f * u, 13f * u, 8f * u)
                val base = pad + mainSize * 0.8f
                c.drawText(main, pad, base, mainPaint)
                subPaint.textSize = subSize
                c.drawText(sub, pad + mainW + 8f * u, base, subPaint)

                val top = pad + mainSize + 8f * u
                DotRenderer.drawGrid(c, pad, top, w - 2f * pad, h - pad - top, info, color, shape)
            }
            else -> {
                DotRenderer.drawGrid(c, pad, pad, w - 2f * pad, h - 2f * pad, info, color, shape)
            }
        }
        return bmp
    }
}
