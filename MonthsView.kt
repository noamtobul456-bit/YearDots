package com.example.yeardots

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import java.time.format.TextStyle
import java.util.Locale

/** The big view: every month as a little calendar of dots. Tap a dot to pick that day. */
class MonthsView(context: Context) : View(context) {

    private class Block(val title: String, val firstIndex: Int, val offset: Int, val count: Int)

    private var info: YearInfo? = null
    private var color = Prefs.COLORS[0]
    private var shape = Prefs.SHAPE_CIRCLE
    var picked = -1
    var onSelect: ((Int) -> Unit)? = null

    private val blocks = ArrayList<Block>()
    private var dotX = FloatArray(0)
    private var dotY = FloatArray(0)
    private var cell = 0f
    private val d = resources.displayMetrics.density

    private val lit = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dark = Paint(Paint.ANTI_ALIAS_FLAG)
    private val today = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pick = Paint(Paint.ANTI_ALIAS_FLAG)
    private val title = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        dark.color = DotRenderer.UNLIT
        today.style = Paint.Style.STROKE
        today.color = DotRenderer.RING
        pick.style = Paint.Style.STROKE
        pick.color = 0xFFFFFFFF.toInt()
        title.color = 0xFF8A8A94.toInt()
        title.textSize = 12f * d
        title.isFakeBoldText = true
    }

    fun setData(info: YearInfo, color: Int, shape: Int, picked: Int) {
        this.info = info
        this.color = color
        this.shape = shape
        this.picked = picked
        lit.color = color
        buildBlocks(info)
        requestLayout()
        invalidate()
    }

    private fun buildBlocks(info: YearInfo) {
        blocks.clear()
        val twoYears = info.start.year != info.nextStart.minusDays(1).year
        var firstIdx = 0
        var key = -1
        var offset = 0
        var name = ""
        for (i in 0 until info.total) {
            val date = info.dateOf(i)
            val k = date.year * 12 + date.monthValue
            if (k != key) {
                if (key != -1) blocks.add(Block(name, firstIdx, offset, i - firstIdx))
                key = k
                firstIdx = i
                offset = date.dayOfWeek.value - 1
                name = date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()) +
                    if (twoYears) " ’" + (date.year % 100).toString().padStart(2, '0') else ""
            }
        }
        blocks.add(Block(name, firstIdx, offset, info.total - firstIdx))
        dotX = FloatArray(info.total)
        dotY = FloatArray(info.total)
    }

    private fun layoutBlocks(width: Int): Int {
        val perRow = 3
        val gap = 14f * d
        val titleH = 24f * d
        val blockW = (width - (perRow - 1) * gap) / perRow
        cell = blockW / 7f

        var y = 0f
        var i = 0
        while (i < blocks.size) {
            val rowBlocks = blocks.subList(i, minOf(i + perRow, blocks.size))
            var maxRows = 1
            for ((col, b) in rowBlocks.withIndex()) {
                val rows = (b.offset + b.count + 6) / 7
                if (rows > maxRows) maxRows = rows
                val x = col * (blockW + gap)
                for (k in 0 until b.count) {
                    val pos = b.offset + k
                    dotX[b.firstIndex + k] = x + (pos % 7) * cell + cell / 2f
                    dotY[b.firstIndex + k] = y + titleH + (pos / 7) * cell + cell / 2f
                }
            }
            y += titleH + maxRows * cell + gap
            i += perRow
        }
        return y.toInt()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = if (info == null) 0 else layoutBlocks(w)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        val inf = info ?: return
        val perRow = 3
        val gap = 14f * d
        val blockW = (width - (perRow - 1) * gap) / perRow
        val dia = cell * 0.66f
        today.strokeWidth = maxOf(1f, cell * 0.08f)
        pick.strokeWidth = maxOf(1.5f, cell * 0.1f)

        for ((bi, b) in blocks.withIndex()) {
            val col = bi % perRow
            // title sits just above the first dot row of the block
            val titleY = dotY[b.firstIndex] - (b.offset / 7) * cell - cell / 2f - 8f * d
            canvas.drawText(b.title, col * (blockW + gap), titleY, title)
            for (k in 0 until b.count) {
                val idx = b.firstIndex + k
                DotRenderer.drawShape(canvas, dotX[idx], dotY[idx], dia, shape, if (idx < inf.dayNumber) lit else dark)
                if (idx == inf.dayNumber - 1) DotRenderer.drawShape(canvas, dotX[idx], dotY[idx], dia + cell * 0.22f, shape, today)
                if (idx == picked) DotRenderer.drawShape(canvas, dotX[idx], dotY[idx], dia + cell * 0.34f, shape, pick)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val inf = info ?: return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> return true
            MotionEvent.ACTION_UP -> {
                var best = -1
                var bestDist = cell * cell * 0.5f
                for (i in 0 until inf.total) {
                    val dx = dotX[i] - event.x
                    val dy = dotY[i] - event.y
                    val dist = dx * dx + dy * dy
                    if (dist < bestDist) {
                        bestDist = dist
                        best = i
                    }
                }
                if (best >= 0) {
                    picked = best
                    invalidate()
                    onSelect?.invoke(best)
                    performClick()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean = super.performClick()
}
