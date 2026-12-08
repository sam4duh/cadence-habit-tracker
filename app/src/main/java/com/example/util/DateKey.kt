package com.example.util

import java.util.Calendar
import java.util.Locale

data class DateKey(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<DateKey> {

    val iso: String
        get() = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    /** ISO day of week: 1 = Monday .. 7 = Sunday */
    val isoDayOfWeek: Int
        get() {
            val cal = toCalendar()
            return when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                Calendar.SATURDAY -> 6
                Calendar.SUNDAY -> 7
                else -> 1
            }
        }

    fun toCalendar(): Calendar = Calendar.getInstance(Locale.US).apply {
        clear()
        set(year, month - 1, day, 12, 0, 0)
    }

    fun plusDays(days: Int): DateKey {
        val cal = toCalendar()
        cal.add(Calendar.DAY_OF_MONTH, days)
        return fromCalendar(cal)
    }

    fun minusDays(days: Int): DateKey = plusDays(-days)

    fun shortLabel(): String {
        val m = MONTH_SHORT[month - 1]
        return "$m $day"
    }

    fun fullLabel(): String {
        val dow = DOW_SHORT[isoDayOfWeek - 1]
        val m = MONTH_SHORT[month - 1]
        return "$dow, $m $day, $year"
    }

    fun monthYearLabel(): String = "${MONTH_FULL[month - 1]} $year"

    override fun compareTo(other: DateKey): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    companion object {
        val MONTH_SHORT = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val MONTH_FULL = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
        val DOW_SHORT = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val DOW_SINGLE = listOf("M", "T", "W", "T", "F", "S", "S")

        fun today(): DateKey = fromCalendar(Calendar.getInstance())

        fun fromCalendar(cal: Calendar): DateKey = DateKey(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )

        fun parse(iso: String): DateKey? {
            if (iso.length != 10 || iso[4] != '-' || iso[7] != '-') return null
            val y = iso.substring(0, 4).toIntOrNull() ?: return null
            val m = iso.substring(5, 7).toIntOrNull() ?: return null
            val d = iso.substring(8, 10).toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..31) return null
            return DateKey(y, m, d)
        }

        fun daysInMonth(year: Int, month: Int): Int {
            val cal = Calendar.getInstance(Locale.US).apply {
                clear()
                set(year, month - 1, 1)
            }
            return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }

        fun firstDayOfMonth(year: Int, month: Int): DateKey = DateKey(year, month, 1)

        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun daysInYear(year: Int): Int = if (isLeapYear(year)) 366 else 365

        fun daysBetween(start: DateKey, end: DateKey): Int {
            val msPerDay = 86_400_000L
            val diff = end.toCalendar().timeInMillis - start.toCalendar().timeInMillis
            return (diff / msPerDay).toInt()
        }
    }
}
