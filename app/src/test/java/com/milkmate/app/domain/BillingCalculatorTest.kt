package com.milkmate.app.domain

import com.milkmate.app.data.local.entity.MilkEntryEntity
import com.milkmate.app.data.local.entity.PaymentEntity
import com.milkmate.app.domain.model.PaymentStatus
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM tests for the money math. These cover the critical Section 17
 * scenarios: correct totals, 10-day billing, full/partial payments, pending
 * balances and multiple entries in a single day.
 */
class BillingCalculatorTest {

    private val zone: ZoneId = ZoneId.systemDefault()
    private fun day(date: String): Long =
        LocalDate.parse(date).atStartOfDay(zone).toInstant().toEpochMilli()

    private val anchor = day("2026-12-01")
    private val cycle = 10

    private fun entry(
        date: String,
        bags: Double,
        price: Double = 30.0,
        vendorId: Long? = 1L,
        id: Long = 0
    ) = MilkEntryEntity(
        id = id,
        vendorId = vendorId,
        date = day(date),
        bags = bags,
        pricePerBag = price,
        totalAmount = bags * price
    )

    @Test
    fun totalAmountIsBagsTimesPrice() {
        val e = entry("2026-12-03", bags = 4.0, price = 35.0)
        assertEquals(140.0, e.totalAmount, 0.001)
    }

    @Test
    fun tenDayBillingPeriod_isCorrectForDatesInsidePeriod() {
        val p = BillingCalculator.periodFor(day("2026-12-05"), anchor, cycle)
        assertEquals(day("2026-12-01"), p.start)
        assertEquals(day("2026-12-11"), p.end)
    }

    @Test
    fun tenDayBillingPeriod_advancesAtBoundary() {
        // Start date is inclusive for the next period.
        val p = BillingCalculator.periodFor(day("2026-12-11"), anchor, cycle)
        assertEquals(day("2026-12-11"), p.start)
        assertEquals(day("2026-12-21"), p.end)
    }

    @Test
    fun nextDueDate_isPeriodEnd() {
        val due = BillingCalculator.nextDueDate(anchor, cycle, nowMillis = day("2026-12-05"))
        assertEquals(day("2026-12-11"), due)
    }

    @Test
    fun multipleEntriesInOneDay_areAllCounted() {
        val period = BillingCalculator.periodFor(day("2026-12-05"), anchor, cycle)
        val entries = listOf(
            entry("2026-12-05", bags = 2.0), // morning
            entry("2026-12-05", bags = 3.0, id = 2) // evening
        )
        val summary = BillingComputer.summarize(1L, period, entries, emptyList())
        assertEquals(5.0, summary.totalBags, 0.001)
        assertEquals(150.0, summary.totalAmount, 0.001)
        assertEquals(2, summary.entryCount)
    }

    @Test
    fun unpaidPeriod_hasFullPendingBalance() {
        val period = BillingCalculator.periodFor(day("2026-12-05"), anchor, cycle)
        val entries = listOf(entry("2026-12-03", 10.0), entry("2026-12-08", 8.0, id = 2))
        val summary = BillingComputer.summarize(1L, period, entries, emptyList())
        assertEquals(540.0, summary.totalAmount, 0.001)
        assertEquals(0.0, summary.paid, 0.001)
        assertEquals(540.0, summary.pending, 0.001)
        assertEquals(PaymentStatus.UNPAID, summary.status)
    }

    @Test
    fun fullPayment_clearsPendingAndMarksPaid() {
        val period = BillingCalculator.periodFor(day("2026-12-05"), anchor, cycle)
        val entries = listOf(entry("2026-12-03", 10.0), entry("2026-12-08", 8.0, id = 2))
        val payments = listOf(
            PaymentEntity(
                vendorId = 1L, amount = 540.0, paymentDate = day("2026-12-10"),
                billingStart = period.start, billingEnd = period.end
            )
        )
        val summary = BillingComputer.summarize(1L, period, entries, payments)
        assertEquals(0.0, summary.pending, 0.001)
        assertEquals(PaymentStatus.PAID, summary.status)
    }

    @Test
    fun partialPayment_leavesRemainingBalance() {
        val period = BillingCalculator.periodFor(day("2026-12-05"), anchor, cycle)
        val entries = listOf(entry("2026-12-03", 10.0), entry("2026-12-08", 8.0, id = 2))
        val payments = listOf(
            PaymentEntity(
                vendorId = 1L, amount = 200.0, paymentDate = day("2026-12-10"),
                billingStart = period.start, billingEnd = period.end
            )
        )
        val summary = BillingComputer.summarize(1L, period, entries, payments)
        assertEquals(340.0, summary.pending, 0.001)
        assertEquals(PaymentStatus.PARTIAL, summary.status)
    }

    @Test
    fun paymentsForOtherPeriods_doNotReduceThisBalance() {
        val period = BillingCalculator.periodFor(day("2026-12-05"), anchor, cycle)
        val entries = listOf(entry("2026-12-03", 10.0))
        val otherPeriodPayment = PaymentEntity(
            vendorId = 1L, amount = 100.0, paymentDate = day("2026-11-20"),
            billingStart = day("2026-11-21"), billingEnd = day("2026-12-01")
        )
        val summary = BillingComputer.summarize(1L, period, entries, listOf(otherPeriodPayment))
        assertEquals(300.0, summary.pending, 0.001)
    }

    @Test
    fun vendorIsolation_keepsBalancesIndependent() {
        val period = BillingCalculator.periodFor(day("2026-12-05"), anchor, cycle)
        val entries = listOf(
            entry("2026-12-03", 10.0, vendorId = 1L),
            entry("2026-12-04", 5.0, vendorId = 2L, id = 2)
        )
        val v1 = BillingComputer.summarize(1L, period, entries, emptyList())
        val v2 = BillingComputer.summarize(2L, period, entries, emptyList())
        assertEquals(300.0, v1.totalAmount, 0.001)
        assertEquals(150.0, v2.totalAmount, 0.001)
    }

    @Test
    fun recentPeriods_endsWithCurrentAndIsOrdered() {
        val periods = BillingCalculator.recentPeriods(anchor, cycle, count = 3, nowMillis = day("2026-12-05"))
        assertEquals(3, periods.size)
        assertEquals(day("2026-12-01"), periods.last().start)
        // Oldest -> newest ordering.
        assertTrue(periods.first().start < periods.last().start)
    }
}
