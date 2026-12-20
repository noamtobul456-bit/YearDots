package com.example.yeardots

import android.graphics.Canvas
import android.graphics.Paint

/** Draws dots. The widget and the app use the same code, so they always look alike. */
object DotRenderer {
    val UNLIT = 0xFF2A2A31.toInt()
    val RING = 0xFFFFFFFF.toInt()

    fun drawShape(c: Canvas, cx: Float, cy: Float, d: Float, shape: Int, p: Paint) {
        val r = d / 2f
        when (shape) {
            Prefs.SHAPE_CIRCLE -> c.drawCircle(cx, cy, r, p)
            Prefs.SHAPE_ROUNDED -> c.drawRoundRect(cx - r, cy - r, cx + r, cy + r, r * 0.55f, r * 0.55f, p)
            else -> c.drawRoundRect(cx - r, cy - r, cx + r, cy + r, r * 0.12f, r * 0.12f, p)
        }
    }

    /** Picks the column count that makes the dots as big as possible inside w x h. */
    fun bestGrid(n: Int, w: Float, h: Float): Triple<Int, Int, Float> {
        var bestCols = 1
        var bestCell = 0f
        for (cols in 1..n) {
            val rows = (n + cols - 1) / cols
            val cell = minOf(w / cols, h / rows)
            if (cell > bestCell) {
                bestCell = cell
                bestCols = cols
            }
        }
        return Triple(bestCols, (n + bestCols - 1) / bestCols, bestCell)
    }

    /** All the year's dots in one grid, centred inside the given box. */
    fun drawGrid(
        c: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        info: YearInfo,
        color: Int,
        shape: Int,
    ) {
        if (w <= 4f || h <= 4f) return
        val (cols, rows, cell) = bestGrid(info.total, w, h)
        val offX = x + (w - cols * cell) / 2f
        val offY = y + (h - rows * cell) / 2f
        val d = cell * 0.64f

        val lit = Paint(Paint.ANTI_ALIAS_FLAG)
        lit.color = color
        val dark = Paint(Paint.ANTI_ALIAS_FLAG)
        dark.color = UNLIT
        val ring = Paint(Paint.ANTI_ALIAS_FLAG)
        ring.style = Paint.Style.STROKE
        ring.color = RING
        ring.strokeWidth = maxOf(1f, cell * 0.07f)

        for (i in 0 until info.total) {
            val cx = offX + (i % cols) * cell + cell / 2f
            val cy = offY + (i / cols) * cell + cell / 2f
            drawShape(c, cx, cy, d, shape, if (i < info.dayNumber) lit else dark)
            if (i == info.dayNumber - 1) drawShape(c, cx, cy, d + cell * 0.2f, shape, ring)
        }
    }
}
