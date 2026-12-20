package com.example.yeardots

import android.content.Context

/** The few settings the app lets you change. Stored on the phone. */
object Prefs {
    const val SHAPE_CIRCLE = 0
    const val SHAPE_ROUNDED = 1
    const val SHAPE_SQUARE = 2

    const val LEFT_DAY = 0
    const val LEFT_PERCENT = 1
    const val LEFT_DAYS_LEFT = 2

    val COLORS = intArrayOf(
        0xFF3B82F6.toInt(), // blue
        0xFF22D3EE.toInt(), // cyan
        0xFF34D399.toInt(), // green
        0xFFFACC15.toInt(), // yellow
        0xFFFB923C.toInt(), // orange
        0xFFF87171.toInt(), // red
        0xFFF472B6.toInt(), // pink
        0xFFA78BFA.toInt(), // purple
        0xFFE5E7EB.toInt(), // white
        0xFF94A3B8.toInt(), // grey
    )

    private fun sp(c: Context) = c.getSharedPreferences("yeardots", Context.MODE_PRIVATE)

    fun color(c: Context): Int = sp(c).getInt("color", COLORS[0])
    fun setColor(c: Context, v: Int) = sp(c).edit().putInt("color", v).apply()

    fun shape(c: Context): Int = sp(c).getInt("shape", SHAPE_CIRCLE)
    fun setShape(c: Context, v: Int) = sp(c).edit().putInt("shape", v).apply()

    fun leftMode(c: Context): Int = sp(c).getInt("left", LEFT_DAY)
    fun setLeftMode(c: Context, v: Int) = sp(c).edit().putInt("left", v).apply()

    fun startMonth(c: Context): Int = sp(c).getInt("startMonth", 1)
    fun startDay(c: Context): Int = sp(c).getInt("startDay", 1)
    fun setStart(c: Context, month: Int, day: Int) =
        sp(c).edit().putInt("startMonth", month).putInt("startDay", day).apply()

    fun info(c: Context): YearInfo = YearMath.compute(startMonth(c), startDay(c))
}
