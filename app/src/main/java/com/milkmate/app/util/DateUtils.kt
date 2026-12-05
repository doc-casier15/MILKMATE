package com.milkmate.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Date helpers. Every date persisted by MilkMate is stored as the millis of the
 * *start of day* in the device time zone, which keeps range queries correct and
 * readable. `java.time` is available natively because minSdk is 26.
 */

private val zone: ZoneId get() = ZoneId.systemDefault()

fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

fun Long.toLocalDateTime(): LocalDateTime = Instant.ofEpochMilli(this).atZone(zone).toLocalDateTime()

fun LocalDate.startOfDayMillis(): Long = atStartOfDay(zone).toInstant().toEpochMilli()

fun Long.startOfDay(): Long = toLocalDate().startOfDayMillis()

object DateUtils {

    const val DAY_MS = 86_400_000L

    private val displayFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")
    private val shortFormatter = DateTimeFormatter.ofPattern("dd MMM")
    private val dayFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, EEE")
    private val monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy")
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a")

    fun todayStart(): Long = LocalDate.now(zone).startOfDayMillis()

    fun startOfMonth(date: LocalDate = LocalDate.now(zone)): Long =
        date.withDayOfMonth(1).startOfDayMillis()

    fun endOfMonth(date: LocalDate = LocalDate.now(zone)): Long =
        date.withDayOfMonth(1).plusMonths(1).startOfDayMillis()

    fun startOfWeek(date: LocalDate = LocalDate.now(zone)): Long =
        date.minusDays((date.dayOfWeek.value - 1).toLong()).startOfDayMillis()

    fun startOfYear(date: LocalDate = LocalDate.now(zone)): Long =
        date.withDayOfYear(1).startOfDayMillis()

    fun plusDays(millis: Long, days: Long): Long = millis.toLocalDate().plusDays(days).startOfDayMillis()

    fun daysBetween(startMillis: Long, endMillis: Long): Long =
        ChronoUnit.DAYS.between(startMillis.toLocalDate(), endMillis.toLocalDate())

    fun formatDisplay(millis: Long): String = millis.toLocalDate().format(displayFormatter)

    fun formatShort(millis: Long): String = millis.toLocalDate().format(shortFormatter)

    fun formatDay(millis: Long): String = millis.toLocalDate().format(dayFormatter)

    fun formatMonth(millis: Long): String = millis.toLocalDate().format(monthFormatter)

    fun formatTime(millis: Long): String = millis.toLocalDateTime().format(timeFormatter)

    fun formatPeriod(startMillis: Long, endMillisExclusive: Long): String {
        val end = endMillisExclusive.toLocalDate().minusDays(1)
        val start = startMillis.toLocalDate()
        val sMonth = start.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        val eMonth = end.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        return "${start.dayOfMonth} $sMonth – ${end.dayOfMonth} $eMonth"
    }

    fun greeting(): String {
        val hour = LocalDateTime.now(zone).hour
        return when (hour) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..20 -> "Good Evening"
            else -> "Good Night"
        }
    }

    fun currentMonthLabel(): String = LocalDate.now(zone).format(monthFormatter)

    fun currentYear(): Int = LocalDate.now(zone).year

    fun monthStartOf(yearMonth: YearMonth): Long = yearMonth.atDay(1).startOfDayMillis()

    fun monthEndOf(yearMonth: YearMonth): Long = yearMonth.plusMonths(1).atDay(1).startOfDayMillis()

    fun lastNDays(n: Int): List<Long> {
        val today = LocalDate.now(zone)
        return (n - 1 downTo 0).map { today.minusDays(it.toLong()).startOfDayMillis() }
    }
}
