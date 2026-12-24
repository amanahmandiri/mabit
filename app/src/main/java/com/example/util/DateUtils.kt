package com.example.util

/**
 * Pure Gregorian calendar date utilities backed by Howard Hinnant's exact civil/epoch-day
 * algorithms. Zero dependency on java.time so it runs identically on Android API 24+.
 *
 * dayOfWeek follows ISO-8601: 1 = Monday (Senin) ... 5 = Friday (Jumat) ... 7 = Sunday (Minggu).
 */
data class SimpleDate(val year: Int, val month: Int, val day: Int) : Comparable<SimpleDate> {

    fun toEpochDay(): Long = DateUtils.daysFromCivil(year, month, day)

    /** 1 = Senin ... 5 = Jumat, 6 = Sabtu, 7 = Minggu */
    val dayOfWeek: Int
        get() {
            val epoch = toEpochDay()
            // 1970-01-01 was Thursday (4)
            return (((epoch + 3L) % 7L + 7L) % 7L).toInt() + 1
        }

    fun plusDays(days: Long): SimpleDate = DateUtils.civilFromDays(toEpochDay() + days)

    override fun compareTo(other: SimpleDate): Int =
        this.toEpochDay().compareTo(other.toEpochDay())

    fun formatShortId(): String = "$day ${DateUtils.monthShortName(month)} $year"

    fun formatFullId(): String = "${DateUtils.dayName(dayOfWeek)}, $day ${DateUtils.monthShortName(month)} $year"

    fun formatDayMonthId(): String = "$day ${DateUtils.monthShortName(month)}"
}

data class SimpleYearMonth(val year: Int, val month: Int) : Comparable<SimpleYearMonth> {
    fun plusMonths(delta: Int): SimpleYearMonth {
        val total = year * 12 + (month - 1) + delta
        val newYear = Math.floorDiv(total, 12)
        val newMonth = Math.floorMod(total, 12) + 1
        return SimpleYearMonth(newYear, newMonth)
    }

    fun firstDay(): SimpleDate = SimpleDate(year, month, 1)

    fun lengthOfMonth(): Int = DateUtils.daysInMonth(year, month)

    fun formatTitleId(): String = "${DateUtils.monthFullName(month)} $year"

    override fun compareTo(other: SimpleYearMonth): Int {
        val yc = year.compareTo(other.year)
        return if (yc != 0) yc else month.compareTo(other.month)
    }
}

object DateUtils {
    private val MONTH_FULL_ID = arrayOf(
        "", "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    private val MONTH_SHORT_ID = arrayOf(
        "", "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )
    private val DAY_FULL_ID = arrayOf(
        "", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"
    )
    val DAY_INITIALS_MONDAY_FIRST = listOf("S", "S", "R", "K", "J", "S", "M")

    fun monthFullName(month: Int): String = MONTH_FULL_ID.getOrElse(month) { "" }
    fun monthShortName(month: Int): String = MONTH_SHORT_ID.getOrElse(month) { "" }
    fun dayName(isoDow: Int): String = DAY_FULL_ID.getOrElse(isoDow) { "" }

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }

    /** Exact epoch day (1970-01-01 = 0). */
    fun daysFromCivil(y: Int, m: Int, d: Int): Long {
        val adjY = y - if (m <= 2) 1 else 0
        val era = (if (adjY >= 0) adjY else adjY - 399) / 400
        val yoe = adjY - era * 400
        val doy = (153 * (m + if (m > 2) -3 else 9) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era.toLong() * 146097L + doe.toLong() - 719468L
    }

    fun civilFromDays(z: Long): SimpleDate {
        val zAdj = z + 719468L
        val era = (if (zAdj >= 0) zAdj else zAdj - 146096L) / 146097L
        val doe = zAdj - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = mp + if (mp < 10L) 3L else -9L
        val finalY = y + if (m <= 2L) 1L else 0L
        return SimpleDate(finalY.toInt(), m.toInt(), d.toInt())
    }

    fun formatDateRangeId(startEpochDay: Long, endEpochDay: Long): String {
        val start = civilFromDays(startEpochDay)
        val end = civilFromDays(endEpochDay)
        return if (start.year == end.year && start.month == end.month) {
            "${start.day}–${end.day} ${monthShortName(start.month)} ${start.year}"
        } else if (start.year == end.year) {
            "${start.day} ${monthShortName(start.month)} – ${end.day} ${monthShortName(end.month)} ${start.year}"
        } else {
            "${start.formatShortId()} – ${end.formatShortId()}"
        }
    }

    /** Builds Monday-first calendar grid cells (multiples of 7, typically 35 or 42). */
    fun buildMonthGrid(ym: SimpleYearMonth): List<SimpleDate> {
        val first = ym.firstDay()
        val leadingDays = first.dayOfWeek - 1 // Monday=0 ... Sunday=6
        val length = ym.lengthOfMonth()
        val totalCells = ((leadingDays + length + 6) / 7) * 7
        val startEpoch = first.toEpochDay() - leadingDays.toLong()
        return List(totalCells) { offset -> civilFromDays(startEpoch + offset.toLong()) }
    }

    /** Friday, 1 January 2027 */
    val ROTATION_START_JAN_2027: SimpleDate = SimpleDate(2027, 1, 1)

    /** Returns the reference "today" for default initial view & fairness windows */
    fun defaultAnchorYearMonth(): SimpleYearMonth = SimpleYearMonth(2027, 1)

    /** Returns all Fridays starting at or after [from] up to [weeks] weeks. */
    fun generateFridays(from: SimpleDate, weeks: Int): List<SimpleDate> {
        val dow = from.dayOfWeek
        val daysUntilFriday = if (dow <= 5) 5 - dow else 7 - dow + 5
        val firstFriday = from.plusDays(daysUntilFriday.toLong())
        return List(weeks) { i -> firstFriday.plusDays((i * 7).toLong()) }
    }
}
