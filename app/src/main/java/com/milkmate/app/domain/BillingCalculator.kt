package com.milkmate.app.domain

import com.milkmate.app.domain.model.BillingPeriod
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Pure billing math. Kept free of Android/Room dependencies so it is trivially
 * unit-testable and impossible to accidentally couple to the UI.
 *
 * A billing cycle is defined by a [billingStartMillis] anchor and a number of
 * [cycleDays]. Periods are `[start, start + cycleDays)` and repeat forever, so
 * "the next billing cycle" is always well defined without storing periods.
 */
object BillingCalculator {

    private val zone: ZoneId get() = ZoneId.systemDefault()
    private const val DAY_MS = 86_400_000L

    private fun Long.toDate(): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()
    private fun LocalDate.toMillis(): Long = atStartOfDay(zone).toInstant().toEpochMilli()

    fun periodFor(dateMillis: Long, billingStartMillis: Long, cycleDays: Int): BillingPeriod {
        val safeCycle = cycleDays.coerceAtLeast(1)
        val start = billingStartMillis.toDate()
        val target = dateMillis.toDate()
        val daysBetween = ChronoUnit.DAYS.between(start, target)
        val index = Math.floorDiv(daysBetween, safeCycle.toLong())
        val periodStart = start.plusDays(index * safeCycle)
        val periodEnd = periodStart.plusDays(safeCycle.toLong())
        return BillingPeriod(start = periodStart.toMillis(), end = periodEnd.toMillis())
    }

    fun currentPeriod(
        billingStartMillis: Long,
        cycleDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): BillingPeriod = periodFor(nowMillis, billingStartMillis, cycleDays)

    fun nextDueDate(
        billingStartMillis: Long,
        cycleDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long = currentPeriod(billingStartMillis, cycleDays, nowMillis).end

    /** A window covering the last [count] full periods, oldest first, ending with the current one. */
    fun recentPeriods(
        billingStartMillis: Long,
        cycleDays: Int,
        count: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): List<BillingPeriod> {
        val safeCycle = cycleDays.coerceAtLeast(1)
        val current = currentPeriod(billingStartMillis, safeCycle, nowMillis)
        return (count - 1 downTo 0).map { offset ->
            val s = current.start.toDate().minusDays((offset * safeCycle).toLong()).toMillis()
            BillingPeriod(s, s + safeCycle * DAY_MS)
        }
    }
}
