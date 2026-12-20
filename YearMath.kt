package com.example.yeardots

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** Where we are in the current "year" (a year starts on Jan 1 unless you picked another date). */
data class YearInfo(
    val start: LocalDate,
    val nextStart: LocalDate,
    val total: Int,
    /** 1 on the first day, up to total on the last. */
    val dayNumber: Int,
    val today: LocalDate,
) {
    val daysLeft: Int get() = total - dayNumber
    val percent: Int get() = (dayNumber * 100f / total).roundToInt()

    val label: String
        get() = if (start.monthValue == 1 && start.dayOfMonth == 1) {
            "${start.year}"
        } else {
            "${start.year} / ${nextStart.year}"
        }

    fun dateOf(index: Int): LocalDate = start.plusDays(index.toLong())
}

object YearMath {
    fun compute(startMonth: Int, startDay: Int, today: LocalDate = LocalDate.now()): YearInfo {
        fun anchor(year: Int): LocalDate {
            val ym = YearMonth.of(year, startMonth)
            return ym.atDay(minOf(startDay, ym.lengthOfMonth()))
        }
        var start = anchor(today.year)
        if (start.isAfter(today)) start = anchor(today.year - 1)
        val next = anchor(start.year + 1)
        val total = ChronoUnit.DAYS.between(start, next).toInt()
        val n = ChronoUnit.DAYS.between(start, today).toInt() + 1
        return YearInfo(start, next, total, n, today)
    }

    fun mainText(info: YearInfo, mode: Int): String = when (mode) {
        Prefs.LEFT_PERCENT -> "${info.percent}%"
        Prefs.LEFT_DAYS_LEFT -> "${info.daysLeft}"
        else -> "${info.dayNumber}"
    }

    fun subText(info: YearInfo, mode: Int): String = when (mode) {
        Prefs.LEFT_PERCENT -> "of the year"
        Prefs.LEFT_DAYS_LEFT -> if (info.daysLeft == 1) "day left" else "days left"
        else -> "of ${info.total} days"
    }
}
