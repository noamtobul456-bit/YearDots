package com.example.yeardots

import android.app.Activity
import android.app.DatePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var scroll: ScrollView
    private lateinit var content: LinearLayout
    private var selectedIndex = -1
    private var lastStart: LocalDate? = null
    private var selectedText: TextView? = null

    private val gray = 0xFF8A8A94.toInt()
    private val card = 0xFF121216.toInt()

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(Color.BLACK))

        scroll = ScrollView(this)
        scroll.setBackgroundColor(Color.BLACK)
        scroll.isVerticalScrollBarEnabled = false
        scroll.clipToPadding = false
        content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(18), dp(16), dp(18), dp(40))
        scroll.addView(content, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        scroll.setOnApplyWindowInsetsListener { v, insets ->
            val b = insets.getInsets(WindowInsets.Type.systemBars())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }
        setContentView(scroll)
        build()
    }

    override fun onResume() {
        super.onResume()
        build()
        YearDotsProvider.updateAll(this)
        YearDotsProvider.scheduleMidnight(this)
    }

    // ---------------------------------------------------------------- small view helpers

    private fun lp(top: Int = 0, bottom: Int = 0): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.topMargin = dp(top)
        p.bottomMargin = dp(bottom)
        return p
    }

    private fun text(s: String, sp: Float, color: Int, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = s
        t.textSize = sp
        t.setTextColor(color)
        if (bold) t.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        return t
    }

    private fun rounded(fill: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 0): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(fill)
        g.cornerRadius = dp(radiusDp).toFloat()
        if (strokeDp > 0) g.setStroke(dp(strokeDp), strokeColor)
        return g
    }

    private fun heading(s: String): TextView {
        val t = text(s.uppercase(Locale.getDefault()), 12f, gray, true)
        t.letterSpacing = 0.08f
        return t
    }

    private fun statCard(label: String, value: String): LinearLayout {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.background = rounded(card, 16)
        box.setPadding(dp(14), dp(12), dp(14), dp(12))
        box.addView(text(value, 24f, Color.WHITE, true))
        box.addView(text(label, 12f, gray))
        return box
    }

    private fun statRow(a: LinearLayout, b: LinearLayout): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val la = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        la.rightMargin = dp(5)
        val lb = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lb.leftMargin = dp(5)
        row.addView(a, la)
        row.addView(b, lb)
        return row
    }

    private fun chip(label: String, selected: Boolean, accent: Int, onClick: () -> Unit): TextView {
        val t = text(label, 14f, Color.WHITE, selected)
        t.gravity = Gravity.CENTER
        t.setPadding(dp(10), dp(12), dp(10), dp(12))
        t.background = if (selected) {
            rounded((accent and 0x00FFFFFF) or 0x33000000, 12, accent, 2)
        } else {
            rounded(card, 12, 0xFF26262C.toInt(), 1)
        }
        t.setOnClickListener { onClick() }
        return t
    }

    private fun chipRow(options: List<String>, current: Int, accent: Int, onPick: (Int) -> Unit): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        for ((i, name) in options.withIndex()) {
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            if (i > 0) lp.leftMargin = dp(8)
            row.addView(chip(name, i == current, accent) { onPick(i) }, lp)
        }
        return row
    }

    private fun colorRows(accent: Int): LinearLayout {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        val per = 5
        var i = 0
        while (i < Prefs.COLORS.size) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            for (j in i until minOf(i + per, Prefs.COLORS.size)) {
                val c = Prefs.COLORS[j]
                val dot = View(this)
                dot.background = if (c == accent) {
                    GradientDrawable().apply {
                        setShape(GradientDrawable.OVAL)
                        setColor(c)
                        setStroke(dp(3), Color.WHITE)
                    }
                } else {
                    GradientDrawable().apply {
                        setShape(GradientDrawable.OVAL)
                        setColor(c)
                    }
                }
                dot.setOnClickListener {
                    Prefs.setColor(this, c)
                    refresh()
                }
                val size = LinearLayout.LayoutParams(dp(40), dp(40))
                size.rightMargin = dp(12)
                size.bottomMargin = dp(10)
                row.addView(dot, size)
            }
            col.addView(row)
            i += per
        }
        return col
    }

    /** Rebuilds the screen but keeps the scroll position, and updates the home-screen widgets. */
    private fun refresh() {
        val y = scroll.scrollY
        build()
        scroll.post { scroll.scrollTo(0, y) }
        YearDotsProvider.updateAll(this)
    }

    // ---------------------------------------------------------------- the screen

    private fun build() {
        content.removeAllViews()
        selectedText = null
        val info = Prefs.info(this)
        val accent = Prefs.color(this)
        val shape = Prefs.shape(this)

        if (lastStart != info.start || selectedIndex !in 0 until info.total) {
            selectedIndex = info.dayNumber - 1
            lastStart = info.start
        }

        // header
        content.addView(text(info.label, 14f, gray, true))
        content.addView(text("Day ${info.dayNumber}", 46f, Color.WHITE, true))
        content.addView(text("of ${info.total} days  ·  ${info.daysLeft} left", 15f, gray))
        content.addView(BarView(this, info.dayNumber.toFloat() / info.total, accent), lp(14).apply { height = dp(6) })

        // tapped day
        val sel = text("", 15f, Color.WHITE, true)
        selectedText = sel
        content.addView(sel, lp(22, 10))
        updateSelectedText(info)

        // the big dots view
        val months = MonthsView(this)
        months.setData(info, accent, shape, selectedIndex)
        months.onSelect = {
            selectedIndex = it
            updateSelectedText(info)
        }
        content.addView(months, lp(0, 12))

        // stats
        content.addView(heading("Stats"), lp(10, 10))
        val weeksLeft = (info.daysLeft + 6) / 7
        content.addView(statRow(statCard("Days passed", "${info.dayNumber}"), statCard("Days left", "${info.daysLeft}")))
        content.addView(
            statRow(statCard("Completed", "${info.percent}%"), statCard("Weeks left", "$weeksLeft")),
            lp(10),
        )

        // customize
        content.addView(heading("Customize"), lp(28, 12))
        content.addView(text("Dot color", 14f, Color.WHITE), lp(0, 10))
        content.addView(colorRows(accent))

        content.addView(text("Dot shape", 14f, Color.WHITE), lp(8, 10))
        content.addView(
            chipRow(listOf("Circle", "Rounded", "Square"), shape, accent) {
                Prefs.setShape(this, it)
                refresh()
            },
        )

        content.addView(text("Left side of the widget", 14f, Color.WHITE), lp(22, 10))
        content.addView(
            chipRow(listOf("Day count", "Percent", "Days left"), Prefs.leftMode(this), accent) {
                Prefs.setLeftMode(this, it)
                refresh()
            },
        )

        content.addView(text("Year starts on", 14f, Color.WHITE), lp(22, 10))
        val startLabel = LocalDate.of(2000, Prefs.startMonth(this), Prefs.startDay(this))
            .format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))
        val startRow = LinearLayout(this)
        startRow.orientation = LinearLayout.HORIZONTAL
        val l1 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        val l2 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        l2.leftMargin = dp(8)
        startRow.addView(chip(startLabel + "  (change)", false, accent) { pickStartDate() }, l1)
        startRow.addView(chip("Reset to 1 Jan", false, accent) {
            Prefs.setStart(this, 1, 1)
            refresh()
        }, l2)
        content.addView(startRow)

        // add widget
        val add = text("Add widget to home screen", 15f, Color.BLACK, true)
        add.gravity = Gravity.CENTER
        add.setPadding(dp(16), dp(14), dp(16), dp(14))
        add.background = rounded(accent, 14)
        add.setOnClickListener { pinWidget() }
        content.addView(add, lp(32))
        content.addView(
            text("Or long-press your home screen, tap Widgets, and look for Year Dots.", 12f, gray),
            lp(10),
        )
    }

    private fun updateSelectedText(info: YearInfo) {
        val date = info.dateOf(selectedIndex)
        val fmt = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())
        val extra = when {
            selectedIndex == info.dayNumber - 1 -> "  ·  Today"
            selectedIndex > info.dayNumber - 1 -> "  ·  in ${selectedIndex - (info.dayNumber - 1)} days"
            else -> ""
        }
        selectedText?.text = date.format(fmt) + "  ·  Day ${selectedIndex + 1}" + extra
    }

    private fun pickStartDate() {
        val today = LocalDate.now()
        val listener = DatePickerDialog.OnDateSetListener { _, _, month, day ->
            Prefs.setStart(this, month + 1, day)
            refresh()
        }
        DatePickerDialog(this, listener, today.year, Prefs.startMonth(this) - 1, Prefs.startDay(this)).show()
    }

    private fun pinWidget() {
        val mgr = getSystemService(AppWidgetManager::class.java)
        if (mgr != null && mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(ComponentName(this, YearDotsProvider::class.java), null, null)
        } else {
            Toast.makeText(this, "Long-press your home screen, then tap Widgets.", Toast.LENGTH_LONG).show()
        }
    }

    /** A thin rounded progress bar. */
    private class BarView(context: android.content.Context, private val fraction: Float, private val color: Int) :
        View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            val r = height / 2f
            paint.color = 0xFF26262C.toInt()
            canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), r, r, paint)
            paint.color = color
            canvas.drawRoundRect(RectF(0f, 0f, width * fraction.coerceIn(0f, 1f), height.toFloat()), r, r, paint)
        }
    }
}
